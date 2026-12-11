package com.smartexpense.utils;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import androidx.core.content.FileProvider;
import com.smartexpense.models.Expense;
import com.smartexpense.models.Income;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

/**
 * Helper to prepare structured, Google Sheets-ready spreadsheet backups.
 * Contains stable transaction IDs, ISO dates, transaction types, and categories.
 */
public class GoogleSheetsBackupHelper {

    public static File generateSheetsBackupFile(Context context, List<Expense> expenses, List<Income> incomes) throws IOException {
        File backupDir = new File(context.getCacheDir(), "sheets_backup");
        if (!backupDir.exists()) backupDir.mkdirs();

        String fileName = "SmartExpense_Sheets_Backup_" + System.currentTimeMillis() + ".csv";
        File file = new File(backupDir, fileName);

        try (FileWriter writer = new FileWriter(file)) {
            // Google Sheets structured columns
            writer.append("Transaction ID,Transaction Type,Name,Amount,Category,Payment Method,Date,Time,Notes,Last Modified\n");

            if (expenses != null) {
                for (Expense e : expenses) {
                    writer.append(escape(e.getSyncId())).append(",");
                    writer.append("EXPENSE,");
                    writer.append(escape(e.getName())).append(",");
                    writer.append(String.valueOf(e.getAmount())).append(",");
                    writer.append(escape(e.getCategory())).append(",");
                    writer.append(escape(e.getPaymentMethod())).append(",");
                    writer.append(escape(DateUtils.formatCsvDate(e.getDate()))).append(",");
                    writer.append(escape(DateUtils.formatTime(e.getDate()))).append(",");
                    writer.append(escape(e.getNotes() != null ? e.getNotes() : "")).append(",");
                    writer.append(escape(DateUtils.formatCsvDate(e.getUpdatedAt()))).append("\n");
                }
            }

            if (incomes != null) {
                for (Income inc : incomes) {
                    writer.append(escape(inc.getSyncId())).append(",");
                    writer.append("INCOME,");
                    writer.append(escape(inc.getName())).append(",");
                    writer.append(String.valueOf(inc.getAmount())).append(",");
                    writer.append(escape(inc.getCategory())).append(",");
                    writer.append(escape(inc.getPaymentMethod())).append(",");
                    writer.append(escape(DateUtils.formatCsvDate(inc.getDate()))).append(",");
                    writer.append(escape(DateUtils.formatTime(inc.getDate()))).append(",");
                    writer.append(escape(inc.getNotes() != null ? inc.getNotes() : "")).append(",");
                    writer.append(escape(DateUtils.formatCsvDate(inc.getUpdatedAt()))).append("\n");
                }
            }

            writer.flush();
        }

        return file;
    }

    public static Intent createExportToSheetsIntent(Context context, File backupFile) {
        Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", backupFile);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_SUBJECT, "SmartExpense Google Sheets Backup");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return Intent.createChooser(intent, "Open with Google Sheets or Drive");
    }

    private static String escape(String text) {
        if (text == null) return "\"\"";
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
