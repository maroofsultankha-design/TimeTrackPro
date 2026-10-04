package com.timetrack.util;

/** Small helpers for formatting durations. */
public final class TimeUtil {
    private TimeUtil() { }

    /** Formats seconds as HH:MM:SS (e.g. 3725 -> "01:02:05"). */
    public static String formatHMS(long totalSeconds) {
        long s = Math.max(0, totalSeconds);
        return String.format("%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }
}
