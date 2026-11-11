package it.cwbi.nis2.domain;

import java.time.Duration;

/**
 * I tre adempimenti dell'art. 25, comma 5, D.Lgs. 138/2024.
 */
public enum DocumentType {
    PRE_NOTIFICA("PN", "Pre-notifica", "art. 25, c. 5, lett. a) - entro 24 ore", Duration.ofHours(24)),
    NOTIFICA("NT", "Notifica di incidente", "art. 25, c. 5, lett. b) - entro 72 ore", Duration.ofHours(72)),
    RELAZIONE_FINALE("RF", "Relazione finale", "art. 25, c. 5, lett. d) - entro un mese dalla notifica", null);

    private final String abbreviation;
    private final String label;
    private final String legalReference;
    /** Termine relativo alla conoscenza dell'incidente significativo (null se calcolato diversamente). */
    private final Duration termFromAwareness;

    DocumentType(String abbreviation, String label, String legalReference, Duration termFromAwareness) {
        this.abbreviation = abbreviation;
        this.label = label;
        this.legalReference = legalReference;
        this.termFromAwareness = termFromAwareness;
    }

    public String abbreviation() { return abbreviation; }
    public String label() { return label; }
    public String legalReference() { return legalReference; }
    public Duration termFromAwareness() { return termFromAwareness; }

    /** Adempimento che deve essere stato trasmesso prima di questo (null per la pre-notifica). */
    public DocumentType previous() {
        return switch (this) {
            case PRE_NOTIFICA -> null;
            case NOTIFICA -> PRE_NOTIFICA;
            case RELAZIONE_FINALE -> NOTIFICA;
        };
    }

    /** Stato dell'incidente raggiunto dopo la trasmissione di questo documento. */
    public IncidentStatus statusAfterTransmission() {
        return switch (this) {
            case PRE_NOTIFICA -> IncidentStatus.PRENOTIFICATO;
            case NOTIFICA -> IncidentStatus.NOTIFICATO;
            case RELAZIONE_FINALE -> IncidentStatus.CHIUSO;
        };
    }
}
