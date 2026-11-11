package it.cwbi.nis2.domain;

/** Ciclo di vita di un documento di adempimento. */
public enum DocumentStatus {
    /** Modificabile, non ancora trasmesso. */
    BOZZA,
    /** Trasmesso al CSIRT Italia: immutabile (anche a livello DB). */
    TRASMESSO,
    /** Bozza superata da una nuova versione (es. dopo riclassificazione): congelata come evidenza. */
    SOSTITUITO
}
