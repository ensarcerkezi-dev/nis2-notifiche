package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;

import it.cwbi.nis2.support.IntegrationTest;
import it.cwbi.nis2.support.ScenarioSupport;
import it.cwbi.nis2.support.TestInfrastructure;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Durante un incidente esteso piu' operatori registrano eventi nello stesso momento. Il codice INC-AAAA-NNNN
 * deriva dal numero di incidenti dell'anno: senza serializzazione due transazioni concorrenti leggono lo stesso
 * conteggio e la seconda fallisce sul vincolo di unicita'. Il lock consultivo di PostgreSQL
 * ({@code pg_advisory_xact_lock}) mette in coda le registrazioni dello stesso anno.
 */
@IntegrationTest
class ConcurrentRegistrationIT {

    private static final int OPERATORS = 8;

    @Autowired ScenarioSupport scenario;

    @Test
    void simultaneousRegistrationsReceiveDistinctProgressiveCodes() throws Exception {
        scenario.clock().set(TestInfrastructure.T0);
        ExecutorService pool = Executors.newFixedThreadPool(OPERATORS);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> pending = new ArrayList<>();
        try {
            for (int n = 0; n < OPERATORS; n++) {
                int operator = n;
                pending.add(pool.submit(() -> {
                    start.await();
                    return scenario.register("HB", "Registrazione concorrente n. " + operator,
                            ScenarioSupport.metrics(5, false, 10, "1")).getCode();
                }));
            }
            start.countDown();
            List<String> codes = new ArrayList<>();
            for (Future<String> f : pending) {
                codes.add(f.get(60, TimeUnit.SECONDS)); // un fallimento (codice duplicato) emerge qui come eccezione
            }
            assertThat(codes).hasSize(OPERATORS).doesNotHaveDuplicates()
                    .allMatch(c -> c.matches("INC-2026-\\d{4}"));
        } finally {
            pool.shutdownNow();
        }
    }
}
