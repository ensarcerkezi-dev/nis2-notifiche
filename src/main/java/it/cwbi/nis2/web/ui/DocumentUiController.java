package it.cwbi.nis2.web.ui;

import it.cwbi.nis2.domain.ImmutableDocumentException;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.dto.NotificationPayload;
import it.cwbi.nis2.service.BusinessRuleException;
import it.cwbi.nis2.service.DocumentIncompleteException;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.service.FieldCatalog;
import it.cwbi.nis2.service.Violation;
import it.cwbi.nis2.web.DocumentDownloads;
import java.security.Principal;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Compilazione guidata dei tre adempimenti. */
@Controller
@RequestMapping("/documenti")
public class DocumentUiController {

    private final DocumentService documents;
    private final FieldCatalog catalog;

    public DocumentUiController(DocumentService documents, FieldCatalog catalog) {
        this.documents = documents;
        this.catalog = catalog;
    }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, Model model) {
        NotificationDocument doc = documents.get(id);
        fill(model, doc, documents.payloadOf(doc), null);
        return "documenti/modifica";
    }

    @PostMapping("/{id}")
    public String submit(@PathVariable Long id, @ModelAttribute("payload") NotificationPayload payload,
                         @RequestParam String action, Model model, Principal user, Authentication auth,
                         RedirectAttributes redirect) {
        NotificationDocument doc;
        try {
            doc = documents.saveDraft(id, payload, user.getName());
        } catch (ImmutableDocumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/documenti/" + id;
        }
        switch (action) {
            case "valida" -> {
                List<Violation> v = documents.validate(id);
                fill(model, doc, payload, v);
                model.addAttribute(v.isEmpty() ? "message" : "error", v.isEmpty()
                        ? "Documento completo: puo' essere trasmesso." : "Il documento non e' ancora completo.");
                return "documenti/modifica";
            }
            case "trasmetti" -> {
                boolean referente = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_REFERENTE"));
                if (!referente) {
                    fill(model, doc, payload, null);
                    model.addAttribute("error", "Bozza salvata. La trasmissione e' riservata al referente CSIRT.");
                    return "documenti/modifica";
                }
                try {
                    NotificationDocument sent = documents.transmit(id, user.getName());
                    redirect.addFlashAttribute("message", sent.getDocumentUid() + " trasmesso. JSON e PDF congelati (sha256 "
                            + sent.getJsonSha256().substring(0, 12) + "...).");
                    return "redirect:/incidenti/" + sent.getIncident().getId();
                } catch (DocumentIncompleteException e) {
                    fill(model, doc, payload, e.getViolations());
                    model.addAttribute("error", "Trasmissione rifiutata: documento incompleto (" + e.getViolations().size() + " violazioni).");
                    return "documenti/modifica";
                } catch (BusinessRuleException e) {
                    fill(model, doc, payload, null);
                    model.addAttribute("error", e.getMessage());
                    return "documenti/modifica";
                }
            }
            default -> {
                redirect.addFlashAttribute("message", "Bozza " + doc.getDocumentUid() + " salvata.");
                return "redirect:/documenti/" + id;
            }
        }
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        return DocumentDownloads.pdf(documents, id);
    }

    @GetMapping(value = "/{id}/json", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> json(@PathVariable Long id) {
        return DocumentDownloads.json(documents, id);
    }

    /** Ricalcola le impronte SHA-256 dei due formati congelati e le confronta con quelle registrate all'invio. */
    @GetMapping("/{id}/integrita")
    public String integrity(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            DocumentService.IntegrityReport report = documents.verifyIntegrity(id);
            redirect.addFlashAttribute(report.intact() ? "message" : "error", report.intact()
                    ? "Integrita' verificata: le impronte SHA-256 ricalcolate di JSON e PDF coincidono con quelle registrate alla trasmissione."
                    : "ATTENZIONE: il contenuto di " + report.documentUid() + " non corrisponde alle impronte registrate alla trasmissione.");
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/documenti/" + id;
    }

    private void fill(Model model, NotificationDocument doc, NotificationPayload payload, List<Violation> violations) {
        boolean locked = doc.getType().previous() != null;
        model.addAttribute("doc", doc);
        model.addAttribute("payload", payload);
        model.addAttribute("sections", catalog.fieldsBySection(doc.getType()));
        model.addAttribute("type", doc.getType());
        model.addAttribute("lockFields", locked);
        model.addAttribute("violations", violations);
        model.addAttribute("violatedFields", violations == null ? List.of() : violations.stream().map(Violation::field).toList());
    }
}
