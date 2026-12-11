package com.smartexpense;

import com.smartexpense.models.RecurringTransaction;
import com.smartexpense.repositories.ExpenseRepository;
import org.junit.Test;
import java.util.Calendar;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class RecurringTransactionTest {

    @Test
    public void testDailyOccurrence() {
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.JANUARY, 10, 10, 0, 0);
        long current = cal.getTimeInMillis();

        long next = ExpenseRepository.computeNextOccurrence(current, RecurringTransaction.FREQ_DAILY);
        Calendar nextCal = Calendar.getInstance();
        nextCal.setTimeInMillis(next);

        assertEquals(11, nextCal.get(Calendar.DAY_OF_MONTH));
        assertEquals(Calendar.JANUARY, nextCal.get(Calendar.MONTH));
    }

    @Test
    public void testMonthlyOccurrence() {
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.JANUARY, 15, 10, 0, 0);
        long current = cal.getTimeInMillis();

        long next = ExpenseRepository.computeNextOccurrence(current, RecurringTransaction.FREQ_MONTHLY);
        Calendar nextCal = Calendar.getInstance();
        nextCal.setTimeInMillis(next);

        assertEquals(15, nextCal.get(Calendar.DAY_OF_MONTH));
        assertEquals(Calendar.FEBRUARY, nextCal.get(Calendar.MONTH));
    }

    @Test
    public void testYearlyOccurrence() {
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.MARCH, 1, 10, 0, 0);
        long current = cal.getTimeInMillis();

        long next = ExpenseRepository.computeNextOccurrence(current, RecurringTransaction.FREQ_YEARLY);
        Calendar nextCal = Calendar.getInstance();
        nextCal.setTimeInMillis(next);

        assertEquals(2027, nextCal.get(Calendar.YEAR));
        assertEquals(Calendar.MARCH, nextCal.get(Calendar.MONTH));
    }
}
