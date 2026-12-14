package com.smartexpense.utils;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts amount, transaction direction (expense vs income), and merchant/payee
 * from UPI and bank payment notifications on-device.
 */
public final class UpiNotificationParser {

    public static class ParsedTransaction {
        public final double amount;
        public final boolean isIncome;
        public final String title;

        public ParsedTransaction(double amount, boolean isIncome, String title) {
            this.amount = amount;
            this.isIncome = isIncome;
            this.title = title;
        }
    }

    private static final Pattern AMOUNT_PATTERN = Pattern.compile(
            "(?:₹|rs\\.?|inr)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PAYEE_PATTERN = Pattern.compile(
            "(?:to|at|from|by|for)\\s+([A-Za-z0-9][A-Za-z0-9 .&_-]{1,35}?)(?:\\s+(?:via|on|using|ref|upi|successful|credited|debited)|[.,;\\n]|$)",
            Pattern.CASE_INSENSITIVE
    );

    private UpiNotificationParser() {
    }

    public static ParsedTransaction parse(String title, String body) {
        String combined = ((title != null ? title : "") + " " + (body != null ? body : "")).trim();
        if (combined.isEmpty()) return null;

        String lower = combined.toLowerCase(Locale.ROOT);
        if (lower.contains("otp") || lower.contains("verification code")
                || lower.contains("avail bal") || lower.contains("available balance")
                || lower.contains("cashback up to") || lower.contains("win ₹")
                || lower.contains("win rs")) {
            return null;
        }

        boolean looksIncome = lower.contains("received") || lower.contains("credited")
                || lower.contains("deposited") || lower.contains("refunded");
        boolean looksExpense = lower.contains("paid") || lower.contains("sent")
                || lower.contains("debited") || lower.contains("spent")
                || lower.contains("purchased") || lower.contains("withdrawn");

        if (!looksIncome && !looksExpense) {
            return null;
        }

        Matcher amountMatcher = AMOUNT_PATTERN.matcher(combined);
        if (!amountMatcher.find()) return null;

        String rawNum = amountMatcher.group(1).replace(",", "");
        double amount;
        try {
            amount = Double.parseDouble(rawNum);
        } catch (NumberFormatException e) {
            return null;
        }
        if (amount <= 0) return null;

        String detectedTitle = looksIncome ? "UPI Received" : "UPI Payment";
        Matcher payeeMatcher = PAYEE_PATTERN.matcher(combined);
        if (payeeMatcher.find()) {
            String candidate = payeeMatcher.group(1).trim();
            if (candidate.length() >= 2 && !candidate.matches("\\d+")) {
                detectedTitle = candidate;
            }
        } else if (title != null && !title.trim().isEmpty() && title.trim().length() <= 35) {
            detectedTitle = title.trim();
        }

        return new ParsedTransaction(amount, looksIncome && !looksExpense, detectedTitle);
    }
}
