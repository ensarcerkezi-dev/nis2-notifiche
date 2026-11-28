package it.cwbi.nis2.service;

import it.cwbi.nis2.config.OrganizationProperties;
import it.cwbi.nis2.domain.DocumentStatus;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.ImmutableDocumentException;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.IncidentClassification;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.dto.NotificationPayload;
import it.cwbi.nis2.repository.IncidentClassificationRepository;
import it.cwbi.nis2.repository.IncidentRepository;
import it.cwbi.nis2.repository.NotificationDocumentRepository;
import it.cwbi.nis2.validation.Valutazione;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ciclo di vita dei documenti di adempimento: creazione della bozza con riuso dei dati,
 * salvataggio, validazione differenziata, trasmissione con congelamento di JSON e PDF.
 */
@Service
@Transactional
public class DocumentService {

    /** Esito della verifica di integrita' di un documento trasmesso. */
    public record IntegrityReport(String documentUid, boolean jsonIntact, boolean pdfIntact, String jsonSha256,
                                  String pdfSha256) {
        public boolean intact() { return jsonIntact && pdfIntact; }
    }

    /** Predicato TC-ACN "Victim geography" e suo valore "Italy" (suggerimento dell'impatto transfrontaliero). */
    static final String VICTIM_GEOGRAPHY = "BC:VG";
    static final String VICTIM_GEOGRAPHY_ITALY = "BC:VG_IT";

    private final NotificationDocumentRepository documents;
    private final IncidentRepository incidents;
    private final IncidentClassificationRepository classifications;
    private final DocumentValidator validator;
    private final PayloadMapper payloads;
    private final JsonExporter jsonExporter;
    private final PdfRenderer pdfRenderer;
    private final DeadlineService deadlines;
    private final AuditService audit;
    private final OrganizationProperties organization;
    private final Clock clock;
    private final ZoneId zone;

    public DocumentService(NotificationDocumentRepository documents, IncidentRepository incidents,
                           IncidentClassificationRepository classifications, DocumentValidator validator,
                           PayloadMapper payloads, JsonExporter jsonExporter, PdfRenderer pdfRenderer,
                           DeadlineService deadlines, AuditService audit, OrganizationProperties organization,
                           Clock clock) {
        this.documents = documents;
        this.incidents = incidents;
        this.classifications = classifications;
        this.validator = validator;
        this.payloads = payloads;
        this.jsonExporter = jsonExporter;
        this.pdfRenderer = pdfRenderer;
        this.deadlines = deadlines;
        this.audit = audit;
        this.organization = organization;
        this.clock = clock;
        this.zone = organization.zone();
    }

    // ------------------------------------------------------------------ letture

    @Transactional(readOnly = true)
    public NotificationDocument get(Long id) {
        return documents.findById(id).orElseThrow(() -> new NotFoundException("Documento " + id + " inesistente"));
    }

    @Transactional(readOnly = true)
    public List<NotificationDocument> ofIncident(Long incidentId) {
        return documents.findByIncidentIdOrderByIdAsc(incidentId);
    }

    @Transactional(readOnly = true)
    public NotificationPayload payloadOf(NotificationDocument doc) {
        return payloads.read(doc.getPayload());
    }

    // ------------------------------------------------------------------ bozza

    /**
     * Crea (o restituisce, se gia' presente) la bozza dell'adempimento indicato.
     * Vincoli: flusso attivo (incidente significativo) e adempimento precedente gia' trasmesso.
     */
    public NotificationDocument createDraft(Long incidentId, DocumentType type, String actor) {
        Incident incident = incidents.findById(incidentId)
                .orElseThrow(() -> new NotFoundException("Incidente " + incidentId + " inesistente"));
        if (incident.getSignificantSince() == null) {
            throw new BusinessRuleException("Flusso di notifica non attivo: l'evento " + incident.getCode()
                    + " non soddisfa i criteri di significativita'");
        }
        List<NotificationDocument> all = documents.findByIncidentIdOrderByIdAsc(incidentId);
        if (type.previous() != null && DeadlineService.lastTransmitted(all, type.previous()).isEmpty()) {
            throw new BusinessRuleException(type.label() + ": occorre prima trasmettere " + type.previous().label());
        }
        if (DeadlineService.lastTransmitted(all, type).isPresent()) {
            throw new BusinessRuleException(type.label() + " gia' trasmessa per " + incident.getCode());
        }
        Optional<NotificationDocument> open = all.stream().filter(d -> d.getType() == type && d.isDraft()).findFirst();
        if (open.isPresent()) {
            return open.get();
        }
        NotificationPayload payload = prefill(incident, type, all);
        IncidentClassification current = classifications.findByIncidentIdAndValidToIsNull(incidentId).orElse(null);
        boolean suggested = suggestCrossBorder(payload, current);
        Instant now = clock.instant();
        NotificationDocument draft = documents.save(new NotificationDocument(incident, type,
                documents.maxVersion(incidentId, type) + 1, current, payloads.write(payload),
                deadlines.deadline(incident, type, all), now));
        audit.log(incident, actor, "BOZZA_CREATA", draft.getDocumentUid() + " precompilata"
                + (type.previous() == null ? " dai dati dell'evento" : " da " + type.previous().label()));
        if (suggested) {
            logCrossBorderSuggestion(incident, draft, current);
        }
        return draft;
    }

    /**
     * Discrepanza BC:VG della tabella: la tassonomia descrive l'area geografica della vittima, la norma chiede
     * se l'incidente puo' avere impatto transfrontaliero (art. 25, c. 5, lett. a). Se la classificazione contiene
     * un valore BC:VG diverso da IT e il campo non e' ancora stato valorizzato, viene <b>proposto</b> SI:
     * e' un suggerimento, mai una sovrascrittura di una scelta dell'operatore.
     *
     * @return true se il campo e' stato valorizzato dal suggerimento
     */
    static boolean suggestCrossBorder(NotificationPayload payload, IncidentClassification classification) {
        if (payload.getPossibileImpattoTransfrontaliero() != null || classification == null) {
            return false;
        }
        boolean outsideItaly = classification.valueCodes().stream()
                .anyMatch(c -> c.startsWith(VICTIM_GEOGRAPHY + "_") && !c.equals(VICTIM_GEOGRAPHY_ITALY));
        if (outsideItaly) {
            payload.setPossibileImpattoTransfrontaliero(Valutazione.SI);
        }
        return outsideItaly;
    }

    private void logCrossBorderSuggestion(Incident incident, NotificationDocument draft, IncidentClassification c) {
        audit.log(incident, "sistema", "SUGGERIMENTO", draft.getDocumentUid()
                + ": possibile impatto transfrontaliero proposto a SI (area geografica della vittima "
                + String.join(", ", c.valueCodes().stream().filter(v -> v.startsWith(VICTIM_GEOGRAPHY + ":")).toList())
                + "); il valore resta modificabile");
    }

    /**
     * Riuso dei dati: si parte dall'ultimo documento trasmesso dell'adempimento precedente
     * (che contiene gia' i dati del soggetto e dell'evento) e si integrano i campi vuoti con le
     * grandezze correnti dell'incidente.
     */
    public NotificationPayload prefill(Incident incident, DocumentType type, List<NotificationDocument> all) {
        NotificationPayload p = Optional.ofNullable(type.previous())
                .flatMap(prev -> DeadlineService.lastTransmitted(all, prev))
                .map(d -> payloads.read(d.getPayload()))
                .orElseGet(NotificationPayload::new);
        if (p.getDenominazioneSoggetto() == null) p.setDenominazioneSoggetto(organization.denominazione());
        if (p.getCodiceFiscaleSoggetto() == null) p.setCodiceFiscaleSoggetto(organization.codiceFiscale());
        if (p.getTipologiaSoggetto() == null) p.setTipologiaSoggetto(organization.tipologia());
        if (p.getSettore() == null) p.setSettore(organization.settore());
        if (p.getReferenteNome() == null) p.setReferenteNome(organization.referenteNome());
        if (p.getReferenteEmail() == null) p.setReferenteEmail(organization.referenteEmail());
        if (p.getReferenteTelefono() == null) p.setReferenteTelefono(organization.referenteTelefono());
        if (p.getDataOraConoscenza() == null) p.setDataOraConoscenza(local(incident.getSignificantSince()));
        if (p.getDataOraRilevamento() == null) p.setDataOraRilevamento(local(incident.getDetectedAt()));
        if (p.getServizioImpattato() == null) p.setServizioImpattato(incident.getService().getName());
        if (p.getDescrizioneSintetica() == null) p.setDescrizioneSintetica(incident.getDescription());
        if (p.getSospettoAttoMalevolo() == null) {
            p.setSospettoAttoMalevolo(incident.isSuspectedMalicious() ? Valutazione.SI : Valutazione.NON_NOTO);
        }
        if (type != DocumentType.PRE_NOTIFICA) {
            // grandezze aggiornate dell'incidente: piu' recenti di quelle dell'invio precedente
            p.setUtentiImpattati(incident.getAffectedUsers());
            p.setDurataInterruzioneMinuti(incident.getDurationMinutes());
            if (p.getDatiPersonaliCoinvolti() == null) {
                p.setDatiPersonaliCoinvolti(incident.isConfidentialityLoss() ? Valutazione.SI : Valutazione.NON_NOTO);
            }
            if (incident.getResolvedAt() != null && p.getDataOraRisoluzione() == null) {
                p.setDataOraRisoluzione(local(incident.getResolvedAt()));
            }
        }
        return p;
    }

    public NotificationDocument saveDraft(Long documentId, NotificationPayload payload, String actor) {
        NotificationDocument doc = get(documentId);
        if (!doc.isDraft()) {
            throw new ImmutableDocumentException(doc.getDocumentUid(), doc.getStatus());
        }
        IncidentClassification current = classifications.findByIncidentIdAndValidToIsNull(doc.getIncident().getId()).orElse(null);
        doc.updateDraft(payloads.write(payload), current, clock.instant());
        audit.log(doc.getIncident(), actor, "BOZZA_SALVATA", doc.getDocumentUid());
        return doc;
    }

    // ------------------------------------------------------------------ validazione e trasmissione

    @Transactional(readOnly = true)
    public List<Violation> validate(Long documentId) {
        NotificationDocument doc = get(documentId);
        return validate(doc, payloads.read(doc.getPayload()));
    }

    private List<Violation> validate(NotificationDocument doc, NotificationPayload payload) {
        List<NotificationDocument> all = documents.findByIncidentIdOrderByIdAsc(doc.getIncident().getId());
        NotificationPayload previous = all.stream()
                .filter(d -> d.isTransmitted() && d.getType().ordinal() < doc.getType().ordinal())
                .reduce((a, b) -> b).map(d -> payloads.read(d.getPayload())).orElse(null);
        IncidentClassification current = classifications.findByIncidentIdAndValidToIsNull(doc.getIncident().getId()).orElse(null);
        return validator.validate(doc.getType(), payload, current, previous);
    }

    /**
     * Trasmissione: rifiuta i documenti incompleti (HTTP 422), altrimenti congela il formato
     * strutturato e quello stampabile con le relative impronte e rende il documento immutabile.
     */
    public NotificationDocument transmit(Long documentId, String actor) {
        NotificationDocument doc = get(documentId);
        if (!doc.isDraft()) {
            throw new ImmutableDocumentException(doc.getDocumentUid(), doc.getStatus());
        }
        Incident incident = doc.getIncident();
        List<NotificationDocument> all = documents.findByIncidentIdOrderByIdAsc(incident.getId());
        if (doc.getType().previous() != null && DeadlineService.lastTransmitted(all, doc.getType().previous()).isEmpty()) {
            throw new BusinessRuleException(doc.getType().label() + ": occorre prima trasmettere " + doc.getType().previous().label());
        }
        NotificationPayload payload = payloads.read(doc.getPayload());
        List<Violation> violations = validate(doc, payload);
        if (!violations.isEmpty()) {
            audit.log(incident, actor, "TRASMISSIONE_RIFIUTATA", doc.getDocumentUid() + ": " + violations.size()
                    + " violazioni (" + String.join(", ", violations.stream().map(Violation::field).toList()) + ")");
            throw new DocumentIncompleteException(doc.getDocumentUid(), violations);
        }
        IncidentClassification current = classifications.findByIncidentIdAndValidToIsNull(incident.getId()).orElseThrow();
        Instant now = clock.instant();
        // Coerenza fra la risoluzione dichiarata nella relazione finale e quella registrata sull'incidente:
        // se divergono, il documento trasmesso contraddirebbe il record (e il termine ricalcolato sotto).
        if (doc.getType() == DocumentType.RELAZIONE_FINALE && payload.getDataOraRisoluzione() != null) {
            Instant declared = payload.getDataOraRisoluzione().atZone(zone).toInstant();
            if (incident.getResolvedAt() == null) {
                incident.setResolvedAt(declared);
            } else if (!incident.getResolvedAt().equals(declared)) {
                throw new DocumentIncompleteException(doc.getDocumentUid(), List.of(new Violation("dataOraRisoluzione",
                        "Data/ora di risoluzione", "valore diverso da quello registrato sull'incidente")));
            }
        }
        // Il termine viene ricalcolato alla trasmissione: per la relazione finale puo' essersi esteso
        // dopo la creazione della bozza (incidente risolto oltre "notifica + 1 mese", art. 25 c. 5 lett. e):
        // senza il ricalcolo una trasmissione legalmente in termine risulterebbe "oltre il termine".
        doc.setDeadlineAt(deadlines.deadline(incident, doc.getType(), all));
        boolean late = now.isAfter(doc.getDeadlineAt());
        String previousUid = doc.getType().previous() == null ? null
                : DeadlineService.lastTransmitted(all, doc.getType().previous()).map(NotificationDocument::getDocumentUid).orElse(null);
        List<ReclassificationView> reclassifications = doc.getType() == DocumentType.RELAZIONE_FINALE
                ? ReclassificationView.of(classifications.findByIncidentIdOrderByRevisionAsc(incident.getId()), all)
                : List.of();
        String json = jsonExporter.export(new JsonExporter.ExportContext(doc, payload, current, reclassifications,
                now, actor, late, previousUid));
        String jsonHash = Hashing.sha256(json);
        byte[] pdf = pdfRenderer.render(doc, payload, current, reclassifications, now, actor, jsonHash);
        doc.updateDraft(doc.getPayload(), current, now);
        doc.markTransmitted(now, actor, json, jsonHash, pdf, Hashing.sha256(pdf));
        documents.saveAndFlush(doc);

        if (incident.getStatus().ordinal() < doc.getType().statusAfterTransmission().ordinal()) {
            incident.setStatus(doc.getType().statusAfterTransmission());
        }
        incident.touch(now);
        audit.log(incident, actor, "TRASMISSIONE", doc.getDocumentUid() + " trasmesso"
                + (late ? " OLTRE IL TERMINE" : " nei termini") + "; sha256(json)=" + jsonHash);

        // guida dell'operatore: si apre subito la bozza dell'adempimento successivo
        DocumentType next = switch (doc.getType()) {
            case PRE_NOTIFICA -> DocumentType.NOTIFICA;
            case NOTIFICA -> DocumentType.RELAZIONE_FINALE;
            case RELAZIONE_FINALE -> null;
        };
        if (next != null) {
            createDraft(incident.getId(), next, "sistema");
        }
        return doc;
    }

    /** PDF di anteprima di una bozza (non congelato, con dicitura BOZZA). */
    @Transactional(readOnly = true)
    public byte[] previewPdf(Long documentId) {
        NotificationDocument doc = get(documentId);
        if (doc.isTransmitted()) {
            return doc.getPdfContent();
        }
        List<NotificationDocument> all = documents.findByIncidentIdOrderByIdAsc(doc.getIncident().getId());
        List<ReclassificationView> recl = doc.getType() == DocumentType.RELAZIONE_FINALE
                ? ReclassificationView.of(classifications.findByIncidentIdOrderByRevisionAsc(doc.getIncident().getId()), all)
                : List.of();
        return pdfRenderer.render(doc, payloads.read(doc.getPayload()), doc.getClassification(), recl, null, null, null);
    }

    /** JSON di un documento: congelato se trasmesso, generato al volo (stato BOZZA) altrimenti. */
    @Transactional(readOnly = true)
    public String json(Long documentId) {
        NotificationDocument doc = get(documentId);
        if (doc.isTransmitted()) {
            return doc.getJsonContent();
        }
        List<NotificationDocument> all = documents.findByIncidentIdOrderByIdAsc(doc.getIncident().getId());
        List<ReclassificationView> recl = doc.getType() == DocumentType.RELAZIONE_FINALE
                ? ReclassificationView.of(classifications.findByIncidentIdOrderByRevisionAsc(doc.getIncident().getId()), all)
                : List.of();
        return jsonExporter.export(new JsonExporter.ExportContext(doc, payloads.read(doc.getPayload()),
                doc.getClassification(), recl, null, null, false, null));
    }

    @Transactional(readOnly = true)
    public IntegrityReport verifyIntegrity(Long documentId) {
        NotificationDocument doc = get(documentId);
        if (!doc.isTransmitted()) {
            throw new BusinessRuleException("Il documento " + doc.getDocumentUid() + " non e' stato trasmesso");
        }
        String jsonNow = Hashing.sha256(doc.getJsonContent());
        String pdfNow = Hashing.sha256(doc.getPdfContent());
        return new IntegrityReport(doc.getDocumentUid(), jsonNow.equals(doc.getJsonSha256()),
                pdfNow.equals(doc.getPdfSha256()), doc.getJsonSha256(), doc.getPdfSha256());
    }

    /**
     * Dopo una riclassificazione successiva a un invio, ogni bozza aperta viene congelata come
     * SOSTITUITO e sostituita da una nuova versione che punta alla nuova classificazione.
     */
    public void supersedeOpenDrafts(Incident incident, IncidentClassification newClassification, String actor) {
        List<NotificationDocument> all = documents.findByIncidentIdOrderByIdAsc(incident.getId());
        for (NotificationDocument draft : documents.findByIncidentIdAndStatus(incident.getId(), DocumentStatus.BOZZA)) {
            Instant now = clock.instant();
            NotificationPayload payload = payloads.read(draft.getPayload());
            boolean suggested = suggestCrossBorder(payload, newClassification);
            NotificationDocument replacement = documents.save(new NotificationDocument(incident, draft.getType(),
                    documents.maxVersion(incident.getId(), draft.getType()) + 1, newClassification,
                    suggested ? payloads.write(payload) : draft.getPayload(),
                    deadlines.deadline(incident, draft.getType(), all), now));
            draft.supersede(replacement, now);
            documents.saveAndFlush(draft);
            audit.log(incident, actor, "BOZZA_SOSTITUITA", draft.getDocumentUid() + " -> " + replacement.getDocumentUid()
                    + " (classificazione rev. " + newClassification.getRevision() + ")");
            if (suggested) {
                logCrossBorderSuggestion(incident, replacement, newClassification);
            }
        }
    }

    /** Prima di qualsiasi invio le bozze aperte seguono la classificazione corrente (nessuna nuova versione). */
    public void repointOpenDrafts(Incident incident, IncidentClassification newClassification) {
        for (NotificationDocument draft : documents.findByIncidentIdAndStatus(incident.getId(), DocumentStatus.BOZZA)) {
            NotificationPayload payload = payloads.read(draft.getPayload());
            boolean suggested = suggestCrossBorder(payload, newClassification);
            draft.updateDraft(suggested ? payloads.write(payload) : draft.getPayload(), newClassification, clock.instant());
            if (suggested) {
                logCrossBorderSuggestion(incident, draft, newClassification);
            }
        }
    }

    private LocalDateTime local(Instant i) {
        return i == null ? null : LocalDateTime.ofInstant(i, zone);
    }
}
