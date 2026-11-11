package it.cwbi.nis2.domain;

/** Stati del flusso di notifica di un incidente. */
public enum IncidentStatus {
    /** Evento registrato ma sotto le soglie: il flusso di notifica non e' attivato. */
    NON_SIGNIFICATIVO,
    /** Incidente significativo: decorrono i termini, pre-notifica da trasmettere. */
    FLUSSO_ATTIVO,
    /** Pre-notifica (24h) trasmessa. */
    PRENOTIFICATO,
    /** Notifica (72h) trasmessa. */
    NOTIFICATO,
    /** Relazione finale trasmessa. */
    CHIUSO
}
