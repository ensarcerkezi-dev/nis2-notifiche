package it.cwbi.nis2.web.ui;

import it.cwbi.nis2.config.OrganizationProperties;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

/** Funzioni di formattazione richiamabili dai template come {@code @fmt}. */
@Component("fmt")
public class ViewFormat {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final ZoneId zone;

    public ViewFormat(OrganizationProperties organization) {
        this.zone = organization.zone();
    }

    public String dt(Instant i) {
        return i == null ? "" : i.atZone(zone).format(FMT);
    }

    public String remaining(Duration d) {
        if (d == null) return "";
        boolean negative = d.isNegative();
        Duration a = d.abs();
        long days = a.toDays();
        long hours = a.minusDays(days).toHours();
        long minutes = a.minusDays(days).minusHours(hours).toMinutes();
        String s = (days > 0 ? days + "g " : "") + hours + "h " + minutes + "m";
        return negative ? "scaduto da " + s : "mancano " + s;
    }

    public String shortHash(String h) {
        return h == null ? "" : h.substring(0, Math.min(12, h.length())) + "...";
    }
}
