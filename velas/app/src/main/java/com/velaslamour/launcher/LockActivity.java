package com.velaslamour.launcher;

import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;

/**
 * Pantalla de bloqueo de Velas L'amour. Se muestra encima del bloqueo del sistema; al deslizar hacia arriba
 * Android pide el PIN, el patrón o la huella como siempre. No reemplaza la seguridad del celular.
 */
@SuppressWarnings("deprecation")
public class LockActivity extends MainActivity {

    private BroadcastReceiver present;

    @Override
    protected boolean lockMode() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
        } else {
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
        }
        super.onCreate(savedInstanceState);
        present = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                // El celular ya se desbloqueó (por ejemplo, con la huella).
                finish();
            }
        };
        IntentFilter f = new IntentFilter(Intent.ACTION_USER_PRESENT);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(present, f, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(present, f);
        }
    }

    /** Quita el bloqueo del sistema y, si se logró, ejecuta {@code after} y cierra esta pantalla. */
    void unlock(final Runnable after) {
        KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        if (km != null && km.isKeyguardLocked()) {
            km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                @Override
                public void onDismissSucceeded() {
                    if (after != null) {
                        after.run();
                    }
                    finish();
                }
            });
        } else {
            if (after != null) {
                after.run();
            }
            finish();
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        // En la pantalla de bloqueo "Atrás" no hace nada.
        js("window.onBack&&onBack()");
    }

    @Override
    protected void onDestroy() {
        if (present != null) {
            try {
                unregisterReceiver(present);
            } catch (Exception ignored) {
            }
        }
        super.onDestroy();
    }

    static void launch(Context context) {
        try {
            context.startActivity(new Intent(context, LockActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NO_ANIMATION));
        } catch (Exception ignored) {
            // Android no permitió abrirla ahora.
        }
    }
}
