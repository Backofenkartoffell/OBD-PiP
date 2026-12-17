package de.e91.kuehlmittel;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;

/**
 * Bedienungshilfe-Dienst nur für den Autostart: Android startet aktivierte Bedienungshilfen
 * nach jedem Hochfahren selbst – auch auf Radios, die BOOT_COMPLETED für fremde Apps sperren.
 * Liest keine Bildschirminhalte.
 */
public class StartService extends AccessibilityService {
    private long lastCheck;

    @Override
    protected void onServiceConnected() {
        // Neuer Start des Systems bzw. des Dienstes: ein früheres „Beenden“ gilt nicht mehr
        Prefs.get(this).edit().putBoolean(Prefs.USER_STOPPED, false).apply();
        tryStart(this);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        // Wächter: falls das Radio das Overlay beendet hat, wieder starten (höchstens alle 15 s prüfen)
        long now = SystemClock.elapsedRealtime();
        if (now - lastCheck < 15000) return;
        lastCheck = now;
        if (!OverlayService.running) tryStart(this);
    }

    @Override public void onInterrupt() { }

    static void tryStart(Context c) {
        SharedPreferences p = Prefs.get(c);
        if (!p.getBoolean(Prefs.AUTOSTART, true) || p.getBoolean(Prefs.USER_STOPPED, false)) return;
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(c)) return;
        if (OverlayService.running) return;
        try { OverlayService.start(c); } catch (Exception ignored) { }
    }

    static boolean isEnabled(Context c) {
        String list = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (list == null) return false;
        String me = new ComponentName(c, StartService.class).flattenToString();
        String meShort = new ComponentName(c, StartService.class).flattenToShortString();
        for (String s : list.split(":")) if (s.equalsIgnoreCase(me) || s.equalsIgnoreCase(meShort)) return true;
        return false;
    }
}
