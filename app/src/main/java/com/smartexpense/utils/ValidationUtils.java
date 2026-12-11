package com.smartexpense.utils;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Pure Java input validation utilities for authentication, registration, and profile forms.
 */
public final class ValidationUtils {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private static final Set<String> VALID_OCCUPATIONS = new HashSet<>(Arrays.asList(
            "Salaried / Job",
            "Business",
            "Student",
            "Self Employed",
            "Other"
    ));

    private ValidationUtils() {
    }

    public static boolean isValidFullName(String name) {
        return name != null && name.trim().length() >= 2;
    }

    public static boolean isValidEmail(String email) {
        if (email == null) return false;
        String trimmed = email.trim();
        return !trimmed.isEmpty() && EMAIL_PATTERN.matcher(trimmed).matches();
    }

    public static boolean isValidPassword(String password) {
        // Firebase Authentication requires at least 6 characters.
        return password != null && password.length() >= 6;
    }

    public static boolean doPasswordsMatch(String password, String confirmPassword) {
        return password != null && password.equals(confirmPassword);
    }

    public static Double parseNonNegativeAmount(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            double val = Double.parseDouble(raw.trim());
            if (Double.isNaN(val) || Double.isInfinite(val) || val < 0.0) {
                return null;
            }
            return val;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static boolean isValidOccupation(String occupation) {
        return occupation != null && VALID_OCCUPATIONS.contains(occupation.trim());
    }

    public static boolean isValidOptionalMobile(String mobile) {
        if (mobile == null || mobile.trim().isEmpty()) {
            return true; // Mobile number is optional
        }
        String digits = mobile.trim().replaceAll("[\\s\\-+()]", "");
        return digits.length() >= 7 && digits.length() <= 15 && digits.matches("\\d+");
    }

    public static boolean isValidOtp(String otp) {
        return otp != null && otp.trim().matches("\\d{6}");
    }
}
