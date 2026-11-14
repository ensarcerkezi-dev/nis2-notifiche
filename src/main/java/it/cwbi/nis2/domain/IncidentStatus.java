package it.cwbi.nis2.domain;

/** Stati del flusso di notifica di un incidente. */
public enum IncidentStatus {
    /** Evento registrato ma sotto le soglie: il flusso di notifica non e' attivato. */
    NON_SIGNIFICATIVO("Non significativo"),
    /** Incidente significativo: decorrono i termini, pre-notifica da trasmettere. */
    FLUSSO_ATTIVO("Flusso attivo"),
    /** Pre-notifica (24h) trasmessa. */
    PRENOTIFICATO("Pre-notificato"),
    /** Notifica (72h) trasmessa. */
    NOTIFICATO("Notificato"),
    /** Relazione finale trasmessa. */
    CHIUSO("Chiuso");

    private final String label;

    IncidentStatus(String label) {
        this.label = label;
    }

    /** Etichetta per l'interfaccia; nei dati (DB, JSON, API) resta il nome della costante. */
    public String label() {
        return label;
    }
}
