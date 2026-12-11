package com.smartexpense.utils;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import androidx.core.content.FileProvider;
import com.smartexpense.models.CategorySummary;
import com.smartexpense.models.Expense;
import com.smartexpense.repositories.ExpenseRepository;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

/**
 * Generates professional PDF financial reports using Android's native PdfDocument.
 * Completely offline, ₹0 operating cost, zero external paid dependencies.
 */
public class PdfReportHelper {

    public static File generatePdfReport(Context context, ExpenseRepository.AnalyticsResult analytics, List<Expense> transactions, String periodLabel) throws IOException {
        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create(); // A4 dimensions
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        Paint paint = new Paint();
        paint.setAntiAlias(true);

        // Header Background
        paint.setColor(Color.parseColor("#0F172A"));
        canvas.drawRect(0, 0, 595, 80, paint);

        // Header Title
        paint.setColor(Color.WHITE);
        paint.setTextSize(20);
        paint.setFakeBoldText(true);
        canvas.drawText("SmartExpense — Financial Statement", 32, 45, paint);

        paint.setTextSize(11);
        paint.setFakeBoldText(false);
        paint.setColor(Color.parseColor("#94A3B8"));
        canvas.drawText("Reporting Period: " + periodLabel, 32, 65, paint);

        // Summary Metric Box
        paint.setColor(Color.parseColor("#F8FAFC"));
        canvas.drawRect(32, 100, 563, 175, paint);
        paint.setColor(Color.parseColor("#E2E8F0"));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1);
        canvas.drawRect(32, 100, 563, 175, paint);
        paint.setStyle(Paint.Style.FILL);

        // Total Spent
        paint.setColor(Color.parseColor("#64748B"));
        paint.setTextSize(11);
        canvas.drawText("TOTAL EXPENSES", 50, 125, paint);
        paint.setColor(Color.parseColor("#0F172A"));
        paint.setTextSize(16);
        paint.setFakeBoldText(true);
        canvas.drawText(CurrencyHelper.formatAmount(context, analytics.totalExpenses), 50, 150, paint);

        // Total Income
        paint.setFakeBoldText(false);
        paint.setColor(Color.parseColor("#64748B"));
        paint.setTextSize(11);
        canvas.drawText("TOTAL INCOME", 220, 125, paint);
        paint.setColor(Color.parseColor("#10B981"));
        paint.setTextSize(16);
        paint.setFakeBoldText(true);
        canvas.drawText(CurrencyHelper.formatAmount(context, analytics.totalIncome), 220, 150, paint);

        // Net Balance
        paint.setFakeBoldText(false);
        paint.setColor(Color.parseColor("#64748B"));
        paint.setTextSize(11);
        canvas.drawText("NET BALANCE", 390, 125, paint);
        int balanceColor = analytics.netBalance >= 0 ? Color.parseColor("#10B981") : Color.parseColor("#EF4444");
        paint.setColor(balanceColor);
        paint.setTextSize(16);
        paint.setFakeBoldText(true);
        canvas.drawText(CurrencyHelper.formatAmount(context, analytics.netBalance), 390, 150, paint);

        // Category Breakdown Section
        int y = 210;
        paint.setColor(Color.parseColor("#0F172A"));
        paint.setTextSize(14);
        paint.setFakeBoldText(true);
        canvas.drawText("Top Category Allocation", 32, y, paint);

        y += 20;
        paint.setTextSize(10);
        paint.setFakeBoldText(false);
        paint.setColor(Color.parseColor("#64748B"));
        canvas.drawText("Category", 32, y, paint);
        canvas.drawText("Transactions", 220, y, paint);
        canvas.drawText("Total Amount", 380, y, paint);
        canvas.drawText("Share", 500, y, paint);

        paint.setColor(Color.parseColor("#CBD5E1"));
        canvas.drawLine(32, y + 5, 563, y + 5, paint);

        y += 20;
        paint.setColor(Color.parseColor("#1E293B"));
        if (analytics.categorySummaries != null) {
            int max = Math.min(analytics.categorySummaries.size(), 6);
            for (int i = 0; i < max; i++) {
                CategorySummary s = analytics.categorySummaries.get(i);
                canvas.drawText(s.getCategory(), 32, y, paint);
                canvas.drawText(String.valueOf(s.getCount()), 220, y, paint);
                canvas.drawText(CurrencyHelper.formatAmount(context, s.getTotalAmount()), 380, y, paint);
                canvas.drawText(String.format(java.util.Locale.getDefault(), "%.1f%%", s.getPercentage()), 500, y, paint);
                y += 18;
            }
        }

        // Transactions Table Section
        y += 20;
        paint.setColor(Color.parseColor("#0F172A"));
        paint.setTextSize(14);
        paint.setFakeBoldText(true);
        canvas.drawText("Detailed Transactions Log", 32, y, paint);

        y += 20;
        paint.setTextSize(10);
        paint.setFakeBoldText(false);
        paint.setColor(Color.parseColor("#64748B"));
        canvas.drawText("Date", 32, y, paint);
        canvas.drawText("Title / Note", 110, y, paint);
        canvas.drawText("Category", 320, y, paint);
        canvas.drawText("Method", 420, y, paint);
        canvas.drawText("Amount", 500, y, paint);

        paint.setColor(Color.parseColor("#CBD5E1"));
        canvas.drawLine(32, y + 5, 563, y + 5, paint);

        y += 20;
        paint.setColor(Color.parseColor("#1E293B"));
        if (transactions != null) {
            int maxTx = Math.min(transactions.size(), 20);
            for (int i = 0; i < maxTx; i++) {
                if (y > 780) break; // Keep within page bounds
                Expense e = transactions.get(i);
                canvas.drawText(DateUtils.formatDate(e.getDate()), 32, y, paint);

                String name = e.getName();
                if (name.length() > 24) name = name.substring(0, 22) + "…";
                canvas.drawText(name, 110, y, paint);

                canvas.drawText(e.getCategory() != null ? e.getCategory() : "Other", 320, y, paint);
                canvas.drawText(e.getPaymentMethod() != null ? e.getPaymentMethod() : "Other", 420, y, paint);
                canvas.drawText(CurrencyHelper.formatAmount(context, e.getAmount()), 500, y, paint);

                y += 18;
            }
        }

        // Footer
        paint.setColor(Color.parseColor("#94A3B8"));
        paint.setTextSize(9);
        canvas.drawText("Generated by SmartExpense • Offline Financial Management • Confidential", 32, 810, paint);

        document.finishPage(page);

        // Write to file
        File reportsDir = new File(context.getCacheDir(), "reports");
        if (!reportsDir.exists()) reportsDir.mkdirs();

        File pdfFile = new File(reportsDir, "SmartExpense_Report_" + System.currentTimeMillis() + ".pdf");
        FileOutputStream fos = new FileOutputStream(pdfFile);
        document.writeTo(fos);
        document.close();
        fos.close();

        return pdfFile;
    }

    public static Intent createSharePdfIntent(Context context, File pdfFile) {
        Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", pdfFile);
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("application/pdf");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "SmartExpense Financial Report");
        shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return Intent.createChooser(shareIntent, "Share or Save PDF Report");
    }
}
