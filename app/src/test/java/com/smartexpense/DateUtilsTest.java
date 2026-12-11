package com.smartexpense;

import com.smartexpense.utils.DateUtils;
import org.junit.Test;
import java.util.Calendar;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DateUtilsTest {

    @Test
    public void testStartAndEndOfDay() {
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.NOVEMBER, 26, 14, 30, 45);
        long now = cal.getTimeInMillis();

        long start = DateUtils.getStartOfDay(now);
        long end = DateUtils.getEndOfDay(now);

        Calendar startCal = Calendar.getInstance();
        startCal.setTimeInMillis(start);
        assertEquals(0, startCal.get(Calendar.HOUR_OF_DAY));
        assertEquals(0, startCal.get(Calendar.MINUTE));
        assertEquals(0, startCal.get(Calendar.SECOND));
        assertEquals(0, startCal.get(Calendar.MILLISECOND));

        Calendar endCal = Calendar.getInstance();
        endCal.setTimeInMillis(end);
        assertEquals(23, endCal.get(Calendar.HOUR_OF_DAY));
        assertEquals(59, endCal.get(Calendar.MINUTE));
        assertEquals(59, endCal.get(Calendar.SECOND));
        assertEquals(999, endCal.get(Calendar.MILLISECOND));

        assertTrue(end > start);
        assertEquals(86400000 - 1, end - start);
    }

    @Test
    public void testSameDayCheck() {
        Calendar cal1 = Calendar.getInstance();
        cal1.set(2026, Calendar.NOVEMBER, 26, 9, 0, 0);

        Calendar cal2 = Calendar.getInstance();
        cal2.set(2026, Calendar.NOVEMBER, 26, 21, 30, 0);

        Calendar cal3 = Calendar.getInstance();
        cal3.set(2026, Calendar.NOVEMBER, 27, 9, 0, 0);

        assertTrue(DateUtils.isSameDay(cal1, cal2));
        assertFalse(DateUtils.isSameDay(cal1, cal3));
    }
}
