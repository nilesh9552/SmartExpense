package com.smartexpense.utils;

import android.content.Context;
import android.content.SharedPreferences;
import com.smartexpense.models.UserProfile;

public class PreferenceManager {

    private static final String PREF_NAME = "smart_expense_preferences";
    private static final String KEY_MONTHLY_BUDGET = "key_monthly_budget";
    private static final String KEY_MONTHLY_INCOME = "key_monthly_income";
    private static final String KEY_CURRENCY_CODE = "key_currency_code";
    private static final String KEY_CURRENCY_SYMBOL = "key_currency_symbol";
    private static final String KEY_DARK_MODE = "key_dark_mode";
    private static final String KEY_NOTIFICATIONS_ENABLED = "key_notifications_enabled";
    private static final String KEY_FIRST_LAUNCH = "key_first_launch";

    // Authenticated user profile cache (never used for authorization decisions)
    private static final String KEY_ACTIVE_UID = "key_active_uid";
    private static final String KEY_USER_FULL_NAME = "key_user_full_name";
    private static final String KEY_USER_EMAIL = "key_user_email";
    private static final String KEY_USER_MOBILE = "key_user_mobile";
    private static final String KEY_USER_OCCUPATION = "key_user_occupation";
    private static final String KEY_ADMIN_BACKEND_URL = "key_admin_backend_url";
    private static final String KEY_OTP_VERIFIED_UID = "key_otp_verified_uid";
    private static final String KEY_ADMIN_SESSION_UID = "key_admin_session_uid";
    private static final String KEY_UPI_AUTO_DETECT = "key_upi_auto_detect";
    private static final String KEY_TX_SAVED_COUNT = "key_tx_saved_count";
    private static final String KEY_REVIEW_PROMPTED = "key_review_prompted";
    private static final String KEY_LAST_BILL_REMINDER_DAY = "key_last_bill_reminder_day";

    public static final String DEFAULT_BACKEND_URL = "https://smart-expense-backend-1085680823356.asia-south1.run.app";

    public static final int MODE_SYSTEM = 0;
    public static final int MODE_LIGHT = 1;
    public static final int MODE_DARK = 2;

    private final SharedPreferences preferences;

    public PreferenceManager(Context context) {
        this.preferences = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public double getMonthlyBudget() {
        return Double.longBitsToDouble(preferences.getLong(KEY_MONTHLY_BUDGET, Double.doubleToLongBits(2000.0)));
    }

    public void setMonthlyBudget(double budget) {
        preferences.edit().putLong(KEY_MONTHLY_BUDGET, Double.doubleToLongBits(budget)).apply();
    }

    public double getMonthlyIncome() {
        return Double.longBitsToDouble(preferences.getLong(KEY_MONTHLY_INCOME, Double.doubleToLongBits(0.0)));
    }

    public void setMonthlyIncome(double income) {
        preferences.edit().putLong(KEY_MONTHLY_INCOME, Double.doubleToLongBits(income)).apply();
    }

    public String getActiveUserId() {
        return preferences.getString(KEY_ACTIVE_UID, "");
    }

    public void setActiveUserId(String uid) {
        preferences.edit().putString(KEY_ACTIVE_UID, uid != null ? uid : "").apply();
    }

    public String getUserFullName() {
        return preferences.getString(KEY_USER_FULL_NAME, "");
    }

    public String getUserEmail() {
        return preferences.getString(KEY_USER_EMAIL, "");
    }

    public String getUserMobile() {
        return preferences.getString(KEY_USER_MOBILE, "");
    }

    public String getUserOccupation() {
        return preferences.getString(KEY_USER_OCCUPATION, "Other");
    }

    public void saveUserProfile(UserProfile profile) {
        if (profile == null) return;
        preferences.edit()
                .putString(KEY_ACTIVE_UID, profile.getUid() != null ? profile.getUid() : "")
                .putString(KEY_USER_FULL_NAME, profile.getFullName() != null ? profile.getFullName() : "")
                .putString(KEY_USER_EMAIL, profile.getEmail() != null ? profile.getEmail() : "")
                .putString(KEY_USER_MOBILE, profile.getMobileNumber() != null ? profile.getMobileNumber() : "")
                .putString(KEY_USER_OCCUPATION, profile.getOccupation() != null ? profile.getOccupation() : "Other")
                .putLong(KEY_MONTHLY_INCOME, Double.doubleToLongBits(Math.max(0.0, profile.getMonthlyIncome())))
                .putLong(KEY_MONTHLY_BUDGET, Double.doubleToLongBits(Math.max(0.0, profile.getMonthlyBudget())))
                .apply();
    }

    public void clearUserSession() {
        preferences.edit()
                .remove(KEY_ACTIVE_UID)
                .remove(KEY_OTP_VERIFIED_UID)
                .remove(KEY_ADMIN_SESSION_UID)
                .remove(KEY_USER_FULL_NAME)
                .remove(KEY_USER_EMAIL)
                .remove(KEY_USER_MOBILE)
                .remove(KEY_USER_OCCUPATION)
                .remove(KEY_MONTHLY_INCOME)
                .putLong(KEY_MONTHLY_BUDGET, Double.doubleToLongBits(25000.0))
                .commit();
    }

    public String getOtpVerifiedUid() {
        return preferences.getString(KEY_OTP_VERIFIED_UID, "");
    }

    public void setOtpVerifiedUid(String uid) {
        preferences.edit().putString(KEY_OTP_VERIFIED_UID, uid != null ? uid : "").commit();
    }

    public boolean isOtpVerifiedForUser(String uid) {
        return uid != null && !uid.isEmpty() && uid.equals(getOtpVerifiedUid());
    }

    public String getAdminSessionUid() {
        return preferences.getString(KEY_ADMIN_SESSION_UID, "");
    }

    public void setAdminSessionUid(String uid) {
        preferences.edit().putString(KEY_ADMIN_SESSION_UID, uid != null ? uid : "").commit();
    }

    public boolean isAdminSessionForUser(String uid) {
        return uid != null && !uid.isEmpty() && uid.equals(getAdminSessionUid());
    }

    public String getAdminBackendUrl() {
        return preferences.getString(KEY_ADMIN_BACKEND_URL, "");
    }

    public String getEffectiveBackendUrl() {
        String custom = getAdminBackendUrl();
        return (custom != null && !custom.trim().isEmpty()) ? custom.trim() : DEFAULT_BACKEND_URL;
    }

    public void setAdminBackendUrl(String url) {
        preferences.edit().putString(KEY_ADMIN_BACKEND_URL, url != null ? url.trim() : "").apply();
    }

    public String getCurrencyCode() {
        return preferences.getString(KEY_CURRENCY_CODE, "USD");
    }

    public String getCurrencySymbol() {
        return preferences.getString(KEY_CURRENCY_SYMBOL, "$");
    }

    public void setCurrency(String code, String symbol) {
        preferences.edit()
                .putString(KEY_CURRENCY_CODE, code)
                .putString(KEY_CURRENCY_SYMBOL, symbol)
                .apply();
    }

    public int getDarkMode() {
        return preferences.getInt(KEY_DARK_MODE, MODE_SYSTEM);
    }

    public void setDarkMode(int mode) {
        preferences.edit().putInt(KEY_DARK_MODE, mode).apply();
    }

    public boolean areNotificationsEnabled() {
        return preferences.getBoolean(KEY_NOTIFICATIONS_ENABLED, true);
    }

    public void setNotificationsEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply();
    }

    public boolean isFirstLaunch() {
        return preferences.getBoolean(KEY_FIRST_LAUNCH, true);
    }

    public void setFirstLaunchCompleted() {
        preferences.edit().putBoolean(KEY_FIRST_LAUNCH, false).apply();
    }

    public boolean isUpiAutoDetectEnabled() {
        return preferences.getBoolean(KEY_UPI_AUTO_DETECT, false);
    }

    public void setUpiAutoDetectEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_UPI_AUTO_DETECT, enabled).apply();
    }

    public int getTransactionSavedCount() {
        return preferences.getInt(KEY_TX_SAVED_COUNT, 0);
    }

    public void incrementTransactionSavedCount() {
        preferences.edit().putInt(KEY_TX_SAVED_COUNT, getTransactionSavedCount() + 1).apply();
    }

    public boolean hasPromptedReview() {
        return preferences.getBoolean(KEY_REVIEW_PROMPTED, false);
    }

    public void setReviewPrompted(boolean prompted) {
        preferences.edit().putBoolean(KEY_REVIEW_PROMPTED, prompted).apply();
    }

    public String getLastBillReminderDay() {
        return preferences.getString(KEY_LAST_BILL_REMINDER_DAY, "");
    }

    public void setLastBillReminderDay(String dayKey) {
        preferences.edit().putString(KEY_LAST_BILL_REMINDER_DAY, dayKey != null ? dayKey : "").apply();
    }
}
