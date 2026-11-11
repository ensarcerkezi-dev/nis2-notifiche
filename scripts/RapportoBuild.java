import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Genera docs/rapporto-build.md dai rapporti dell'ultima esecuzione di "mvn verify":
 * esito dei test (Surefire) e copertura (JaCoCo). Nessuna dipendenza oltre al JDK.
 *
 * Uso, dalla radice del repository dopo la build:   java scripts/RapportoBuild.java
 */
public class RapportoBuild {

    record Suite(String name, int tests, int failures, int errors, int skipped, double seconds) { }

    public static void main(String[] args) throws Exception {
        List<Suite> suites = new ArrayList<>();
        Path reports = Path.of("target", "surefire-reports");
        if (Files.isDirectory(reports)) {
            try (Stream<Path> files = Files.list(reports)) {
                for (Path f : files.filter(p -> p.getFileName().toString().matches("TEST-.*\\.xml")).sorted().toList()) {
                    String head = Files.readString(f, StandardCharsets.UTF_8);
                    head = head.substring(head.indexOf("<testsuite"), head.indexOf('>', head.indexOf("<testsuite")));
                    String name = attr(head, "name");
                    suites.add(new Suite(name.substring(name.lastIndexOf('.') + 1), Integer.parseInt(attr(head, "tests")),
                            Integer.parseInt(attr(head, "failures")), Integer.parseInt(attr(head, "errors")),
                            Integer.parseInt(attr(head, "skipped")), Double.parseDouble(attr(head, "time"))));
                }
            }
        }
        int tests = suites.stream().mapToInt(Suite::tests).sum();
        int failed = suites.stream().mapToInt(s -> s.failures() + s.errors()).sum();
        String commit = run("git", "rev-parse", "--short", "HEAD");
        boolean dirty = !run("git", "status", "--porcelain", "--", "src", "pom.xml").isBlank();

        StringBuilder out = new StringBuilder("# Rapporto dell'ultima build\n\n");
        out.append("- Data: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))).append('\n');
        out.append("- Versione del codice (commit): `").append(commit.isBlank() ? "n.d." : commit).append('`')
           .append(dirty ? " (con modifiche non ancora registrate a src o pom.xml)" : "").append('\n');
        out.append("- Java: ").append(System.getProperty("java.vendor")).append(' ').append(System.getProperty("java.version")).append('\n');
        out.append("- Sistema: ").append(System.getProperty("os.name")).append(' ').append(System.getProperty("os.arch")).append('\n');
        out.append("- Comando: `./mvnw clean verify`\n\n");
        out.append("| Classe di test | Test | Falliti | Errori | Saltati | Tempo (s) |\n|---|---:|---:|---:|---:|---:|\n");
        for (Suite s : suites) {
            out.append(String.format(Locale.ROOT, "| %s | %d | %d | %d | %d | %.2f |%n", s.name(), s.tests(), s.failures(),
                    s.errors(), s.skipped(), s.seconds()));
        }
        out.append(String.format(Locale.ROOT, "| **Totale** | **%d** | **%d** | **%d** | **%d** | %.2f |%n%n", tests,
                suites.stream().mapToInt(Suite::failures).sum(), suites.stream().mapToInt(Suite::errors).sum(),
                suites.stream().mapToInt(Suite::skipped).sum(), suites.stream().mapToDouble(Suite::seconds).sum()));
        out.append(coverage());
        out.append("Esito: ").append(tests > 0 && failed == 0 ? "**BUILD SUPERATA**" : "**BUILD NON SUPERATA**").append('\n');

        Files.writeString(Path.of("docs", "rapporto-build.md"), out.toString(), StandardCharsets.UTF_8);
        System.out.print(out);
    }

    /** Copertura complessiva dal rapporto CSV di JaCoCo (colonne *_MISSED / *_COVERED). */
    private static String coverage() throws Exception {
        Path csv = Path.of("target", "site", "jacoco", "jacoco.csv");
        if (!Files.exists(csv)) {
            return "";
        }
        List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
        List<String> header = List.of(lines.get(0).split(","));
        long[] sums = new long[header.size()];
        for (String line : lines.subList(1, lines.size())) {
            String[] cells = line.split(",");
            for (int i = 3; i < cells.length; i++) {
                sums[i] += Long.parseLong(cells[i]);
            }
        }
        StringBuilder sb = new StringBuilder("Copertura del codice applicativo (JaCoCo, " + (lines.size() - 1) + " classi): ");
        String[][] counters = {{"LINE", "righe"}, {"BRANCH", "diramazioni"}, {"METHOD", "metodi"}};
        for (int c = 0; c < counters.length; c++) {
            long missed = sums[header.indexOf(counters[c][0] + "_MISSED")];
            long covered = sums[header.indexOf(counters[c][0] + "_COVERED")];
            sb.append(c == 0 ? "" : ", ").append(counters[c][1]).append(' ')
              .append(String.format(Locale.ROOT, "%.1f%%", 100.0 * covered / Math.max(1, covered + missed)))
              .append(" (").append(covered).append('/').append(covered + missed).append(')');
        }
        return sb.append(".\n\n").toString();
    }

    private static String attr(String element, String name) {
        Matcher m = Pattern.compile("\\b" + name + "=\"([^\"]*)\"").matcher(element);
        return m.find() ? m.group(1) : "0";
    }

    private static String run(String... command) {
        try {
            Process p = new ProcessBuilder(command).redirectErrorStream(true).start();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String text = String.join("\n", r.lines().toList());
                return p.waitFor() == 0 ? text.trim() : "";
            }
        } catch (Exception e) {
            return "";
        }
    }
}
