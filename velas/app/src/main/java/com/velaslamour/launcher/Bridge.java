package com.velaslamour.launcher;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lo que la página puede pedirle al celular. Todo lo llama window.Android desde assets/index.html.
 */
public class Bridge {

    private static final String PREFS = "velas";
    private static final String KEY_LOCK = "lock_screen";

    private final Activity act;
    private final WebView web;

    Bridge(Activity act, WebView web) {
        this.act = act;
        this.web = web;
    }

    static boolean lockServiceEnabled(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LOCK, false);
    }

    private boolean start(Intent i) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            act.startActivity(i);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- Apps instaladas ----------

    @JavascriptInterface
    public void loadApps() {
        new Thread(() -> {
            JSONArray arr = new JSONArray();
            try {
                PackageManager pm = act.getPackageManager();
                Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
                List<ResolveInfo> list = pm.queryIntentActivities(main, 0);
                Set<String> seen = new HashSet<>();
                int px = 96;
                for (ResolveInfo ri : list) {
                    String pkg = ri.activityInfo.packageName;
                    if (pkg.equals(act.getPackageName()) || !seen.add(pkg)) {
                        continue;
                    }
                    try {
                        JSONObject o = new JSONObject();
                        o.put("p", pkg);
                        o.put("l", String.valueOf(ri.loadLabel(pm)));
                        Drawable d = ri.loadIcon(pm);
                        Bitmap bm = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
                        Canvas c = new Canvas(bm);
                        d.setBounds(0, 0, px, px);
                        d.draw(c);
                        ByteArrayOutputStream out = new ByteArrayOutputStream();
                        bm.compress(Bitmap.CompressFormat.PNG, 100, out);
                        bm.recycle();
                        o.put("i", "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP));
                        arr.put(o);
                    } catch (Exception ignored) {
                    }
                }
            } catch (Exception ignored) {
            }
            final String json = arr.toString();
            web.post(() -> web.evaluateJavascript("window.onApps&&onApps(" + json + ")", null));
        }).start();
    }

    @JavascriptInterface
    public boolean launch(String pkg) {
        try {
            Intent i = act.getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) {
                return false;
            }
            i.addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            return start(i);
        } catch (Exception e) {
            return false;
        }
    }

    /** Abre la app predeterminada de cada tipo: teléfono, cámara, galería, etc. */
    @JavascriptInterface
    public boolean openKind(String kind) {
        Intent i;
        switch (kind) {
            case "dial": i = new Intent(Intent.ACTION_DIAL); break;
            case "camera": i = new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA); break;
            case "camera_secure": i = new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE); break;
            case "gallery": i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY); break;
            case "sms": i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING); break;
            case "email": i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL); break;
            case "calendar": i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR); break;
            case "music": i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC); break;
            case "maps": i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MAPS); break;
            case "contacts": i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CONTACTS); break;
            case "clock": i = new Intent(AlarmClock.ACTION_SHOW_ALARMS); break;
            case "settings": i = new Intent(Settings.ACTION_SETTINGS); break;
            case "home": i = new Intent(Settings.ACTION_HOME_SETTINGS); break;
            default: return false;
        }
        if (start(i)) {
            return true;
        }
        if ("home".equals(kind)) {
            return start(new Intent(Settings.ACTION_SETTINGS));
        }
        return false;
    }

    @JavascriptInterface
    public void openUrl(String url) {
        start(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }

    @JavascriptInterface
    public void appInfo(String pkg) {
        start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null)));
    }

    @JavascriptInterface
    public void uninstall(String pkg) {
        start(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg)));
    }

    // ---------- Linterna ----------

    @JavascriptInterface
    public boolean torch(boolean on) {
        try {
            CameraManager cm = (CameraManager) act.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) {
                return false;
            }
            for (String id : cm.getCameraIdList()) {
                Boolean flash = cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (Boolean.TRUE.equals(flash)) {
                    cm.setTorchMode(id, on);
                    return true;
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    // ---------- Bloqueo ----------

    /** Bloquea el celular. Si falta el permiso, abre la pantalla para darlo y devuelve false. */
    @JavascriptInterface
    public boolean lockNow() {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) act.getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName admin = new ComponentName(act, AdminReceiver.class);
            if (dpm != null && dpm.isAdminActive(admin)) {
                dpm.lockNow();
                return true;
            }
            Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin);
            i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Permite que el candado de Velas L'amour bloquee el celular. Solo se usa para bloquear la pantalla.");
            act.startActivity(i);
        } catch (Exception ignored) {
        }
        return false;
    }

    @JavascriptInterface
    public boolean canOverlay() {
        return Settings.canDrawOverlays(act);
    }

    @JavascriptInterface
    public void requestOverlay() {
        start(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + act.getPackageName())));
    }

    @JavascriptInterface
    public void setLockService(boolean on) {
        SharedPreferences p = act.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().putBoolean(KEY_LOCK, on).apply();
        if (on) {
            LockService.start(act);
        } else {
            LockService.stop(act);
        }
    }

    @JavascriptInterface
    public boolean lockServiceOn() {
        return lockServiceEnabled(act);
    }

    /** Desde la pantalla de bloqueo: pide a Android quitar el bloqueo (PIN o huella si los hay). */
    @JavascriptInterface
    public void unlock() {
        if (act instanceof LockActivity) {
            act.runOnUiThread(() -> ((LockActivity) act).unlock(null));
        }
    }

    /** Desde la pantalla de bloqueo: desbloquea y abre el aviso tocado. */
    @JavascriptInterface
    public void unlockOpen(final String key) {
        if (act instanceof LockActivity) {
            act.runOnUiThread(() -> ((LockActivity) act).unlock(() -> NotifService.open(act, key)));
        } else {
            NotifService.open(act, key);
        }
    }

    // ---------- Avisos ----------

    @JavascriptInterface
    public void requestNotifAccess() {
        start(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
    }

    @JavascriptInterface
    public String notifs() {
        return NotifService.snapshot(act);
    }

    @JavascriptInterface
    public void openNotif(String key) {
        NotifService.open(act, key);
    }
}
