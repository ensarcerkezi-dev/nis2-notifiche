package it.cwbi.nis2.config;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

/**
 * Profilo "demo": avvia un PostgreSQL reale incorporato (binari scaricati da Maven Central),
 * cosi' l'applicazione si prova con un solo comando senza installare il DBMS.
 * In produzione si usa il profilo di default con un PostgreSQL esterno.
 * <p>
 * La porta e' configurabile ({@code NIS2_EMBEDDED_PG_PORT}) per poter avviare piu' istanze dimostrative
 * sulla stessa macchina, insieme a {@code PORT} per la porta HTTP.
 */
@Configuration
@Profile("demo")
public class EmbeddedPostgresConfig {

    @Bean(destroyMethod = "close")
    public EmbeddedPostgres embeddedPostgres(@Value("${app.embedded-postgres.port:54329}") int port) throws IOException {
        return EmbeddedPostgres.builder().setPort(port).start();
    }

    @Bean
    @Primary
    public DataSource dataSource(EmbeddedPostgres postgres) {
        return postgres.getPostgresDatabase();
    }
}
