package it.cwbi.nis2.web;

import it.cwbi.nis2.service.DocumentService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** Risposte di scaricamento dei due formati di un documento, condivise fra API REST e interfaccia. */
public final class DocumentDownloads {

    private DocumentDownloads() { }

    public static ResponseEntity<byte[]> pdf(DocumentService documents, Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName(documents, id) + ".pdf\"")
                .body(documents.previewPdf(id));
    }

    public static ResponseEntity<String> json(DocumentService documents, Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName(documents, id) + ".json\"")
                .body(documents.json(id));
    }

    private static String fileName(DocumentService documents, Long id) {
        return documents.get(id).getDocumentUid().replace('/', '_');
    }
}
