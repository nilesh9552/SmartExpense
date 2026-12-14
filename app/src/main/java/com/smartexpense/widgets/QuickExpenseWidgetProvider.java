package com.smartexpense.widgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;
import com.smartexpense.R;
import com.smartexpense.activities.MainActivity;
import com.smartexpense.activities.QuickAddExpenseWidgetActivity;
import com.smartexpense.database.AppDatabase;
import com.smartexpense.utils.CurrencyHelper;
import com.smartexpense.utils.DateUtils;
import com.smartexpense.utils.PreferenceManager;
import java.util.Calendar;
import java.util.concurrent.Executors;

public class QuickExpenseWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        updateWidgets(context, appWidgetManager, appWidgetIds);
    }

    public static void updateAllWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, QuickExpenseWidgetProvider.class));
        if (ids != null && ids.length > 0) {
            updateWidgets(context, manager, ids);
        }
    }

    private static void updateWidgets(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(context);

            long now = System.currentTimeMillis();
            long todayStart = DateUtils.getStartOfDay(now);
            long todayEnd = DateUtils.getEndOfDay(now);

            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(now);
            cal.set(Calendar.DAY_OF_MONTH, 1);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            long monthStart = cal.getTimeInMillis();

            cal.add(Calendar.MONTH, 1);
            cal.add(Calendar.MILLISECOND, -1);
            long monthEnd = cal.getTimeInMillis();

            String activeUserId = new PreferenceManager(context).getActiveUserId();
            double todaySpent = activeUserId.isEmpty() ? 0.0 : db.expenseDao().getTotalSpentBetween(activeUserId, todayStart, todayEnd);
            double monthSpent = activeUserId.isEmpty() ? 0.0 : db.expenseDao().getTotalSpentBetween(activeUserId, monthStart, monthEnd);

            String formattedToday = CurrencyHelper.formatAmount(context, todaySpent);
            String formattedMonth = CurrencyHelper.formatAmount(context, monthSpent);

            int flag = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                    ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    : PendingIntent.FLAG_UPDATE_CURRENT;

            // Intent to launch QuickAddExpenseWidgetActivity directly
            Intent quickAddIntent = new Intent(context, QuickAddExpenseWidgetActivity.class);
            quickAddIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent quickAddPi = PendingIntent.getActivity(context, 101, quickAddIntent, flag);

            // Intent to launch AddEditIncomeActivity directly
            Intent quickIncomeIntent = new Intent(context, com.smartexpense.activities.AddEditIncomeActivity.class);
            quickIncomeIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent quickIncomePi = PendingIntent.getActivity(context, 103, quickIncomeIntent, flag);

            // Intent to open Main App
            Intent mainIntent = new Intent(context, MainActivity.class);
            mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent mainPi = PendingIntent.getActivity(context, 102, mainIntent, flag);

            for (int appWidgetId : appWidgetIds) {
                RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_quick_expense);
                views.setTextViewText(R.id.tv_widget_today_spent, formattedToday);
                views.setTextViewText(R.id.tv_widget_month_spent, formattedMonth);

                views.setOnClickPendingIntent(R.id.btn_widget_quick_add, quickAddPi);
                views.setOnClickPendingIntent(R.id.btn_widget_quick_income, quickIncomePi);
                views.setOnClickPendingIntent(R.id.layout_widget_root, mainPi);

                manager.updateAppWidget(appWidgetId, views);
            }
        });
    }
}
