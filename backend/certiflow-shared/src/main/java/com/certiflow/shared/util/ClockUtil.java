package com.certiflow.shared.util;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

public final class ClockUtil {

    /** Time source used for timestamps and deterministic tests. */
    private static volatile Clock clock = Clock.systemUTC();

    private ClockUtil() {
    }

    /**
     * Return the configured time source.
     *
     * @return current time source
     */
    public static Clock getClock() {
        return clock;
    }

    /**
     * Install a clock or pass null to restore system UTC time.
     *
     * @param newClock replacement clock or null for UTC
     */
    public static void setClock(final Clock newClock) {
        clock = newClock != null ? newClock : Clock.systemUTC();
    }

    /**
     * Read the current instant from the configured clock.
     *
     * @return current instant
     */
    public static Instant now() {
        return Instant.now(clock);
    }

    /**
     * Return the zone used by the current clock.
     *
     * @return zone of the configured clock
     */
    public static ZoneId getZone() {
        return clock.getZone();
    }

    /**
     * Read milliseconds since the Unix epoch.
     *
     * @return milliseconds from the Unix epoch
     */
    public static long currentTimeMillis() {
        return clock.millis();
    }
}
