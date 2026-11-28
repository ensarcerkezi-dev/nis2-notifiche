package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;

import com.networknt.schema.Error;
import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.service.JsonExporter;
import it.cwbi.nis2.support.GeneratedDocs;
import it.cwbi.nis2.support.IntegrationTest;
import it.cwbi.nis2.support.ScenarioSupport;
import it.cwbi.nis2.support.TestInfrastructure;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Il formato strutturato e' un contratto: ogni JSON prodotto dall'applicazione (bozza o trasmesso, per ciascuno
 * dei tre adempimenti, con e senza sezione di riclassificazione) deve essere valido rispetto allo schema
 * pubblicato in {@code docs/schema-notifica.json} (JSON Schema 2020-12). Se l'esportatore e lo schema
 * divergono, la build fallisce.
 */
@IntegrationTest
class JsonSchemaValidationIT {

    @Autowired ScenarioSupport scenario;
    @Autowired DocumentService documents;

    @Test
    void everyExportedDocumentConformsToThePublishedSchema() throws Exception {
        String schemaText = Files.readString(Path.of("docs", "schema-notifica.json"), StandardCharsets.UTF_8);
        assertThat(schemaText).contains("\"$id\": \"" + JsonExporter.SCHEMA_ID + "\"");
        Schema schema = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(schemaText);
        StringBuilder report = new StringBuilder("Validazione dei JSON esportati rispetto a docs/schema-notifica.json (JsonSchemaValidationIT)\n");

        scenario.clock().set(TestInfrastructure.T0);
        Incident i = scenario.register("VOP", "Schema: percorso completo con riclassificazione",
                ScenarioSupport.metrics(47, false, 480_000, "38"));
        Long id = i.getId();
        // bozza non ancora classificata
        check(schema, scenario.openDraft(id, DocumentType.PRE_NOTIFICA), report);

        scenario.classify(id, List.of("IS-3"), List.of("BC:IM_AV", "BC:SE_ME", "BC:RO_MA", "TT:AV_DD", "TT:VU_N-", "BC:IM_OT"),
                "Classificazione iniziale con un valore residuale annotato", java.util.Map.of("BC:IM_OT", "Ritardi nei pagamenti in uscita"));
        NotificationDocument pn = scenario.openDraft(id, DocumentType.PRE_NOTIFICA);
        scenario.save(pn, scenario.complete(pn));
        check(schema, scenario.transmit(pn), report);

        scenario.clock().advance(Duration.ofHours(30));
        NotificationDocument nt = scenario.openDraft(id, DocumentType.NOTIFICA);
        scenario.save(nt, scenario.complete(nt));
        check(schema, scenario.transmit(nt), report);

        scenario.clock().advance(Duration.ofDays(5));
        scenario.classify(id, List.of("IS-1", "IS-3"), List.of("BC:IM_AV", "BC:IM_DX", "BC:SE_HI", "BC:RO_MA", "TT:AV_DD", "TT:DE_PD"),
                "Riclassificazione tardiva: accertata l'esfiltrazione di dati personali");
        NotificationDocument rf = scenario.openDraft(id, DocumentType.RELAZIONE_FINALE);
        check(schema, rf, report); // bozza con sezione di riclassificazione
        scenario.save(rf, scenario.complete(rf));
        NotificationDocument sent = scenario.transmit(rf);
        check(schema, sent, report);
        assertThat(sent.getJsonContent()).contains("\"riclassificazioni\"").doesNotContain("\r");

        // controprova: lo schema rifiuta davvero un documento alterato
        String tampered = sent.getJsonContent().replace("\"tipo\" : \"RELAZIONE_FINALE\"", "\"tipo\" : \"RAPPORTO\"");
        assertThat(tampered).isNotEqualTo(sent.getJsonContent());
        assertThat(schema.validate(tampered, InputFormat.JSON)).isNotEmpty();
        report.append("Controprova (tipo documento alterato): rifiutato dallo schema\n");
        GeneratedDocs.write("verifica-schema-json.txt", report.toString());
    }

    private void check(Schema schema, NotificationDocument doc, StringBuilder report) {
        String json = documents.json(doc.getId());
        List<Error> errors = schema.validate(json, InputFormat.JSON);
        assertThat(errors).as("violazioni dello schema per " + doc.getDocumentUid() + " (" + doc.getStatus() + ")").isEmpty();
        report.append(String.format("%-24s %-10s valido%n", doc.getDocumentUid(), doc.getStatus()));
    }
}
