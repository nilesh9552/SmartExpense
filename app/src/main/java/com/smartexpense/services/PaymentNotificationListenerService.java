package com.smartexpense.services;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import com.smartexpense.utils.NotificationUtils;
import com.smartexpense.utils.PreferenceManager;
import com.smartexpense.utils.UpiNotificationParser;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Play Store compliant NotificationListenerService (explicitly opted-in by the user in Settings)
 * that parses incoming UPI/bank alerts locally on-device and offers a 1-tap quick-save notification.
 */
public class PaymentNotificationListenerService extends NotificationListenerService {

    private static final long DEDUPE_WINDOW_MS = 60_000L;
    private static final Map<String, Long> recentKeys = new ConcurrentHashMap<>();

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;
        if (getPackageName().equals(sbn.getPackageName())) return;

        PreferenceManager prefs = new PreferenceManager(this);
        if (!prefs.isUpiAutoDetectEnabled()) return;

        Notification notification = sbn.getNotification();
        if (notification == null || notification.extras == null) return;

        Bundle extras = notification.extras;
        CharSequence titleCs = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence bigTextCs = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        CharSequence textCs = extras.getCharSequence(Notification.EXTRA_TEXT);

        String title = titleCs != null ? titleCs.toString() : "";
        String body = bigTextCs != null ? bigTextCs.toString() : (textCs != null ? textCs.toString() : "");

        UpiNotificationParser.ParsedTransaction parsed = UpiNotificationParser.parse(title, body);
        if (parsed == null) return;

        long now = System.currentTimeMillis();
        String key = parsed.isIncome + "|" + parsed.amount + "|" + parsed.title;
        Long prev = recentKeys.get(key);
        if (prev != null && (now - prev) < DEDUPE_WINDOW_MS) {
            return;
        }
        recentKeys.put(key, now);
        if (recentKeys.size() > 30) {
            Iterator<Map.Entry<String, Long>> it = recentKeys.entrySet().iterator();
            while (it.hasNext()) {
                if ((now - it.next().getValue()) > DEDUPE_WINDOW_MS * 2) {
                    it.remove();
                }
            }
        }

        NotificationUtils.createNotificationChannel(this);
        NotificationUtils.notifyDetectedTransaction(this, parsed);
    }
}
