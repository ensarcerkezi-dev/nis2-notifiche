package it.cwbi.nis2.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** L'orologio e' un bean: i test simulano lo scorrere di 24h/72h/1 mese senza attese reali. */
@Configuration
public class ClockConfig {
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
