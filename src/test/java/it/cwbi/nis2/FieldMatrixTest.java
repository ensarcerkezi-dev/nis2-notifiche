package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;

import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.service.FieldCatalog;
import it.cwbi.nis2.service.FieldCatalog.Cell;
import it.cwbi.nis2.support.GeneratedDocs;
import jakarta.validation.Validation;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * La matrice campo/adempimento e' GENERATA dal codice. Il test la scrive in docs/generated e
 * verifica che coincida con la copia riportata nella relazione (docs/matrice-campi.md):
 * se qualcuno modifica un vincolo senza aggiornare la relazione, la build fallisce.
 */
class FieldMatrixTest {

    private final FieldCatalog catalog = new FieldCatalog(Validation.buildDefaultValidatorFactory().getValidator());

    @Test
    void matrixIsGeneratedAndMatchesTheReport() throws Exception {
        String generated = catalog.matrixMarkdown();
        GeneratedDocs.write("matrice-campi.md", generated);
        Path reported = Path.of("docs/matrice-campi.md");
        if (Files.exists(reported)) {
            assertThat(Files.readString(reported, StandardCharsets.UTF_8))
                    .as("la matrice in relazione deve coincidere con quella generata dal codice")
                    .isEqualTo(generated);
        }
    }

    @Test
    void obligationsAreDifferentiatedPerFulfilment() {
        assertThat(catalog.field("denominazioneSoggetto").cells())
                .containsEntry(DocumentType.PRE_NOTIFICA, Cell.O)
                .containsEntry(DocumentType.NOTIFICA, Cell.O)
                .containsEntry(DocumentType.RELAZIONE_FINALE, Cell.O);
        assertThat(catalog.field("valutazioneImpatto").cells())
                .containsEntry(DocumentType.PRE_NOTIFICA, Cell.N)
                .containsEntry(DocumentType.NOTIFICA, Cell.O);
        assertThat(catalog.field("indicatoriCompromissione").cells())
                .containsEntry(DocumentType.NOTIFICA, Cell.F);
        assertThat(catalog.field("descrizioneDettagliata").cells())
                .containsEntry(DocumentType.NOTIFICA, Cell.N)
                .containsEntry(DocumentType.RELAZIONE_FINALE, Cell.O);
        assertThat(catalog.field("impattoTransfrontalieroDescrizione").cells())
                .containsEntry(DocumentType.RELAZIONE_FINALE, Cell.C);
        assertThat(catalog.requiredCount().get(DocumentType.PRE_NOTIFICA))
                .isLessThan(catalog.requiredCount().get(DocumentType.NOTIFICA));
        assertThat(catalog.requiredCount().get(DocumentType.NOTIFICA))
                .isLessThan(catalog.requiredCount().get(DocumentType.RELAZIONE_FINALE));
    }
}
