package it.cwbi.nis2.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.cwbi.nis2.domain.TaxonomyDiscrepancy;
import it.cwbi.nis2.domain.TaxonomyLevel;
import it.cwbi.nis2.domain.TaxonomyNode;
import it.cwbi.nis2.domain.TaxonomyVersion;
import it.cwbi.nis2.repository.TaxonomyDiscrepancyRepository;
import it.cwbi.nis2.repository.TaxonomyNodeRepository;
import it.cwbi.nis2.repository.TaxonomyVersionRepository;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Carica le tassonomie <b>a dati</b>: ogni versione e' una cartella con {@code manifest.json},
 * {@code nodes.csv} (separatore ';') e {@code discrepancies.csv} (separatore '|').
 * <p>
 * Le cartelle sono lette dal classpath ({@code taxonomy/*}) e da una directory esterna
 * configurabile ({@code app.taxonomy.external-dir}): per adottare una nuova versione della
 * tassonomia ACN basta depositare una nuova cartella e riavviare (o invocare
 * {@code POST /api/v1/admin/taxonomy/reload}), senza modificare ne' ricompilare il codice.
 * Le versioni gia' importate non vengono mai alterate; l'import fallisce se i conteggi per livello
 * non coincidono con quelli dichiarati dal documento ufficiale ({@code expectedCounts}).
 */
@Component
@org.springframework.core.annotation.Order(1)
public class TaxonomyImporter implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(TaxonomyImporter.class);

    public record Manifest(String scheme, String versionLabel, String title, String sourceUrl, String sourceReference,
                           LocalDate acquiredOn, boolean active, Map<TaxonomyLevel, Integer> expectedCounts) { }

    private final TaxonomyVersionRepository versions;
    private final TaxonomyNodeRepository nodes;
    private final TaxonomyDiscrepancyRepository discrepancies;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final String externalDir;
    private final TransactionTemplate tx;

    public TaxonomyImporter(TaxonomyVersionRepository versions, TaxonomyNodeRepository nodes,
                            TaxonomyDiscrepancyRepository discrepancies, ObjectMapper objectMapper, Clock clock,
                            @Value("${app.taxonomy.external-dir:}") String externalDir,
                            PlatformTransactionManager transactionManager) {
        this.versions = versions;
        this.nodes = nodes;
        this.discrepancies = discrepancies;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.externalDir = externalDir;
        this.tx = new TransactionTemplate(transactionManager);
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        importAll();
    }

    /** Importa tutte le versioni non ancora presenti (una transazione per versione). */
    public List<String> importAll() throws IOException {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        List<Resource> manifests = new ArrayList<>(List.of(resolver.getResources("classpath*:taxonomy/*/manifest.json")));
        if (externalDir != null && !externalDir.isBlank()) {
            manifests.addAll(List.of(resolver.getResources("file:" + externalDir + "/*/manifest.json")));
        }
        List<String> imported = new ArrayList<>();
        for (Resource manifestResource : manifests) {
            String label = tx.execute(status -> {
                try {
                    return importVersion(manifestResource);
                } catch (IOException e) {
                    throw new IllegalStateException("Import tassonomia fallito: " + manifestResource, e);
                }
            });
            if (label != null) {
                imported.add(label);
            }
        }
        return imported;
    }

    private String importVersion(Resource manifestResource) throws IOException {
        byte[] manifestBytes = read(manifestResource);
        Manifest manifest = objectMapper.readValue(manifestBytes, Manifest.class);
        if (versions.findBySchemeAndVersionLabel(manifest.scheme(), manifest.versionLabel()).isPresent()) {
            return null;
        }
        byte[] nodesBytes = read(manifestResource.createRelative("nodes.csv"));
        Resource discrepancyResource = manifestResource.createRelative("discrepancies.csv");
        byte[] discrepancyBytes = discrepancyResource.exists() ? read(discrepancyResource) : new byte[0];

        TaxonomyVersion version = versions.save(new TaxonomyVersion(manifest.scheme(), manifest.versionLabel(),
                manifest.title(), manifest.sourceUrl(), manifest.sourceReference(), manifest.acquiredOn(),
                clock.instant(), sha256(manifestBytes, nodesBytes, discrepancyBytes)));

        Map<String, TaxonomyNode> byCode = new HashMap<>();
        Map<TaxonomyLevel, Integer> counts = new EnumMap<>(TaxonomyLevel.class);
        List<String> lines = lines(nodesBytes);
        for (String line : lines.subList(1, lines.size())) {
            String[] f = line.split(";", -1);
            if (f.length != 9) {
                throw new IllegalStateException("Riga non valida in nodes.csv di " + manifest.versionLabel() + ": " + line);
            }
            TaxonomyLevel level = TaxonomyLevel.valueOf(f[0]);
            TaxonomyNode parent = f[2].isBlank() ? null : byCode.get(f[2]);
            if (!f[2].isBlank() && parent == null) {
                throw new IllegalStateException("Padre " + f[2] + " non definito prima di " + f[1]);
            }
            TaxonomyNode node = nodes.save(new TaxonomyNode(version, level, f[1], parent, f[3], f[4],
                    Boolean.parseBoolean(f[5]), Boolean.parseBoolean(f[6]), Boolean.parseBoolean(f[7]),
                    Integer.parseInt(f[8])));
            byCode.put(node.getCode(), node);
            counts.merge(level, 1, Integer::sum);
        }
        if (manifest.expectedCounts() != null) {
            for (Map.Entry<TaxonomyLevel, Integer> e : manifest.expectedCounts().entrySet()) {
                int actual = counts.getOrDefault(e.getKey(), 0);
                if (actual != e.getValue()) {
                    throw new IllegalStateException("Conteggio " + e.getKey() + " di " + manifest.scheme() + " "
                            + manifest.versionLabel() + ": attesi " + e.getValue() + ", caricati " + actual);
                }
            }
        }
        List<String> dLines = lines(discrepancyBytes);
        for (String line : dLines.size() > 1 ? dLines.subList(1, dLines.size()) : List.<String>of()) {
            String[] f = line.split("\\|", -1);
            if (f.length != 5) {
                throw new IllegalStateException("Riga non valida in discrepancies.csv: " + line);
            }
            discrepancies.save(new TaxonomyDiscrepancy(version, f[0], f[1], f[2], f[3], f[4]));
        }
        if (manifest.active()) {
            versions.findBySchemeAndActiveTrueAndIdNot(manifest.scheme(), version.getId())
                    .forEach(v -> { v.setActive(false); versions.saveAndFlush(v); });
            version.setActive(true);
        }
        log.info("Tassonomia {} {} importata: {}", manifest.scheme(), manifest.versionLabel(), counts);
        return manifest.scheme() + " " + manifest.versionLabel();
    }

    private static byte[] read(Resource r) throws IOException {
        try (InputStream in = r.getInputStream()) {
            return in.readAllBytes();
        }
    }

    private static List<String> lines(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank()).toList();
    }

    static String sha256(byte[]... parts) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            for (byte[] p : parts) {
                md.update(p);
            }
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
