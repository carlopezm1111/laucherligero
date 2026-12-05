package com.velaslamour.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Al prender el celular, vuelve a activar la pantalla de bloqueo si estaba elegida. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()) && Bridge.lockServiceEnabled(context)) {
            LockService.start(context);
        }
    }
}
