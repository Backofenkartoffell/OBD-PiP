package de.e91.kuehlmittel;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OverlayService extends Service {
    static final String ACTION_STOP = "de.e91.kuehlmittel.STOP";
    static final String ACTION_PAUSE = "de.e91.kuehlmittel.PAUSE";
    static final String CHANNEL = "overlay";

    static volatile String status = T.t("Stopped", "Gestoppt");
    static volatile boolean running;

    private static final int GREY = 0xFF888888, BLUE = 0xFF3D8BFF, GREEN = 0xFF2ECC71,
            ORANGE = 0xFFFF9F0A, RED = 0xFFFF3B30;

    private SharedPreferences prefs;
    private Handler ui;
    private WindowManager wm;
    private LinearLayout box;
    private GradientDrawable bg;
    private WindowManager.LayoutParams lp;
    private Thread worker;
    private volatile boolean alive, paused;
    private volatile Transport current;
    private ToneGenerator tone;
    private long lastBeep;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = Prefs.get(this);
        ui = new Handler(Looper.getMainLooper());
        if (!startInForeground()) { stopSelf(); return; }
        createOverlay();
        prefs.registerOnSharedPreferenceChangeListener(prefListener);
        running = true;
        alive = true;
        worker = new Thread(this::loop, "obd-worker");
        worker.start();
        Thread uw = new Thread(this::updateWatch, "update-watch");
        uw.setDaemon(true);
        uw.start();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String a = intent != null ? intent.getAction() : null;
        if (ACTION_STOP.equals(a)) { prefs.edit().putBoolean(Prefs.USER_STOPPED, true).apply(); stopSelf(); return START_NOT_STICKY; }
        if (ACTION_PAUSE.equals(a)) togglePause();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        alive = false;
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener);
        Transport t = current;
        if (t != null) t.close();
        if (worker != null) worker.interrupt();
        if (box != null) try { wm.removeView(box); } catch (Exception ignored) { }
        if (tone != null) tone.release();
        running = false;
        status = T.t("Stopped", "Gestoppt");
        super.onDestroy();
    }

    // ---------- Vordergrund-Dienst ----------

    private boolean startInForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "OBD PiP", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
            b = new Notification.Builder(this, CHANNEL);
        } else {
            b = new Notification.Builder(this);
        }
        int fl = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), fl);
        PendingIntent stop = PendingIntent.getService(this, 1, new Intent(this, OverlayService.class).setAction(ACTION_STOP), fl);
        PendingIntent pause = PendingIntent.getService(this, 2, new Intent(this, OverlayService.class).setAction(ACTION_PAUSE), fl);
        Notification n = b.setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setContentTitle(T.t("OBD PiP is running", "OBD PiP läuft"))
                .setContentText(T.t("Tap for settings", "Antippen für Einstellungen"))
                .setContentIntent(open)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, T.t("Pause / Resume", "Pause / Weiter"), pause).build())
                .addAction(new Notification.Action.Builder(null, T.t("Stop", "Beenden"), stop).build())
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
            else startForeground(1, n);
            return true;
        } catch (Exception e) {
            status = T.t("Start failed: ", "Start fehlgeschlagen: ") + e.getMessage();
            return false;
        }
    }

    /** Einmal am Tag nach einem neuen Release suchen und per Benachrichtigung melden. */
    private void updateWatch() {
        sleep(60_000);   // erst einmal in Ruhe verbinden lassen
        while (alive) {
            if (prefs.getBoolean(Prefs.AUTO_UPDATE, true)
                    && System.currentTimeMillis() - prefs.getLong(Prefs.LAST_CHECK, 0) > 24 * 3600_000L) {
                try {
                    Updater.Release r = Updater.latest();
                    prefs.edit().putLong(Prefs.LAST_CHECK, System.currentTimeMillis()).apply();
                    if (Updater.compare(r.version, Updater.installed(this)) > 0) notifyUpdate(r.version);
                } catch (Exception ignored) { }   // kein Internet: später nochmal
            }
            sleep(3600_000);
        }
    }

    private void notifyUpdate(String version) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel("updates", "Updates", NotificationManager.IMPORTANCE_DEFAULT));
            b = new Notification.Builder(this, "updates");
        } else {
            b = new Notification.Builder(this);
        }
        PendingIntent open = PendingIntent.getActivity(this, 3, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        nm.notify(2, b.setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("OBD PiP " + version + T.t(" is available", " ist verfügbar"))
                .setContentText(T.t("Tap to install the update", "Antippen, um das Update zu installieren"))
                .setContentIntent(open).setAutoCancel(true).build());
    }

    // ---------- Overlay-Fenster ----------

    private int dp(float v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    /** Shrink factor so the overlay always fits on the screen (1 = chosen size). */
    private float fit = 1f;

    private float scale() { return fit * Prefs.SIZE_SCALE[Prefs.sizeLevel(prefs)]; }

    private void createOverlay() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        box = new LinearLayout(this);
        bg = new GradientDrawable();
        bg.setColor(0xD0101010);
        bg.setStroke(dp(3), GREY);
        box.setBackground(bg);
        renderOverlay();

        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = prefs.getInt(Prefs.X, dp(20));
        lp.y = prefs.getInt(Prefs.Y, dp(20));

        box.setOnTouchListener(new android.view.View.OnTouchListener() {
            float sx, sy; int ox, oy; long downAt; boolean dragging, moved;
            @Override public boolean onTouch(android.view.View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = e.getRawX(); sy = e.getRawY(); ox = lp.x; oy = lp.y;
                        downAt = SystemClock.uptimeMillis(); dragging = false; moved = false; return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - sx, dy = e.getRawY() - sy;
                        if (!moved && Math.hypot(dx, dy) > dp(8)) {
                            moved = true;
                            dragging = !fixedPos();   // fixed position: the overlay does not move
                        }
                        if (dragging) { lp.x = ox + (int) dx; lp.y = oy + (int) dy; wm.updateViewLayout(box, lp); }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (moved && !dragging) {
                            // swipe on a fixed overlay: ignore, neither pause nor settings
                        } else if (dragging) {
                            measureAndPlace();
                            prefs.edit().putInt(Prefs.X, lp.x).putInt(Prefs.Y, lp.y).apply();
                        } else if (SystemClock.uptimeMillis() - downAt > 700) {
                            startActivity(new Intent(OverlayService.this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                        } else {
                            togglePause();
                        }
                        return true;
                }
                return false;
            }
        });
        wm.addView(box, lp);
        ui.post(this::renderOverlay);
    }

    /** Ein angezeigter Wert, mit Zahl und Skala für die Rundinstrumente. */
    static final class Reading {
        final String id, label, text; final double num, min, max, red; final int color;
        Reading(String id, String label, String text, double num, double min, double max, double red, int color) {
            this.id = id; this.label = label; this.text = text; this.num = num; this.min = min; this.max = max; this.red = red; this.color = color;
        }
    }

    // Was gerade angezeigt wird (vom Abfrage-Thread gesetzt, im UI-Thread gezeichnet)
    private volatile String mainText = "--";
    private volatile int mainColor = GREY;
    private volatile double mainNum = Double.NaN;
    private volatile List<Reading> extras = new ArrayList<>();

    private TextView tv(String text, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * Prefs.textScale(prefs));
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        // see-through background: a dark shadow keeps the text readable on light maps
        if (Prefs.transp(prefs) >= 2) t.setShadowLayer(dp(3), 0, dp(1), 0xFF000000);
        return t;
    }

    /** Alle Werte in der vom Nutzer gewählten Reihenfolge (Kühlmittel inklusive). */
    private List<Reading> ordered() {
        int warn = prefs.getInt(Prefs.WARN, 105);
        Reading cool = new Reading("cool", T.t("Coolant", "Kühlmittel"), mainText, mainNum, 40, 130, warn, mainColor);
        List<Reading> out = new ArrayList<>();
        List<Reading> ex = extras;
        for (String k : Prefs.order(prefs)) {
            if (k.equals("cool")) { out.add(cool); continue; }
            for (Reading r : ex) if (r.id.equals(k)) out.add(r);
        }
        return out;
    }

    private GaugeView gauge(Reading r, float sizeDp) {
        GaugeView g = new GaugeView(this);
        int textColor = r.id.equals("cool") && mainColor == GREY ? 0xFFCCCCCC : Color.WHITE;
        String text = r.id.equals("rpm") ? r.text.replace(T.t(" rpm", " U/min"), "") : r.text;   // gauge shows the number only
        g.set(r.label, text, r.num, r.min, r.max, r.red, r.color, textColor);
        g.setTextScale(Prefs.textScale(prefs));
        if (r.id.equals("dtc")) {
            // Fehlerspeicher nur als Warndreieck: grau = keine Fehler, orange = Fehler gespeichert, rot = Motorkontrollleuchte an
            int c = Double.isNaN(r.num) || r.num == 0 ? 0x55FFFFFF : r.text.contains(T.t("MIL", "MKL")) ? RED : ORANGE;
            g.setSymbol(c);
        }
        int px = dp(sizeDp);
        g.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        return g;
    }

    /** Draws the overlay, shrinks it if it is larger than the screen and keeps it fully visible. */
    private void renderOverlay() {
        if (box == null) return;
        buildOverlay();
        int[] size = measure();
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        if ((size[0] > dm.widthPixels || size[1] > dm.heightPixels) && fit > 0.3f) {
            fit *= Math.min((float) dm.widthPixels / size[0], (float) dm.heightPixels / size[1]) * 0.97f;
            buildOverlay();
        }
        measureAndPlace();
    }

    private int[] measure() {
        int u = android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED);
        box.measure(u, u);
        return new int[]{box.getMeasuredWidth(), box.getMeasuredHeight()};
    }

    /** True if a fixed position (top/middle/bottom × left/centre/right) is chosen instead of free dragging. */
    private boolean fixedPos() { return prefs.getInt(Prefs.POS_V, 0) != 0; }

    /** Moves the overlay back inside the screen if part of it would be cut off. */
    private void measureAndPlace() {
        if (box == null || lp == null || wm == null || !box.isAttachedToWindow()) return;
        int[] size = measure();
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        int x = lp.x, y = lp.y;
        if (fixedPos()) {
            int m = dp(8), v = prefs.getInt(Prefs.POS_V, 0), hz = prefs.getInt(Prefs.POS_H, 0);
            int fw = dm.widthPixels - size[0], fh = dm.heightPixels - size[1];
            x = hz == 0 ? m : hz == 1 ? fw / 2 : fw - m;
            y = v == 1 ? m : v == 2 ? fh / 2 : fh - m;
        }
        x = Math.max(0, Math.min(x, dm.widthPixels - size[0]));
        y = Math.max(0, Math.min(y, dm.heightPixels - size[1]));
        // Set the window size ourselves: a WRAP_CONTENT overlay window does not grow when a value gets
        // longer (e.g. 99 -> 110 °C), and the text would wrap and be cut off. A little slack keeps
        // rounding from wrapping the text.
        int w = size[0] + dp(4), hgt = size[1] + dp(2);
        if (x != lp.x || y != lp.y || w != lp.width || hgt != lp.height) {
            lp.x = x; lp.y = y; lp.width = w; lp.height = hgt;
            wm.updateViewLayout(box, lp);
        }
    }

    /**
     * Thin line between the values. Unlike a plain View it takes no room of its own when the overlay
     * measures itself, so it never stretches the overlay; it only fills the width (or height) the values need.
     */
    private static final class Separator extends android.view.View {
        Separator(Context c) { super(c); }
        @Override protected void onMeasure(int w, int h) {
            int mw = MeasureSpec.getMode(w) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(w) : 0;
            int mh = MeasureSpec.getMode(h) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(h) : 0;
            setMeasuredDimension(mw, mh);
        }
    }

    /**
     * Small bar under the coolant temperature (number design): filled from 40 to 130 °C in the warning
     * colour (blue cold, green normal, orange close to the limit, red from the limit, grey without data).
     */
    private android.view.View coolBar(float s) {
        final double num = mainNum;
        final int color = mainColor;
        android.view.View bar = new android.view.View(this) {
            final android.graphics.Paint pt = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(android.graphics.Canvas c) {
                float w = getWidth(), h = getHeight(), r = h / 2f;
                pt.setColor(0x40FFFFFF);
                c.drawRoundRect(0, 0, w, h, r, r, pt);
                if (Double.isNaN(num)) return;
                float f = (float) Math.max(0.06, Math.min(1, (num - 40) / 90.0));
                pt.setColor(color);
                c.drawRoundRect(0, 0, w * f, h, r, r, pt);
            }
        };
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(56 * s), Math.max(2, dp(5 * s)));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.topMargin = dp(2 * s);
        lp.bottomMargin = dp(3 * s);
        bar.setLayoutParams(lp);
        return bar;
    }

    /**
     * Layout params that let a text take the width it needs. A vertical LinearLayout would otherwise give
     * its children MATCH_PARENT, and they end up as narrow as the coolant bar, so "110 °C" wrapped.
     */
    private static LinearLayout.LayoutParams wrap(int gravity) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.gravity = gravity;
        return p;
    }

    /** Zeichnet das Overlay: Design (Standard/Rundinstrumente) × Anordnung (klassisch/nebeneinander/untereinander). */
    private void buildOverlay() {
        float s = scale();
        int layout = prefs.getInt(Prefs.LAYOUT, 0);
        boolean gauges = prefs.getInt(Prefs.STYLE, 0) == 1;
        int valueColor = mainColor == GREY ? 0xFFCCCCCC : Color.WHITE;
        List<Reading> all = ordered();
        box.removeAllViews();
        bg.setCornerRadius(dp(14 * s));
        bg.setColor(Prefs.overlayBackground(prefs));
        // Gauge design: no coloured frame, the coolant gauge shows the warning colour itself
        // No coloured frame any more: in the gauge design the arc shows the warning colour,
        // in the number design a small bar under the coolant temperature does
        bg.setStroke(0, 0);

        if (gauges) {
            box.setPadding(dp(6 * s), dp(6 * s), dp(6 * s), dp(6 * s));
            box.setGravity(Gravity.CENTER);
            if (layout == 0) {
                // Großes Kühlmittel-Instrument, die anderen klein in einer Reihe darunter
                box.setOrientation(LinearLayout.VERTICAL);
                for (Reading r : all) if (r.id.equals("cool")) box.addView(gauge(r, 120 * s));
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER);
                for (Reading r : all) if (!r.id.equals("cool")) row.addView(gauge(r, 62 * s));
                // WRAP_CONTENT: otherwise the row is only as wide as the big gauge and the outer small gauges are cut off
                if (row.getChildCount() > 0) box.addView(row, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            } else {
                box.setOrientation(layout == 1 ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
                for (Reading r : all) box.addView(gauge(r, 86 * s));
            }
            return;
        }

        if (layout == 0) {
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER_HORIZONTAL);
            box.setPadding(dp(12 * s), dp(6 * s), dp(12 * s), dp(8 * s));
            TextView l = tv(T.t("COOLANT", "KÜHLMITTEL"), 10 * s, 0xFFBBBBBB, false);
            l.setLetterSpacing(0.1f);
            box.addView(l, wrap(Gravity.CENTER_HORIZONTAL));
            TextView v = tv(mainText, 26 * s, valueColor, true);
            v.setMinWidth(dp(70 * s));
            box.addView(v, wrap(Gravity.CENTER_HORIZONTAL));
            box.addView(coolBar(s));
            // Each value on two lines: the name small and grey, below it the value with its unit
            android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
            for (Reading r : all) {
                if (r.id.equals("cool")) continue;
                if (sb.length() > 0) sb.append('\n');
                int a = sb.length();
                sb.append(r.label);
                sb.setSpan(new android.text.style.RelativeSizeSpan(0.8f), a, sb.length(), 0);
                sb.setSpan(new android.text.style.ForegroundColorSpan(0xFFBBBBBB), a, sb.length(), 0);
                sb.append('\n');
                int b = sb.length();
                sb.append(r.text);
                sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), b, sb.length(), 0);
            }
            if (sb.length() > 0) {
                TextView x = tv("", 12 * s, 0xFFFFFFFF, false);
                x.setText(sb);
                x.setGravity(Gravity.START);
                x.setLineSpacing(0, 1.1f);
                box.addView(x, wrap(Gravity.START));
            }
            return;
        }

        // Gleich große Kacheln
        boolean horizontal = layout == 1;
        box.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(6 * s), dp(6 * s), dp(6 * s), dp(6 * s));
        for (int i = 0; i < all.size(); i++) {
            Reading r = all.get(i);
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setPadding(dp(8 * s), dp(2 * s), dp(8 * s), dp(4 * s));
            TextView l = tv(r.label.toUpperCase(T.locale()), 9 * s, 0xFFBBBBBB, false);
            l.setLetterSpacing(0.08f);
            tile.addView(l, wrap(Gravity.CENTER_HORIZONTAL));
            TextView v = tv(r.text, 20 * s, r.id.equals("cool") ? valueColor : Color.WHITE, true);
            v.setMinWidth(dp(64 * s));
            tile.addView(v, wrap(Gravity.CENTER_HORIZONTAL));
            if (r.id.equals("cool")) tile.addView(coolBar(s));
            if (i > 0) {   // feine Trennlinie zwischen den Kacheln
                android.view.View sep = new Separator(this);
                sep.setBackgroundColor(0x40FFFFFF);
                box.addView(sep, horizontal ? new LinearLayout.LayoutParams(dp(1), LinearLayout.LayoutParams.MATCH_PARENT)
                        : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));
            }
            box.addView(tile, new LinearLayout.LayoutParams(
                    horizontal ? LinearLayout.LayoutParams.WRAP_CONTENT : LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    private void show(String text, int color) { show(text, color, Double.NaN); }

    private void show(String text, int color, double num) {
        mainText = text;
        mainColor = color;
        mainNum = num;
        ui.post(this::renderOverlay);
    }

    private void showExtra(List<Reading> list) {
        extras = list;
        ui.post(this::renderOverlay);
    }

    @Override public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        fit = 1f;   // screen rotated or resized: fit again
        ui.post(this::renderOverlay);
    }

    private final SharedPreferences.OnSharedPreferenceChangeListener prefListener = (sp, key) -> {
        if (Prefs.SIZE.equals(key) || Prefs.SIZE_LEVEL.equals(key) || Prefs.TRANSP.equals(key) || Prefs.LAYOUT.equals(key) || Prefs.STYLE.equals(key) || Prefs.ORDER.equals(key) || Prefs.TEXT.equals(key) || Prefs.UNIT.equals(key)
                || Prefs.POS_V.equals(key) || Prefs.POS_H.equals(key)
                || (key != null && key.startsWith("show"))) {
            fit = 1f;   // size or content changed: try the chosen size again
            ui.post(this::renderOverlay);
        }
    };

    private void showTemp(int t) {
        int warn = prefs.getInt(Prefs.WARN, 105);
        int c = t < 70 ? BLUE : t >= warn ? RED : t >= warn - 5 ? ORANGE : GREEN;
        show(T.temp(t), c, t);
        if (t >= warn && prefs.getBoolean(Prefs.BEEP, true)) {
            long now = SystemClock.elapsedRealtime();
            if (now - lastBeep > 30000) {
                lastBeep = now;
                try {
                    if (tone == null) tone = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100);
                    tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1500);
                } catch (Exception ignored) { }
            }
        }
    }

    private void togglePause() {
        paused = !paused;
        if (paused) {
            Transport t = current;
            if (t != null) t.close();   // free the adapter at once, e.g. for another OBD app
            show("II", GREY);
            showExtra(new ArrayList<>());
            status = T.t("Paused – adapter is free", "Pausiert – Adapter ist frei");
        } else {
            show("…", GREY);
        }
        if (worker != null) worker.interrupt();
    }

    // ---------- OBD-Abfrage ----------

    private static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) { } }

    /** Nutzdaten-Bytes einer Mode-01-Antwort („41 PID A B …“), oder null. */
    static int[] parsePid(String response, int pid, int bytes) {
        if (response == null) return null;
        String key = String.format("41%02X", pid);
        for (String line : response.split("[\\r\\n]+")) {
            String s = line.replace(" ", "").toUpperCase();
            int i = s.indexOf(key);
            if (i >= 0 && s.length() >= i + 4 + bytes * 2) {
                try {
                    int[] d = new int[bytes];
                    for (int k = 0; k < bytes; k++) d[k] = Integer.parseInt(s.substring(i + 4 + k * 2, i + 6 + k * 2), 16);
                    return d;
                } catch (NumberFormatException ignored) { }
            }
        }
        return null;
    }

    static Integer parseCoolant(String response) {
        int[] d = parsePid(response, 0x05, 1);
        return d == null ? null : d[0] - 40;
    }

    /** Unterstützte PIDs aus der Antwort auf 0100 / 0120 (Bitmaske). */
    private static void readSupport(String r, int base, boolean[] sup) {
        int[] d = parsePid(r, base, 4);
        if (d == null) return;
        for (int b = 0; b < 32; b++) {
            if ((d[b / 8] & (0x80 >> (b % 8))) != 0) sup[base + b + 1] = true;
        }
    }

    private static String fmt(String f, double v) { return String.format(T.locale(), f, v); }

    /** Ein zusätzlicher Wert: Name, PID (0 = Spannung über ATRV) und Anzeige. */
    private static final class Item {
        final String id, key, label; final int pid, bytes; final double min, max, red;
        /** Read at most every this many ms (values that change slowly need not slow the others down). */
        final long every;
        String text = "…"; double num = Double.NaN; long lastRead;
        Item(String id, String key, String label, int pid, int bytes, double min, double max, double red) {
            this(id, key, label, pid, bytes, min, max, red, 0);
        }
        Item(String id, String key, String label, int pid, int bytes, double min, double max, double red, long every) {
            this.id = id; this.key = key; this.label = label; this.pid = pid; this.bytes = bytes;
            this.min = min; this.max = max; this.red = red; this.every = every;
        }
        void set(String t, double n) { text = t; num = n; }
    }

    private final Item[] items = {
            new Item("volt", Prefs.SHOW_VOLT, T.t("Battery", "Batterie"), 0, 0, 10, 16, 15.2),
            new Item("boost", Prefs.SHOW_BOOST, T.t("Boost", "Ladedruck"), 0x0B, 1, 0, 2, Double.NaN),
            new Item("iat", Prefs.SHOW_IAT, T.t("Intake air", "Ansaugluft"), 0x0F, 1, -20, 80, 60),
            new Item("rpm", Prefs.SHOW_RPM, T.t("RPM", "Drehzahl"), 0x0C, 2, 0, 5000, 4200),
            new Item("dtc", Prefs.SHOW_DTC, T.t("Faults", "Fehler"), 0x01, 1, 0, 10, 1, 30000),
            new Item("oil", Prefs.SHOW_OIL, T.t("Oil", "Öl"), 0x5C, 1, 40, 150, 130),
            new Item("speed", Prefs.SHOW_SPEED, T.t("Speed", "Tempo"), 0x0D, 1, 0, 200, Double.NaN),
            new Item("load", Prefs.SHOW_LOAD, T.t("Load", "Last"), 0x04, 1, 0, 100, Double.NaN),
            new Item("fuel", Prefs.SHOW_FUEL, T.t("Fuel", "Tank"), 0x2F, 1, 0, 100, Double.NaN, 10000),
            new Item("amb", Prefs.SHOW_AMB, T.t("Outside", "Außen"), 0x46, 1, -20, 50, Double.NaN, 10000),
            new Item("thr", Prefs.SHOW_THR, T.t("Throttle", "Drossel"), 0x11, 1, 0, 100, Double.NaN),
    };
    private int baro = 101;   // kPa, wird ersetzt falls das Steuergerät PID 33 liefert

    private List<Reading> extraList() {
        List<Reading> l = new ArrayList<>();
        for (Item it : items) if (prefs.getBoolean(it.key, false))
            l.add(new Reading(it.id, it.label, it.text, it.num, it.min, it.max, it.red, 0xFFE0E0E0));
        return l;
    }

    private void readItem(Transport t, Item it, boolean[] sup) throws Exception {
        if (it.pid == 0) {
            String r = t.command("ATRV", 2000).replace("V", "").replace(",", ".").trim();
            try { double v = Double.parseDouble(r); it.set(fmt("%.1f V", v), v); } catch (NumberFormatException e) { it.set(T.t("n/a", "n. v."), Double.NaN); }
            return;
        }
        if (!sup[it.pid]) { it.set(T.t("n/a", "n. v."), Double.NaN); return; }
        int[] d = parsePid(t.command(String.format("01%02X", it.pid), 4000), it.pid, it.bytes);
        if (d == null) { it.set("–", Double.NaN); return; }
        switch (it.pid) {
            case 0x0B: { double b = Math.max(0, d[0] - baro) / 100.0; it.set(fmt("%.2f bar", b), b); break; }
            case 0x0F: it.set(T.temp(d[0] - 40), d[0] - 40); break;
            case 0x0C: { int rpm = (d[0] * 256 + d[1]) / 4; it.set(rpm + T.t(" rpm", " U/min"), rpm); break; }
            case 0x01: { int n = d[0] & 0x7F; boolean mil = (d[0] & 0x80) != 0; it.set(n + (mil ? T.t(" MIL", " MKL") : ""), n); break; }
            case 0x5C: case 0x46: it.set(T.temp(d[0] - 40), d[0] - 40); break;
            case 0x0D: it.set(d[0] + " km/h", d[0]); break;
            case 0x04: case 0x2F: case 0x11: { int pc = Math.round(d[0] * 100f / 255f); it.set(pc + " %", pc); break; }
        }
    }

    private void demoItems(int temp) {
        double load = (Math.sin(SystemClock.elapsedRealtime() / 3000.0) + 1) / 2;
        for (Item it : items) {
            switch (it.pid) {
                case 0: { double v = 14.0 + load * 0.3; it.set(fmt("%.1f V", v), v); break; }
                case 0x0B: { double b = load * 1.2; it.set(fmt("%.2f bar", b), b); break; }
                case 0x0F: { int i = 15 + temp / 6; it.set(T.temp(i), i); break; }
                case 0x0C: { int r = 800 + (int) (load * 1800); it.set(r + T.t(" rpm", " U/min"), r); break; }
                case 0x01: it.set("0", 0); break;
                case 0x5C: { int o = Math.min(95, 10 + temp * 8 / 10); it.set(T.temp(o), o); break; }
                case 0x0D: { int v = (int) (load * 120); it.set(v + " km/h", v); break; }
                case 0x04: { int v = (int) (15 + load * 70); it.set(v + " %", v); break; }
                case 0x2F: it.set("62 %", 62); break;
                case 0x46: it.set(T.temp(12), 12); break;
                case 0x11: { int v = (int) (10 + load * 60); it.set(v + " %", v); break; }
            }
        }
    }

    private void loop() {
        int demo = 20;
        while (alive) {
            if (paused) { sleep(500); continue; }

            if (prefs.getBoolean(Prefs.DEMO, false)) {
                demo = demo >= 112 ? 20 : demo + 3;
                showTemp(demo);
                demoItems(demo);
                showExtra(extraList());
                status = T.t("Demo mode – ", "Demo-Modus – ") + T.temp(demo);
                sleep(1000);
                continue;
            }

            if (prefs.getString(Prefs.ADDRESS, "").isEmpty() && !"wifi".equals(prefs.getString(Prefs.TRANSPORT, ""))) {
                status = T.t("No adapter selected", "Kein Adapter ausgewählt");
                show("--", GREY);
                showExtra(new ArrayList<>());
                sleep(2000);
                continue;
            }

            Transport t = null;
            try {
                status = T.t("Connecting to ", "Verbinde mit ") + prefs.getString(Prefs.NAME, "Adapter") + " …";
                show("…", GREY);
                t = Transport.create(this, prefs);
                current = t;
                t.connect();
                if (paused) throw new InterruptedException();
                String id = t.command("ATZ", 4000);
                for (String c : new String[]{"ATE0", "ATL0", "ATS0", "ATH0", "ATAT1", "ATSP0"}) t.command(c, 2000);
                status = T.t("Adapter connected (", "Adapter verbunden (") + id.replaceAll("\\s+", " ").trim() + T.t("), looking for the car …", "), suche Fahrzeug …");

                // Protokollsuche (K-Line/CAN) und welche Werte das Steuergerät liefert
                boolean[] sup = new boolean[0x61];
                readSupport(t.command("0100", 20000), 0x00, sup);
                if (sup[0x20]) {
                    try { readSupport(t.command("0120", 4000), 0x20, sup); } catch (Exception ignored) { }
                }
                if (sup[0x40]) {
                    try { readSupport(t.command("0140", 4000), 0x40, sup); } catch (Exception ignored) { }
                }
                // Remember what this car supplies, so the settings can mark the other values
                StringBuilder has = new StringBuilder("cool");
                for (Item it : items) if (it.pid == 0 || sup[it.pid]) has.append(',').append(it.id);
                prefs.edit().putString(Prefs.SUPPORTED, has.toString()).apply();
                if (sup[0x33]) {
                    try { int[] b = parsePid(t.command("0133", 4000), 0x33, 1); if (b != null && b[0] > 60) baro = b[0]; } catch (Exception ignored) { }
                }
                for (Item it : items) { it.set("…", Double.NaN); it.lastRead = 0; }

                int fails = 0;
                long lastCoolant = 0;
                while (alive && !paused) {
                    long now = SystemClock.elapsedRealtime();
                    if (now - lastCoolant >= 1500) {
                        lastCoolant = now;
                        String r = t.command("0105", 5000);
                        Integer v = parseCoolant(r);
                        if (v != null) {
                            fails = 0;
                            showTemp(v);
                            status = T.t("Connected – ", "Verbunden – ") + T.temp(v);
                        } else {
                            fails++;
                            status = T.t("Unexpected answer: ", "Unerwartete Antwort: ") + r.replaceAll("\\s+", " ");
                            if (fails >= 5) throw new Exception(T.t("No data from the car – is the ignition on?", "Keine Daten vom Fahrzeug – ist die Zündung an?"));
                        }
                    }
                    boolean any = false;
                    for (Item it : items) {
                        if (!prefs.getBoolean(it.key, false) || paused) continue;
                        any = true;
                        long now2 = SystemClock.elapsedRealtime();
                        if (it.every > 0 && it.lastRead != 0 && now2 - it.lastRead < it.every) continue;   // slow values less often
                        it.lastRead = now2;
                        readItem(t, it, sup);
                    }
                    showExtra(extraList());
                    sleep(any ? 250 : 1500);
                }
            } catch (InterruptedException ignored) {
            } catch (SecurityException e) {
                status = T.t("Bluetooth permission missing – open the app and allow it", "Bluetooth-Berechtigung fehlt – App öffnen und erlauben");
                show("--", GREY);
            } catch (Exception e) {
                if (!paused) {
                    status = T.t("Error: ", "Fehler: ") + e.getMessage();
                    show("--", GREY);
                }
            } finally {
                if (t != null) t.close();
                current = null;
            }
            if (!paused) showExtra(new ArrayList<>());
            if (alive && !paused) sleep(4000);
        }
    }

    static void start(Context c) {
        Intent i = new Intent(c, OverlayService.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
    }
}
