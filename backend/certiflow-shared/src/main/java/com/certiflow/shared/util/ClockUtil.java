package com.certiflow.shared.util;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

public final class ClockUtil {

    /** Time source used for timestamps and deterministic tests. */
    private static volatile Clock clock = Clock.systemUTC();

    private ClockUtil() {
    }

    /** Return the configured time source. */
    public static Clock getClock() {
        return clock;
    }

    /** Install a clock or pass null to restore system UTC time. */
    public static void setClock(final Clock newClock) {
        clock = newClock != null ? newClock : Clock.systemUTC();
    }

    /** Read the current instant from the configured clock. */
    public static Instant now() {
        return Instant.now(clock);
    }

    /** Return the zone used by the current clock. */
    public static ZoneId getZone() {
        return clock.getZone();
    }

    /** Read milliseconds since the Unix epoch. */
    public static long currentTimeMillis() {
        return clock.millis();
    }
}
