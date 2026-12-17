package de.e91.kuehlmittel;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

/** Unsichtbarer Starter: startet nur das Overlay und schließt sich sofort wieder.
 *  Gedacht als „Navigations-App beim Start“ bei Radios ohne freien Autostart. */
public class StarterActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Prefs.get(this).edit().putBoolean(Prefs.USER_STOPPED, false).apply();
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            startActivity(new Intent(this, MainActivity.class));
        } else if (!OverlayService.running) {
            try { OverlayService.start(this); } catch (Exception ignored) { }
        }
        finish();
        overridePendingTransition(0, 0);
    }
}
