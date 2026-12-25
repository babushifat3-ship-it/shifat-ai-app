package com.my.assistant;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.service.notification.*;
import java.util.*;

public class Replier extends NotificationListenerService {
    private final Map<String, Long> last = new HashMap<>();
    private static final List<String> APPS = Arrays.asList("com.whatsapp", "com.facebook.orca",
        "org.telegram.messenger", "com.google.android.apps.messaging");

    @Override public void onNotificationPosted(StatusBarNotification s) {
        SharedPreferences p = getSharedPreferences("cfg", MODE_PRIVATE);
        Notification n = s.getNotification();
        if (!p.getBoolean("auto", false) || !APPS.contains(s.getPackageName()) || n.actions == null) return;
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        if (n.extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION)) return;

        String chat = s.getPackageName() + n.extras.getCharSequence(Notification.EXTRA_TITLE);
        long now = System.currentTimeMillis();
        if (now - last.getOrDefault(chat, 0L) < 600000) return;

        for (Notification.Action a : n.actions) {
            RemoteInput[] inputs = a.getRemoteInputs();
            if (inputs == null) continue;
            Bundle data = new Bundle();
            for (RemoteInput i : inputs) data.putCharSequence(i.getResultKey(), p.getString("reply", ""));
            Intent intent = new Intent();
            RemoteInput.addResultsToIntent(inputs, intent, data);
            try {
                a.actionIntent.send(this, 0, intent);
                last.put(chat, now);
            } catch (PendingIntent.CanceledException ignored) {}
            return;
        }
    }
}
