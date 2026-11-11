package it.cwbi.nis2.service;

import it.cwbi.nis2.config.OrganizationProperties;
import it.cwbi.nis2.domain.ClassificationValue;
import it.cwbi.nis2.domain.IncidentClassification;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.dto.NotificationPayload;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Component;
import tools.jackson.core.util.DefaultIndenter;
import tools.jackson.core.util.DefaultPrettyPrinter;
import tools.jackson.core.util.Separators;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Formato strutturato (JSON) dei documenti. Lo schema e' documentato in docs/schema-notifica.json;
 * l'ordine delle chiavi e' deterministico (ordine del catalogo dei campi).
 */
@Component
public class JsonExporter {

    public static final String SCHEMA_ID = "urn:cwbi:nis2:documento-notifica:1.0";

    public record ExportContext(NotificationDocument document, NotificationPayload payload,
                                IncidentClassification classification, List<ReclassificationView> reclassifications,
                                Instant transmittedAt, String transmittedBy, boolean late, String previousDocumentUid) { }

    private final JsonMapper mapper;
    private final FieldCatalog catalog;
    private final ZoneId zone;

    public JsonExporter(JsonMapper jsonMapper, FieldCatalog catalog, OrganizationProperties organization) {
        // Formato fissato esplicitamente (indentazione di due spazi, fine riga LF, " : " fra chiave e valore):
        // il JSON prodotto e la sua impronta SHA-256 non dipendono dal sistema operativo ne' dalla versione di Jackson.
        DefaultIndenter indenter = new DefaultIndenter("  ", "\n");
        DefaultPrettyPrinter printer = new DefaultPrettyPrinter(Separators.createDefaultInstance()
                .withObjectNameValueSpacing(Separators.Spacing.BOTH))
                .withObjectIndenter(indenter);
        this.mapper = jsonMapper.rebuild()
                .enable(SerializationFeature.INDENT_OUTPUT)
                .defaultPrettyPrinter(printer)
                .build();
        this.catalog = catalog;
        this.zone = organization.zone();
    }

    public String export(ExportContext ctx) {
        NotificationDocument doc = ctx.document();
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("$schema", SCHEMA_ID);

        Map<String, Object> documento = new LinkedHashMap<>();
        documento.put("id", doc.getDocumentUid());
        documento.put("tipo", doc.getType().name());
        documento.put("descrizione", doc.getType().label());
        documento.put("riferimentoNormativo", "D.Lgs. 138/2024, " + doc.getType().legalReference());
        documento.put("versione", doc.getVersionNo());
        documento.put("stato", ctx.transmittedAt() != null ? "TRASMESSO" : "BOZZA");
        documento.put("termine", iso(doc.getDeadlineAt()));
        documento.put("trasmessoIl", iso(ctx.transmittedAt()));
        documento.put("trasmessoDa", ctx.transmittedBy());
        documento.put("trasmissioneOltreTermine", ctx.late());
        documento.put("documentoPrecedente", ctx.previousDocumentUid());
        root.put("documento", documento);

        Map<String, Object> incidente = new LinkedHashMap<>();
        incidente.put("codice", doc.getIncident().getCode());
        Map<String, Object> servizio = new LinkedHashMap<>();
        servizio.put("codice", doc.getIncident().getService().getCode());
        servizio.put("denominazione", doc.getIncident().getService().getName());
        incidente.put("servizio", servizio);
        root.put("incidente", incidente);

        root.put("classificazione", classification(ctx.classification()));
        if (!ctx.reclassifications().isEmpty()) {
            List<Map<String, Object>> list = new ArrayList<>();
            for (ReclassificationView r : ctx.reclassifications()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("daRevisione", r.fromRevision());
                m.put("classificazionePrecedente", r.previous());
                m.put("aRevisione", r.toRevision());
                m.put("classificazioneNuova", r.current());
                m.put("momento", iso(r.moment()));
                m.put("motivazione", r.reason());
                m.put("autore", r.changedBy());
                m.put("successivaAllaNotifica72h", r.afterNotification());
                m.put("documentiGiaTrasmessiImmutati", r.documentsAlreadyTransmitted());
                list.add(m);
            }
            root.put("riclassificazioni", list);
        }

        Map<String, Object> contenuto = new LinkedHashMap<>();
        BeanWrapperImpl bw = new BeanWrapperImpl(ctx.payload());
        for (FieldCatalog.FieldMeta f : catalog.fields()) {
            if (f.presentIn(doc.getType())) {
                Object v = bw.getPropertyValue(f.name());
                contenuto.put(f.name(), v == null || v instanceof Number ? v : v.toString());
            }
        }
        root.put("contenuto", contenuto);
        return mapper.writeValueAsString(root);
    }

    private Map<String, Object> classification(IncidentClassification c) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (c == null) {
            return m;
        }
        m.put("revisione", c.getRevision());
        Map<String, Object> tax = new LinkedHashMap<>();
        tax.put("schema", c.getTaxonomyVersion().getScheme());
        tax.put("versione", c.getTaxonomyVersion().getVersionLabel());
        tax.put("acquisitaIl", c.getTaxonomyVersion().getAcquiredOn().toString());
        m.put("tassonomia", tax);
        m.put("fattispecie", List.of(c.getIsCategory().split(",")));
        List<Map<String, Object>> values = new ArrayList<>();
        for (ClassificationValue v : c.sortedValues()) {
            Map<String, Object> vm = new LinkedHashMap<>();
            vm.put("codice", v.getNode().getCode());
            vm.put("etichetta", v.getNode().getLabelEn());
            vm.put("etichettaIt", v.getNode().getLabelIt());
            if (v.getNote() != null) {
                vm.put("nota", v.getNote());
            }
            values.add(vm);
        }
        m.put("valori", values);
        m.put("validaDal", iso(c.getValidFrom()));
        m.put("motivazione", c.getReason());
        return m;
    }

    private String iso(Instant i) {
        return i == null ? null : i.atZone(zone).toOffsetDateTime().toString();
    }
}
