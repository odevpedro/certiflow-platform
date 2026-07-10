package com.certiflow.shared.util;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

public final class ClockUtil {

    private static volatile Clock clock = Clock.systemUTC();

    private ClockUtil() {}

    public static Clock getClock() {
        return clock;
    }

    public static void setClock(Clock newClock) {
        clock = newClock != null ? newClock : Clock.systemUTC();
    }

    public static Instant now() {
        return Instant.now(clock);
    }

    public static ZoneId getZone() {
        return clock.getZone();
    }

    public static long currentTimeMillis() {
        return clock.millis();
    }
}
