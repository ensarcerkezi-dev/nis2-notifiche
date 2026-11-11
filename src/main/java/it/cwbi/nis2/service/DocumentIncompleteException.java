package it.cwbi.nis2.service;

import java.util.List;

/** Rifiuto della trasmissione di un documento incompleto o incoerente. */
public class DocumentIncompleteException extends RuntimeException {
    private final String documentUid;
    private final List<Violation> violations;

    public DocumentIncompleteException(String documentUid, List<Violation> violations) {
        super("Documento " + documentUid + " incompleto: " + violations.size() + " violazioni");
        this.documentUid = documentUid;
        this.violations = List.copyOf(violations);
    }

    public String getDocumentUid() { return documentUid; }
    public List<Violation> getViolations() { return violations; }
}
