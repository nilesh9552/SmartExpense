package com.smartexpense;

import com.smartexpense.utils.CurrencyHelper;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class CurrencyHelperTest {

    @Test
    public void testSupportedCurrenciesIncludeInr() {
        List<CurrencyHelper.CurrencyItem> list = CurrencyHelper.getSupportedCurrencies();
        assertNotNull(list);
        assertTrue(list.size() >= 5);

        boolean foundInr = false;
        for (CurrencyHelper.CurrencyItem item : list) {
            if ("INR".equalsIgnoreCase(item.getCode())) {
                foundInr = true;
                assertEquals("₹", item.getSymbol());
                break;
            }
        }
        assertTrue("INR should be in supported currencies", foundInr);
    }

    @Test
    public void testSymbolLookup() {
        assertEquals("₹", CurrencyHelper.getSymbolForCode("INR"));
        assertEquals("$", CurrencyHelper.getSymbolForCode("USD"));
        assertEquals("€", CurrencyHelper.getSymbolForCode("EUR"));
    }
}
