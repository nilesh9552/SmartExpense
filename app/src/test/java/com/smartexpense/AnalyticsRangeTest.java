package com.smartexpense;

import com.smartexpense.utils.AnalyticsRange;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AnalyticsRangeTest {
    private static final long DAY = 24L * 60 * 60 * 1000;

    @Test
    public void keepsDailyBucketsForShortRanges() {
        assertFalse(AnalyticsRange.usesMonthlyBuckets(0, 62 * DAY));
    }

    @Test
    public void switchesToMonthlyBucketsForLongRanges() {
        assertTrue(AnalyticsRange.usesMonthlyBuckets(0, 63 * DAY));
        assertTrue(AnalyticsRange.usesMonthlyBuckets(0, 20L * 365 * DAY));
    }

    @Test
    public void rejectsReversedRanges() {
        assertFalse(AnalyticsRange.usesMonthlyBuckets(2 * DAY, DAY));
    }
}
