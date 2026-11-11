package it.cwbi.nis2.service;

/** Singola violazione di validazione: campo (o elemento di classificazione) e messaggio. */
public record Violation(String field, String label, String message) { }
