package it.cwbi.nis2.domain;

/** Tentativo di modificare un documento non piu' in bozza. */
public class ImmutableDocumentException extends RuntimeException {
    public ImmutableDocumentException(String documentUid, DocumentStatus status) {
        super("Il documento " + documentUid + " e' in stato " + status + " e non puo' essere modificato");
    }
}
