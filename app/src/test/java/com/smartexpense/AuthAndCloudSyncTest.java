package com.smartexpense;

import com.smartexpense.fragments.DashboardFragment;
import com.smartexpense.models.AdminDashboardMetrics;
import com.smartexpense.models.Category;
import com.smartexpense.models.DebtRecord;
import com.smartexpense.models.Expense;
import com.smartexpense.models.HistoryItem;
import com.smartexpense.models.Income;
import com.smartexpense.models.SavingsGoal;
import com.smartexpense.models.UserProfile;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.UpiNotificationParser;
import com.smartexpense.utils.ValidationUtils;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AuthAndCloudSyncTest {

    @Test
    public void testEmailValidation() {
        assertTrue(ValidationUtils.isValidEmail("nilesh@example.com"));
        assertTrue(ValidationUtils.isValidEmail("user.name+tag@domain.co.in"));
        assertFalse(ValidationUtils.isValidEmail(""));
        assertFalse(ValidationUtils.isValidEmail("not-an-email"));
        assertFalse(ValidationUtils.isValidEmail("user@domain"));
    }

    @Test
    public void testPasswordAndConfirmationValidation() {
        assertFalse(ValidationUtils.isValidPassword("12345"));
        assertTrue(ValidationUtils.isValidPassword("123456"));
        assertTrue(ValidationUtils.doPasswordsMatch("secret123", "secret123"));
        assertFalse(ValidationUtils.doPasswordsMatch("secret123", "secret124"));
    }

    @Test
    public void testOccupationAndMobileValidation() {
        for (String occ : UserProfile.OCCUPATIONS) {
            assertTrue(ValidationUtils.isValidOccupation(occ));
        }
        assertFalse(ValidationUtils.isValidOccupation("InvalidRole"));

        // Mobile is optional
        assertTrue(ValidationUtils.isValidOptionalMobile(""));
        assertTrue(ValidationUtils.isValidOptionalMobile(null));
        assertTrue(ValidationUtils.isValidOptionalMobile("+91 9876543210"));
        assertFalse(ValidationUtils.isValidOptionalMobile("123"));
        assertFalse(ValidationUtils.isValidOptionalMobile("abc1234567"));
    }

    @Test
    public void testNonNegativeIncomeAndBudgetParsing() {
        assertEquals(0.0, ValidationUtils.parseNonNegativeAmount("0"), 0.001);
        assertEquals(55000.50, ValidationUtils.parseNonNegativeAmount("55000.50"), 0.001);
        assertNull(ValidationUtils.parseNonNegativeAmount("-100"));
        assertNull(ValidationUtils.parseNonNegativeAmount(""));
        assertNull(ValidationUtils.parseNonNegativeAmount("abc"));
    }

    @Test
    public void testUserProfileDefaultsAndStatus() {
        UserProfile profile = new UserProfile(
                "uid-123",
                "Nilesh Jagtao",
                "nilesh@example.com",
                "",
                60000.0,
                25000.0,
                "Salaried / Job"
        );
        assertEquals(UserProfile.ROLE_USER, profile.getRole());
        assertEquals(UserProfile.STATUS_ACTIVE, profile.getAccountStatus());
        assertFalse(profile.isDisabled());
        assertTrue(profile.isRecentlyActive(System.currentTimeMillis()));

        profile.setAccountStatus(UserProfile.STATUS_DISABLED);
        assertTrue(profile.isDisabled());
        assertFalse(profile.isRecentlyActive(System.currentTimeMillis()));
    }

    @Test
    public void testExpenseFirestoreMappingPreservesAllRequiredFields() {
        long now = System.currentTimeMillis();
        Expense expense = new Expense("Groceries", 1250.75, "Food", "UPI", now, "Weekly vegetables");
        expense.setUserId("user-uid-1");

        Map<String, Object> doc = FirebaseSyncManager.expenseToFirestoreMap(expense, "user-uid-1");

        assertEquals(expense.getSyncId(), doc.get("expenseId"));
        assertEquals("Groceries", doc.get("title"));
        assertEquals(1250.75, (Double) doc.get("amount"), 0.001);
        assertEquals("Food", doc.get("category"));
        assertEquals("Weekly vegetables", doc.get("description"));
        assertEquals(now, doc.get("date"));
        assertEquals(expense.getCreatedAt(), doc.get("createdAt"));
        assertEquals("user-uid-1", doc.get("userId"));
        assertNotNull(doc.get("syncId"));
    }

    @Test
    public void testAdminMetricsDefaults() {
        AdminDashboardMetrics metrics = new AdminDashboardMetrics();
        assertEquals(0, metrics.totalRegisteredUsers);
        assertEquals(0, metrics.activeAccountUsers);
        assertEquals(0, metrics.totalExpenseCount);
        assertNotNull(metrics.users);
    }

    @Test
    public void testOtpValidation() {
        assertTrue(ValidationUtils.isValidOtp("123456"));
        assertTrue(ValidationUtils.isValidOtp(" 004219 "));
        assertFalse(ValidationUtils.isValidOtp("12345"));
        assertFalse(ValidationUtils.isValidOtp("1234567"));
        assertFalse(ValidationUtils.isValidOtp("12ab56"));
        assertFalse(ValidationUtils.isValidOtp(""));
        assertFalse(ValidationUtils.isValidOtp(null));
    }

    @Test
    public void testHistoryItemWrapsExpenseAndIncome() {
        long now = System.currentTimeMillis();
        Expense expense = new Expense("Lunch", 250.0, "Food", "UPI", now, "");
        expense.setId(10L);
        Income income = new Income("Salary", 50000.0, "Salary", "Bank Transfer", now + 1000L, "");
        income.setId(20L);

        HistoryItem expItem = HistoryItem.fromExpense(expense);
        HistoryItem incItem = HistoryItem.fromIncome(income);

        assertFalse(expItem.isIncome());
        assertEquals("Lunch", expItem.getName());
        assertEquals(250.0, expItem.getAmount(), 0.001);
        assertEquals(10L, expItem.getId());

        assertTrue(incItem.isIncome());
        assertEquals("Salary", incItem.getName());
        assertEquals(50000.0, incItem.getAmount(), 0.001);
        assertEquals(20L, incItem.getId());
    }

    @Test
    public void testUpiNotificationParser() {
        UpiNotificationParser.ParsedTransaction expense = UpiNotificationParser.parse(
                "GPay",
                "Paid ₹245.50 to Swiggy via UPI"
        );
        assertNotNull(expense);
        assertFalse(expense.isIncome);
        assertEquals(245.50, expense.amount, 0.001);
        assertEquals("Swiggy", expense.title);

        UpiNotificationParser.ParsedTransaction income = UpiNotificationParser.parse(
                "PhonePe",
                "Received Rs. 1,500 from Rahul via UPI"
        );
        assertNotNull(income);
        assertTrue(income.isIncome);
        assertEquals(1500.0, income.amount, 0.001);
        assertEquals("Rahul", income.title);

        assertNull(UpiNotificationParser.parse("Bank OTP", "Your OTP for ₹500 is 123456"));
        assertNull(UpiNotificationParser.parse("Promo", "Win ₹1000 cashback up to 50%"));
    }

    @Test
    public void testDebtRecordAndSavingsGoalCalculations() {
        DebtRecord lend = new DebtRecord("Amit", 1200.0, DebtRecord.TYPE_LEND, "Dinner split", 0L);
        assertFalse(lend.isSettled());
        assertEquals(DebtRecord.TYPE_LEND, lend.getType());

        SavingsGoal goal = new SavingsGoal("Emergency Fund", 10000.0, 2500.0, 0L);
        assertEquals(25, goal.getProgressPercentage());
        assertEquals(7500.0, goal.getRemainingAmount(), 0.001);
        assertFalse(goal.isCompleted());

        goal.setSavedAmount(12000.0);
        assertEquals(100, goal.getProgressPercentage());
        assertEquals(0.0, goal.getRemainingAmount(), 0.001);
        assertTrue(goal.isCompleted());
    }

    @Test
    public void testSafeDailyLimitAndCategoryTypes() {
        assertEquals(300.0, DashboardFragment.computeSafeDailyLimit(3000.0, 10), 0.001);
        assertEquals(0.0, DashboardFragment.computeSafeDailyLimit(-50.0, 5), 0.001);
        assertEquals(0.0, DashboardFragment.computeSafeDailyLimit(1000.0, 0), 0.001);

        Category cat = new Category("Gym", Category.TYPE_EXPENSE, "#10B981", "ic_category", false);
        assertEquals(Category.TYPE_EXPENSE, cat.getType());
        assertFalse(cat.isDefault());
    }
}
