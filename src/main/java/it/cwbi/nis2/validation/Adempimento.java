package it.cwbi.nis2.validation;

import it.cwbi.nis2.domain.DocumentType;

/**
 * Gruppi di validazione Bean Validation, uno per adempimento. Lo stesso campo puo' essere
 * obbligatorio in un adempimento e facoltativo in un altro: la differenziazione e' dichiarativa
 * e la matrice dei campi obbligatori e' ricavata da questi metadati.
 */
public final class Adempimento {

    private Adempimento() { }

    public interface PreNotifica { }
    public interface Notifica { }
    public interface RelazioneFinale { }

    public static Class<?> groupOf(DocumentType type) {
        return switch (type) {
            case PRE_NOTIFICA -> PreNotifica.class;
            case NOTIFICA -> Notifica.class;
            case RELAZIONE_FINALE -> RelazioneFinale.class;
        };
    }

    public static DocumentType typeOf(Class<?> group) {
        if (group == PreNotifica.class) return DocumentType.PRE_NOTIFICA;
        if (group == Notifica.class) return DocumentType.NOTIFICA;
        if (group == RelazioneFinale.class) return DocumentType.RELAZIONE_FINALE;
        return null;
    }
}
