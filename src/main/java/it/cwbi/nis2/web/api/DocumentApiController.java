package it.cwbi.nis2.web.api;

import it.cwbi.nis2.dto.NotificationPayload;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.service.Violation;
import it.cwbi.nis2.web.api.ApiViews.DocumentView;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentApiController {

    private final DocumentService documents;

    public DocumentApiController(DocumentService documents) {
        this.documents = documents;
    }

    @GetMapping("/{id}")
    public DocumentView get(@PathVariable Long id) {
        return DocumentView.of(documents.get(id));
    }

    @GetMapping("/{id}/payload")
    public NotificationPayload payload(@PathVariable Long id) {
        return documents.payloadOf(documents.get(id));
    }

    /** Salvataggio in bozza: nessuna validazione di completezza, solo il vincolo di stato BOZZA. */
    @PutMapping("/{id}/payload")
    public DocumentView save(@PathVariable Long id, @RequestBody NotificationPayload payload, Principal user) {
        return DocumentView.of(documents.saveDraft(id, payload, user.getName()));
    }

    @PostMapping("/{id}/validate")
    public List<Violation> validate(@PathVariable Long id) {
        return documents.validate(id);
    }

    @PostMapping("/{id}/transmit")
    @PreAuthorize("hasRole('REFERENTE')")
    public DocumentView transmit(@PathVariable Long id, Principal user) {
        return DocumentView.of(documents.transmit(id, user.getName()));
    }

    @GetMapping(value = "/{id}/json", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> json(@PathVariable Long id) {
        String uid = documents.get(id).getDocumentUid().replace('/', '_');
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + uid + ".json\"")
                .body(documents.json(id));
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        String uid = documents.get(id).getDocumentUid().replace('/', '_');
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + uid + ".pdf\"")
                .body(documents.previewPdf(id));
    }

    @GetMapping("/{id}/integrity")
    public DocumentService.IntegrityReport integrity(@PathVariable Long id) {
        return documents.verifyIntegrity(id);
    }
}
