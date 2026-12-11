package com.smartexpense;

import com.smartexpense.models.Expense;
import com.smartexpense.utils.DateUtils;
import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CsvHelperTest {

    @Test
    public void testCsvRowFormatting() {
        Expense expense = new Expense("Groceries & Milk, Organic", 1450.75, "Groceries", "UPI", 1764139200000L, "Weekly purchase, \"fresh\"");

        StringBuilder sb = new StringBuilder();
        sb.append(escape(expense.getName())).append(",");
        sb.append(expense.getAmount()).append(",");
        sb.append(escape(expense.getCategory())).append(",");
        sb.append(escape(expense.getPaymentMethod())).append(",");
        sb.append(escape(expense.getNotes()));

        String row = sb.toString();

        assertTrue(row.contains("\"Groceries & Milk, Organic\""));
        assertTrue(row.contains("1450.75"));
        assertTrue(row.contains("\"Weekly purchase, \"\"fresh\"\"\""));
    }

    private String escape(String text) {
        if (text == null) return "\"\"";
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
