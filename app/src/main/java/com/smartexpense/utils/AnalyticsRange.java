package com.smartexpense.utils;

/** Keeps long analytics charts bounded while preserving daily detail for recent periods. */
public final class AnalyticsRange {
    private static final long DAILY_DETAIL_LIMIT_MILLIS = 62L * 24 * 60 * 60 * 1000;

    private AnalyticsRange() { }

    public static boolean usesMonthlyBuckets(long startDate, long endDate) {
        return endDate >= startDate && endDate - startDate > DAILY_DETAIL_LIMIT_MILLIS;
    }
}
