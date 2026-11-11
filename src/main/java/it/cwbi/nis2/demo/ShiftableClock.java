package it.cwbi.nis2.demo;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Orologio di sistema con scostamento impostabile: usato solo per generare dati dimostrativi "nel passato". */
public class ShiftableClock extends Clock {
    private volatile Duration offset = Duration.ZERO;

    public void setPointInTime(Instant instant) { this.offset = Duration.between(Instant.now(), instant); }

    public void reset() { this.offset = Duration.ZERO; }

    @Override public ZoneId getZone() { return ZoneOffset.UTC; }

    @Override public Clock withZone(ZoneId zone) { return this; }

    @Override public Instant instant() { return Instant.now().plus(offset); }
}
