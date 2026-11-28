package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import it.cwbi.nis2.domain.DocumentStatus;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.support.IntegrationTest;
import it.cwbi.nis2.support.ScenarioSupport;
import it.cwbi.nis2.support.TestInfrastructure;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Immutabilita' in profondita': anche una bozza SOSTITUITA (congelata come evidenza dopo una
 * riclassificazione) non puo' essere cancellata con SQL diretto. Copre il difetto corretto dalla
 * migrazione V6 (il trigger di V2 lasciava passare la DELETE delle bozze sostituite).
 */
@IntegrationTest
class ImmutabilityDeleteIT {

    private static final List<String> BASE = List.of("BC:IM_AV", "BC:SE_ME", "BC:RO_MA", "TT:AV_DD");

    @Autowired ScenarioSupport scenario;
    @Autowired DocumentService documents;
    @Autowired JdbcTemplate jdbc;

    @Test
    void aSupersededDraftCannotBeDeletedDirectlyInSql() {
        scenario.clock().set(TestInfrastructure.T0);
        Incident i = scenario.register("VOP", "Immutabilita': DELETE SQL su bozza sostituita", ScenarioSupport.metrics(40, false, 0, "30"));
        scenario.classify(i.getId(), List.of("IS-3"), BASE, "Classificazione iniziale da triage SOC");

        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        scenario.save(pn, scenario.complete(pn));
        scenario.transmit(pn);
        NotificationDocument nt = scenario.openDraft(i.getId(), DocumentType.NOTIFICA);
        Long ntId = nt.getId();

        // riclassificazione dopo un invio: la bozza di notifica viene congelata e sostituita
        scenario.classify(i.getId(), List.of("IS-1", "IS-3"),
                List.of("BC:IM_AV", "BC:IM_DX", "BC:SE_HI", "BC:RO_MA", "TT:AV_DD"),
                "Riclassificazione dopo la pre-notifica: esfiltrazione di dati");
        assertThat(documents.get(ntId).getStatus()).isEqualTo(DocumentStatus.SOSTITUITO);

        assertThatThrownBy(() -> jdbc.update("DELETE FROM notification_document WHERE id = ?", ntId))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("NIS2-IMMUTABLE");
    }
}
