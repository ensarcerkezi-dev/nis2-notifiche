package it.cwbi.nis2.service;

/** Violazione di una regola di processo (es. flusso non attivo, ordine degli adempimenti). */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) { super(message); }
}
