package com.smartexpense.utils;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import com.smartexpense.R;
import com.smartexpense.activities.AddEditExpenseActivity;
import com.smartexpense.activities.AddEditIncomeActivity;
import com.smartexpense.activities.LoginActivity;
import com.smartexpense.activities.MainActivity;
import com.smartexpense.activities.RecurringTransactionsActivity;

public class NotificationUtils {

    public static final String CHANNEL_ID_BUDGET = "channel_smart_expense_budget";
    public static final String CHANNEL_ID_UPDATES = "channel_smart_expense_updates";
    public static final String CHANNEL_ID_REMINDERS = "channel_smart_expense_reminders";
    public static final String CHANNEL_ID_UPI_DETECT = "channel_smart_expense_upi_detect";
    private static final int NOTIFICATION_ID_BUDGET = 1001;
    private static final int NOTIFICATION_ID_UPDATE = 1002;
    private static final int NOTIFICATION_ID_BILL_BASE = 2000;
    private static final int NOTIFICATION_ID_UPI_BASE = 3000;

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = context.getString(R.string.budget_warning_channel);
            String description = context.getString(R.string.budget_warning_channel_desc);
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID_BUDGET, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
                NotificationChannel updates = new NotificationChannel(
                        CHANNEL_ID_UPDATES,
                        context.getString(R.string.update_channel_name),
                        NotificationManager.IMPORTANCE_DEFAULT);
                updates.setDescription(context.getString(R.string.update_channel_description));
                notificationManager.createNotificationChannel(updates);

                NotificationChannel reminders = new NotificationChannel(
                        CHANNEL_ID_REMINDERS,
                        context.getString(R.string.bill_reminder_channel),
                        NotificationManager.IMPORTANCE_HIGH);
                reminders.setDescription(context.getString(R.string.bill_reminder_channel_desc));
                notificationManager.createNotificationChannel(reminders);

                NotificationChannel upiDetect = new NotificationChannel(
                        CHANNEL_ID_UPI_DETECT,
                        context.getString(R.string.upi_detect_channel),
                        NotificationManager.IMPORTANCE_HIGH);
                upiDetect.setDescription(context.getString(R.string.upi_detect_channel_desc));
                notificationManager.createNotificationChannel(upiDetect);
            }
        }
    }

    public static boolean notifyUpdateAvailable(Context context, String versionName) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return false;
        Intent intent = new Intent(context, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra(UpdateManager.EXTRA_FORCE_CHECK, true);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 1002, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0));
        NotificationCompat.Builder notification = new NotificationCompat.Builder(context, CHANNEL_ID_UPDATES)
                .setSmallIcon(R.drawable.ic_wallet)
                .setContentTitle(context.getString(R.string.update_notification_title))
                .setContentText(context.getString(R.string.update_notification_text, versionName))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_UPDATE, notification.build());
            return true;
        } catch (SecurityException ignored) {
            return false;
        }
    }

    public static void checkAndNotifyBudget(Context context, double currentSpent, double monthlyBudget) {
        PreferenceManager prefManager = new PreferenceManager(context);
        if (!prefManager.areNotificationsEnabled() || monthlyBudget <= 0) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        String title;
        String content;

        if (currentSpent >= monthlyBudget) {
            title = context.getString(R.string.budget_exceeded_warning);
            content = "You have spent " + CurrencyHelper.formatAmount(context, currentSpent) +
                    ", which exceeds your monthly budget of " + CurrencyHelper.formatAmount(context, monthlyBudget) + "!";
            sendNotification(context, title, content);
        } else if (currentSpent >= (monthlyBudget * 0.8)) {
            int pct = (int) Math.round((currentSpent / monthlyBudget) * 100);
            title = context.getString(R.string.budget_approaching_warning);
            content = "Warning: You have used " + pct + "% of your monthly budget (" +
                    CurrencyHelper.formatAmount(context, currentSpent) + " of " + CurrencyHelper.formatAmount(context, monthlyBudget) + ").";
            sendNotification(context, title, content);
        }
    }

    private static void sendNotification(Context context, String title, String content) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0)
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID_BUDGET)
                .setSmallIcon(R.drawable.ic_wallet)
                .setContentTitle(title)
                .setContentText(content)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(content))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
            notificationManager.notify(NOTIFICATION_ID_BUDGET, builder.build());
        } catch (SecurityException ignored) {
            // Handled when permission revoked
        }
    }

    public static void notifyUpcomingBillReminder(Context context, long recurringId, String billName, double amount, int daysUntilDue) {
        PreferenceManager prefManager = new PreferenceManager(context);
        if (!prefManager.areNotificationsEnabled()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        String dueText = daysUntilDue <= 0 ? "today" : (daysUntilDue == 1 ? "tomorrow" : "in " + daysUntilDue + " days");
        String title = context.getString(R.string.bill_reminder_title, billName);
        String body = CurrencyHelper.formatAmount(context, amount) + " is due " + dueText + ". Tap to review.";

        Intent intent = new Intent(context, RecurringTransactionsActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent pi = PendingIntent.getActivity(context, (int) (NOTIFICATION_ID_BILL_BASE + (recurringId % 500)), intent, piFlags);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID_REMINDERS)
                .setSmallIcon(R.drawable.ic_calendar)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pi)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(context).notify((int) (NOTIFICATION_ID_BILL_BASE + (recurringId % 500)), builder.build());
        } catch (SecurityException ignored) {
        }
    }

    public static void notifyDetectedTransaction(Context context, UpiNotificationParser.ParsedTransaction parsed) {
        if (parsed == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent intent = new Intent(context, parsed.isIncome ? AddEditIncomeActivity.class : AddEditExpenseActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra("extra_prefill_name", parsed.title);
        intent.putExtra("extra_prefill_amount", parsed.amount);
        intent.putExtra("extra_prefill_payment", "UPI");

        int notifId = NOTIFICATION_ID_UPI_BASE + (int) (System.currentTimeMillis() % 500);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent pi = PendingIntent.getActivity(context, notifId, intent, piFlags);

        String formattedAmt = CurrencyHelper.formatAmount(context, parsed.amount);
        String title = parsed.isIncome
                ? "Detected Income: +" + formattedAmt
                : "Detected Expense: -" + formattedAmt;
        String body = parsed.title + " • Tap to record in Smart Expense";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID_UPI_DETECT)
                .setSmallIcon(R.drawable.ic_wallet)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pi)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build());
        } catch (SecurityException ignored) {
        }
    }
}
