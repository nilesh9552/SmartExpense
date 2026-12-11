package com.smartexpense.utils;

import android.content.Context;
import android.net.Uri;
import com.smartexpense.models.Expense;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Parses and validates CSV transaction records for safe import into Room database.
 */
public class CsvImportHelper {

    public static class ImportResult {
        public int importedCount = 0;
        public int skippedCount = 0;
        public List<Expense> validExpenses = new ArrayList<>();
        public List<String> errors = new ArrayList<>();
    }

    public static ImportResult parseCsv(Context context, Uri fileUri) {
        ImportResult result = new ImportResult();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        try (InputStream is = context.getContentResolver().openInputStream(fileUri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {

            String line;
            boolean isHeader = true;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) continue;

                if (isHeader) {
                    isHeader = false;
                    // Check if this line actually looks like a header (contains "name" or "amount")
                    if (line.toLowerCase().contains("name") || line.toLowerCase().contains("amount")) {
                        continue;
                    }
                }

                List<String> tokens = parseCsvLine(line);
                if (tokens.size() < 2) {
                    result.skippedCount++;
                    result.errors.add("Line " + lineNumber + ": Insufficient columns");
                    continue;
                }

                // Default column heuristics
                // Typically: [ID,] Name, Amount, Category, Payment Method, Date, Notes
                try {
                    String name;
                    double amount;
                    String category = "Other";
                    String payment = "Cash";
                    long date = System.currentTimeMillis();
                    String notes = "";

                    // Detect whether first column is numeric ID
                    int offset = 0;
                    if (tokens.size() >= 3 && isNumeric(tokens.get(0)) && !isNumeric(tokens.get(1))) {
                        offset = 1; // First column was ID
                    }

                    name = tokens.get(offset).trim();
                    amount = Double.parseDouble(tokens.get(offset + 1).replaceAll("[^0.0-9.]", "").trim());

                    if (tokens.size() > offset + 2 && !tokens.get(offset + 2).trim().isEmpty()) {
                        category = tokens.get(offset + 2).trim();
                    }
                    if (tokens.size() > offset + 3 && !tokens.get(offset + 3).trim().isEmpty()) {
                        payment = tokens.get(offset + 3).trim();
                    }
                    if (tokens.size() > offset + 4 && !tokens.get(offset + 4).trim().isEmpty()) {
                        try {
                            Date parsedDate = dateFormat.parse(tokens.get(offset + 4).trim());
                            if (parsedDate != null) date = parsedDate.getTime();
                        } catch (Exception ignored) {}
                    }
                    if (tokens.size() > offset + 5) {
                        notes = tokens.get(offset + 5).trim();
                    }

                    if (name.isEmpty() || amount <= 0) {
                        result.skippedCount++;
                        result.errors.add("Line " + lineNumber + ": Invalid name or amount");
                        continue;
                    }

                    Expense exp = new Expense(name, amount, category, payment, date, notes);
                    result.validExpenses.add(exp);
                    result.importedCount++;
                } catch (Exception e) {
                    result.skippedCount++;
                    result.errors.add("Line " + lineNumber + ": Parse error (" + e.getMessage() + ")");
                }
            }
        } catch (Exception e) {
            result.errors.add("Failed to read file: " + e.getMessage());
        }

        return result;
    }

    private static List<String> parseCsvLine(String line) {
        List<String> list = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                list.add(sb.toString().trim());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        list.add(sb.toString().trim());
        return list;
    }

    private static boolean isNumeric(String str) {
        if (str == null) return false;
        try {
            Double.parseDouble(str.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
