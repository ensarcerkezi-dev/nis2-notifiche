package it.cwbi.nis2.service;

import java.nio.charset.StandardCharsets;

/** Impronte SHA-256 per l'immutabilita' verificabile dei documenti trasmessi. */
public final class Hashing {
    private Hashing() { }

    public static String sha256(byte[] data) { return TaxonomyImporter.sha256(data); }

    public static String sha256(String text) { return sha256(text.getBytes(StandardCharsets.UTF_8)); }
}
