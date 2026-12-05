package com.velaslamour.launcher;

import android.app.ActivityOptions;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Lee los avisos activos solo para mostrarlos en la pantalla de bloqueo de Velas L'amour.
 * Funciona únicamente si la persona da el permiso en Ajustes del celular. No guarda ni envía nada.
 */
public class NotifService extends NotificationListenerService {

    private static volatile NotifService inst;

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        inst = this;
    }

    @Override
    public void onListenerDisconnected() {
        inst = null;
        super.onListenerDisconnected();
    }

    @Override
    public void onDestroy() {
        inst = null;
        super.onDestroy();
    }

    static String snapshot(Context ctx) {
        NotifService s = inst;
        if (s == null) {
            return "[]";
        }
        JSONArray arr = new JSONArray();
        try {
            PackageManager pm = ctx.getPackageManager();
            StatusBarNotification[] all = s.getActiveNotifications();
            if (all == null) {
                return "[]";
            }
            for (StatusBarNotification sbn : all) {
                if (sbn.isOngoing() || ctx.getPackageName().equals(sbn.getPackageName())) {
                    continue;
                }
                Notification n = sbn.getNotification();
                if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) {
                    continue;
                }
                Bundle e = n.extras;
                CharSequence title = e == null ? null : e.getCharSequence(Notification.EXTRA_TITLE);
                CharSequence text = e == null ? null : e.getCharSequence(Notification.EXTRA_TEXT);
                if (title == null && text == null) {
                    continue;
                }
                String label;
                try {
                    label = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(sbn.getPackageName(), 0)));
                } catch (Exception ex) {
                    label = sbn.getPackageName();
                }
                JSONObject o = new JSONObject();
                o.put("k", sbn.getKey());
                o.put("a", label);
                o.put("p", sbn.getPackageName());
                o.put("t", title == null ? "" : title.toString());
                o.put("x", text == null ? "" : text.toString());
                o.put("w", sbn.getPostTime());
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        return arr.toString();
    }

    static boolean open(Context ctx, String key) {
        NotifService s = inst;
        if (s == null || key == null) {
            return false;
        }
        try {
            StatusBarNotification[] all = s.getActiveNotifications();
            if (all == null) {
                return false;
            }
            for (StatusBarNotification sbn : all) {
                if (!key.equals(sbn.getKey())) {
                    continue;
                }
                Notification n = sbn.getNotification();
                PendingIntent pi = n.contentIntent;
                if (pi == null) {
                    return false;
                }
                if (Build.VERSION.SDK_INT >= 34) {
                    ActivityOptions opts = ActivityOptions.makeBasic();
                    opts.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
                    pi.send(ctx, 0, null, null, null, null, opts.toBundle());
                } else {
                    pi.send();
                }
                if ((n.flags & Notification.FLAG_AUTO_CANCEL) != 0) {
                    s.cancelNotification(key);
                }
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }
}
