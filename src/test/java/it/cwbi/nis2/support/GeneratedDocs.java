package it.cwbi.nis2.support;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Scrittura degli artefatti generati dai test in docs/generated (allegati alla relazione). */
public final class GeneratedDocs {
    private GeneratedDocs() { }

    public static Path dir() throws IOException {
        Path dir = Path.of(System.getProperty("generated.docs.dir", "docs/generated"));
        Files.createDirectories(dir);
        return dir;
    }

    public static Path write(String name, String content) throws IOException {
        Path p = dir().resolve(name);
        Files.writeString(p, content, StandardCharsets.UTF_8);
        return p;
    }

    public static Path write(String name, byte[] content) throws IOException {
        Path p = dir().resolve(name);
        Files.write(p, content);
        return p;
    }
}
