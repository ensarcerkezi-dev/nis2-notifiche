package it.cwbi.nis2.config;

import it.cwbi.nis2.validation.TipologiaSoggetto;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Profilo del soggetto NIS usato per precompilare la sezione A dei documenti. */
@ConfigurationProperties(prefix = "app.organization")
public record OrganizationProperties(
        String denominazione,
        String codiceFiscale,
        TipologiaSoggetto tipologia,
        String settore,
        String referenteNome,
        String referenteEmail,
        String referenteTelefono,
        String zoneId,
        java.math.BigDecimal fatturatoAnnuoEur) {

    /** Fatturato annuo dell'esercizio precedente (0 se non configurato). */
    public java.math.BigDecimal turnover() {
        return fatturatoAnnuoEur == null ? java.math.BigDecimal.ZERO : fatturatoAnnuoEur;
    }

    public java.time.ZoneId zone() {
        return java.time.ZoneId.of(zoneId == null || zoneId.isBlank() ? "Europe/Rome" : zoneId);
    }
}
