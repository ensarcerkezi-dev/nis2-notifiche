package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;

import it.cwbi.nis2.support.GeneratedDocs;
import it.cwbi.nis2.support.IntegrationTest;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Table;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Genera ER diagram (Mermaid) e data dictionary interrogando il catalogo di PostgreSQL dopo le
 * migrazioni Flyway: le entita' dell'ER sono per costruzione quelle presenti nel DDL. Verifica inoltre
 * che l'insieme delle tabelle coincida con quello delle entita' JPA (ddl-auto=validate fa il resto).
 */
@IntegrationTest
class SchemaDocumentationIT {

    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManagerFactory emf;

    @Test
    void erDiagramAndDataDictionaryAreDerivedFromTheDdl() throws Exception {
        List<String> tables = jdbc.queryForList("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public' AND table_type = 'BASE TABLE' AND table_name <> 'flyway_schema_history'
                ORDER BY table_name""", String.class);

        Set<String> entityTables = emf.getMetamodel().getEntities().stream()
                .map(e -> e.getJavaType().getAnnotation(Table.class).name())
                .collect(Collectors.toCollection(TreeSet::new));
        assertThat(new TreeSet<>(tables)).isEqualTo(entityTables);

        List<Map<String, Object>> columns = jdbc.queryForList("""
                SELECT c.table_name, c.column_name, c.ordinal_position,
                       CASE WHEN c.data_type = 'character varying' THEN 'varchar(' || c.character_maximum_length || ')'
                            WHEN c.data_type = 'numeric' THEN 'numeric(' || c.numeric_precision || ',' || c.numeric_scale || ')'
                            WHEN c.data_type = 'timestamp with time zone' THEN 'timestamptz'
                            ELSE c.data_type END AS type,
                       c.is_nullable,
                       col_description(format('public.%I', c.table_name)::regclass, c.ordinal_position) AS comment
                FROM information_schema.columns c
                WHERE c.table_schema = 'public' AND c.table_name <> 'flyway_schema_history'
                ORDER BY c.table_name, c.ordinal_position""");
        List<Map<String, Object>> fks = jdbc.queryForList("""
                SELECT tc.table_name AS child, kcu.column_name AS fk_column, ccu.table_name AS parent
                FROM information_schema.table_constraints tc
                JOIN information_schema.key_column_usage kcu ON tc.constraint_name = kcu.constraint_name AND tc.table_schema = kcu.table_schema
                JOIN information_schema.constraint_column_usage ccu ON tc.constraint_name = ccu.constraint_name AND tc.table_schema = ccu.table_schema
                WHERE tc.constraint_type = 'FOREIGN KEY' AND tc.table_schema = 'public'
                ORDER BY tc.table_name, kcu.column_name""");
        Set<String> fkCols = fks.stream().map(f -> f.get("child") + "." + f.get("fk_column")).collect(Collectors.toSet());

        // --- ER diagram Mermaid
        StringBuilder er = new StringBuilder("erDiagram\n");
        for (String t : tables) {
            er.append("    ").append(t).append(" {\n");
            for (Map<String, Object> c : columns) {
                if (!t.equals(c.get("table_name"))) continue;
                String col = (String) c.get("column_name");
                String type = ((String) c.get("type")).replace("(", "_").replace(",", "_").replace(")", "");
                String key = col.equals("id") ? " PK" : fkCols.contains(t + "." + col) ? " FK" : "";
                er.append("        ").append(type).append(' ').append(col).append(key).append('\n');
            }
            er.append("    }\n");
        }
        for (Map<String, Object> f : fks) {
            er.append("    ").append(f.get("parent")).append(" ||--o{ ").append(f.get("child"))
              .append(" : \"").append(f.get("fk_column")).append("\"\n");
        }
        GeneratedDocs.write("er-diagram.mmd", er.toString());

        // --- data dictionary Markdown
        StringBuilder dd = new StringBuilder("# Data dictionary (generato dal catalogo PostgreSQL)\n\n");
        for (String t : tables) {
            String tableComment = jdbc.queryForObject("SELECT obj_description(format('public.%I', ?::text)::regclass, 'pg_class')",
                    String.class, t);
            dd.append("## ").append(t).append("\n\n").append(tableComment == null ? "" : tableComment).append("\n\n")
              .append("| Colonna | Tipo | Null | Chiave | Descrizione |\n|---|---|---|---|---|\n");
            for (Map<String, Object> c : columns) {
                if (!t.equals(c.get("table_name"))) continue;
                String col = (String) c.get("column_name");
                String key = col.equals("id") ? "PK" : fkCols.contains(t + "." + col)
                        ? "FK -> " + fks.stream().filter(f -> t.equals(f.get("child")) && col.equals(f.get("fk_column")))
                                .map(f -> (String) f.get("parent")).findFirst().orElse("") : "";
                dd.append("| ").append(col).append(" | ").append(c.get("type")).append(" | ")
                  .append("YES".equals(c.get("is_nullable")) ? "si" : "no").append(" | ").append(key).append(" | ")
                  .append(c.get("comment") == null ? "" : c.get("comment")).append(" |\n");
                assertThat(c.get("comment")).as("commento mancante su " + t + "." + col).isNotNull();
            }
            dd.append('\n');
        }
        GeneratedDocs.write("dizionario-dati.md", dd.toString());
        GeneratedDocs.write("ddl-tabelle.txt", String.join("\n", tables) + "\n");
    }
}
