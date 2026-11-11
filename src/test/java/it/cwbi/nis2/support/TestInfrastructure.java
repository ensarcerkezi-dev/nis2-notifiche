package it.cwbi.nis2.support;

import com.zaxxer.hikari.HikariDataSource;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.time.Instant;
import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Infrastruttura dei test di integrazione: PostgreSQL REALE (non H2), cosi' trigger, indici parziali
 * e query native sono verificati sul DBMS di esercizio.
 * <ul>
 *   <li>default: PostgreSQL incorporato (zonky), nessuna installazione richiesta;</li>
 *   <li>se e' definita la variabile NIS2_TEST_JDBC_URL: istanza PostgreSQL esterna (es. in CI o in
 *       ambienti in cui l'utente e' root, dove initdb non puo' essere eseguito).</li>
 * </ul>
 * Lo schema viene ricreato (Flyway clean + migrate) all'avvio del contesto.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestInfrastructure {

    public static final Instant T0 = Instant.parse("2026-11-10T07:40:00Z"); // 08:40 ora di Roma

    @Bean
    @Primary
    public MutableClock testClock() {
        return new MutableClock(T0);
    }

    @Bean
    @Primary
    public DataSource testDataSource() throws IOException {
        String url = System.getenv("NIS2_TEST_JDBC_URL");
        if (url != null && !url.isBlank()) {
            HikariDataSource ds = new HikariDataSource();
            ds.setJdbcUrl(url);
            ds.setUsername(System.getenv().getOrDefault("NIS2_TEST_JDBC_USER", "postgres"));
            ds.setPassword(System.getenv().getOrDefault("NIS2_TEST_JDBC_PASSWORD", ""));
            return ds;
        }
        EmbeddedPostgres pg = EmbeddedPostgres.builder().start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try { pg.close(); } catch (IOException ignored) { }
        }));
        return pg.getPostgresDatabase();
    }

    @Bean
    public FlywayMigrationStrategy cleanMigrate() {
        return flyway -> {
            flyway.clean();
            flyway.migrate();
        };
    }
}
