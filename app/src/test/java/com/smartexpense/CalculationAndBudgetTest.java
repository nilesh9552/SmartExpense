package com.smartexpense;

import com.smartexpense.models.CategoryBudget;
import com.smartexpense.models.CategorySummary;
import com.smartexpense.models.Expense;
import com.smartexpense.models.Income;
import org.junit.Test;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CalculationAndBudgetTest {

    @Test
    public void testNetBalanceCalculation() {
        double incomeTotal = 75000.0;
        double expenseTotal = 32450.50;
        double netBalance = incomeTotal - expenseTotal;

        assertEquals(42549.50, netBalance, 0.001);
    }

    @Test
    public void testBudgetPercentageNormal() {
        CategoryBudget budget = new CategoryBudget("Food", 10000.0, 4500.0);
        assertEquals(45, budget.getPercentageUsed());
    }

    @Test
    public void testBudgetPercentageCappedAt100() {
        CategoryBudget budget = new CategoryBudget("Shopping", 5000.0, 7500.0);
        assertEquals(100, budget.getPercentageUsed());
    }

    @Test
    public void testBudgetPercentageZeroBudget() {
        CategoryBudget budget = new CategoryBudget("Travel", 0.0, 100.0);
        assertEquals(0, budget.getPercentageUsed());
    }

    @Test
    public void testCategoryAggregation() {
        List<Expense> list = new ArrayList<>();
        list.add(new Expense("Lunch", 250.0, "Food", "UPI", System.currentTimeMillis(), ""));
        list.add(new Expense("Dinner", 450.0, "Food", "Cash", System.currentTimeMillis(), ""));
        list.add(new Expense("Metro", 60.0, "Transport", "UPI", System.currentTimeMillis(), ""));

        Map<String, Double> map = new HashMap<>();
        double total = 0.0;
        for (Expense e : list) {
            total += e.getAmount();
            map.put(e.getCategory(), map.getOrDefault(e.getCategory(), 0.0) + e.getAmount());
        }

        assertEquals(760.0, total, 0.001);
        assertEquals(700.0, map.get("Food"), 0.001);
        assertEquals(60.0, map.get("Transport"), 0.001);

        float foodPct = (float) ((map.get("Food") / total) * 100);
        assertTrue(foodPct > 90f);
    }
}
