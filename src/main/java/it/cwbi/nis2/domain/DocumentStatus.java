package it.cwbi.nis2.domain;

/** Ciclo di vita di un documento di adempimento. */
public enum DocumentStatus {
    /** Modificabile, non ancora trasmesso. */
    BOZZA("Bozza"),
    /** Trasmesso al CSIRT Italia: immutabile (anche a livello DB). */
    TRASMESSO("Trasmesso"),
    /** Bozza superata da una nuova versione (es. dopo riclassificazione): congelata come evidenza. */
    SOSTITUITO("Sostituito");

    private final String label;

    DocumentStatus(String label) {
        this.label = label;
    }

    /** Etichetta per l'interfaccia; nei dati (DB, JSON, API) resta il nome della costante. */
    public String label() {
        return label;
    }
}
