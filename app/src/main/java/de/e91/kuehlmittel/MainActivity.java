package de.e91.kuehlmittel;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.util.TypedValue;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@SuppressLint("MissingPermission")
public class MainActivity extends Activity {
    private SharedPreferences p;
    private LinearLayout root;
    private TextView statusText, adapterText;
    private int sizeLevel, transp;
    private TextView sizeText, transpText;
    private int warn = 105;
    private ScrollView sv;
    private boolean skipSave;
    private TextView warnText;
    private SettingRow autostartRow, beepRow, demoRow, updateAutoRow;
    private LinearLayout cur;
    private static final String EXTRA_FOCUS = "focus";
    private Button overlayPermBtn;
    private TextView accessText;
    private LinearLayout valuesBox;
    private TextView updateText, notesText;
    private Button installBtn;
    private volatile Updater.Release available;
    private volatile String updateState = "";
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() { refresh(); h.postDelayed(this, 1000); }
    };

    private static final String[] TRANSPORTS = {"classic", "ble", "wifi"};

    private int dp(float v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = Prefs.get(this);
        if (getActionBar() != null) getActionBar().hide();   // the first card shows the name
        getWindow().setStatusBarColor(0xFF111316);
        sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF111316);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(24));
        sv.addView(root);
        setContentView(sv);
        cur = root;

        // ---- Status and start ----
        card(null, "OBD PiP");
        statusText = text("", 15);
        statusText.setTextColor(0xFFFFFFFF);
        statusText.setPadding(dp(12), dp(10), dp(12), dp(10));
        statusText.setBackground(Ui.round(this, 0xFF2A2D31, 10));
        overlayPermBtn = button(T.t("Grant \"Display over other apps\" permission", "Berechtigung „Über anderen Apps einblenden“ erteilen"), v -> requestOverlayPermission());
        LinearLayout startRow = new LinearLayout(this);
        startRow.setOrientation(LinearLayout.HORIZONTAL);
        cur.addView(startRow);
        Button startBtn = makeButton(T.t("Start / restart overlay", "Overlay starten / neu starten"), v -> startOverlay(), 0xFF0A84FF);
        Button stopBtn = makeButton(T.t("Stop overlay", "Overlay beenden"), v -> { save(); p.edit().putBoolean(Prefs.USER_STOPPED, true).apply(); stopService(new Intent(this, OverlayService.class)); }, 0xFF2E333A);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, dp(56), 1);
        half.topMargin = dp(8);
        startRow.addView(startBtn, half);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, dp(56), 1);
        half2.topMargin = dp(8);
        half2.leftMargin = dp(8);
        startRow.addView(stopBtn, half2);
        note(T.t("Car controller: turn = next setting, press = change. Settings with ‹ › : press, turn to change the value, press again.",
                "Auto-Controller: Drehen = nächste Einstellung, Drücken = ändern. Einstellungen mit ‹ › : drücken, drehen zum Ändern, nochmal drücken."));

        // ---- 1. Adapter ----
        card("1", T.t("OBD adapter", "OBD-Adapter"));
        int ti = Math.max(0, java.util.Arrays.asList(TRANSPORTS).indexOf(p.getString(Prefs.TRANSPORT, "classic")));
        row(100, SettingRow.choice(this, T.t("Connection", "Verbindung"),
                T.t("Bluetooth: OBDLink, ELM327 · LE: Veepeak BLE, vLinker", "Bluetooth: OBDLink, ELM327 · LE: Veepeak BLE, vLinker"),
                new String[]{"Bluetooth", "Bluetooth LE", T.t("Wi-Fi", "WLAN")}, ti, v -> {
                    p.edit().putString(Prefs.TRANSPORT, TRANSPORTS[v]).putString(Prefs.ADDRESS, "").putString(Prefs.NAME, "").apply();
                    refresh();
                }));
        adapterText = note("");
        adapterText.setPadding(dp(12), dp(4), dp(12), dp(4));
        button(T.t("Choose adapter", "Adapter auswählen"), v -> chooseAdapter());

        // ---- 2. Look ----
        card("2", T.t("Look", "Aussehen"));
        row(400, SettingRow.choice(this, "Design", null,
                new String[]{T.t("Numbers", "Zahlen"), T.t("Gauges", "Rundinstrumente")}, p.getInt(Prefs.STYLE, 0),
                v -> p.edit().putInt(Prefs.STYLE, v).apply()));
        row(300, SettingRow.choice(this, T.t("Layout", "Anordnung"),
                T.t("Classic = coolant large, the rest small below", "Klassisch = Kühlmittel groß, Rest klein darunter"),
                new String[]{T.t("Classic", "Klassisch"), T.t("Side by side", "Nebeneinander"), T.t("Stacked", "Untereinander")},
                p.getInt(Prefs.LAYOUT, 0), v -> p.edit().putInt(Prefs.LAYOUT, v).apply()));
        sizeLevel = Prefs.sizeLevel(p);
        row(800, SettingRow.number(this, T.t("Size", "Größe"), null, 0, Prefs.SIZE_SCALE.length - 1, sizeLevel,
                MainActivity::sizeName, v -> { sizeLevel = v; save(); }));
        row(500, SettingRow.choice(this, T.t("Text size", "Textgröße"),
                T.t("Only the text, independent of the size", "Nur die Schrift, unabhängig von der Größe"),
                new String[]{T.t("Small", "Klein"), "Normal", T.t("Large", "Groß"), T.t("Extra large", "Sehr groß")},
                p.getInt(Prefs.TEXT, 1), v -> p.edit().putInt(Prefs.TEXT, v).apply()));
        transp = Prefs.transp(p);
        row(810, SettingRow.number(this, T.t("Transparency", "Transparenz"), T.t("Of the background", "Des Hintergrunds"),
                0, Prefs.TRANSP_STEPS - 1, transp, MainActivity::transpName, v -> { transp = v; save(); }));

        // ---- 3. Position ----
        card("3", "Position");
        note(T.t("Fixed positions need no touch screen.", "Feste Positionen brauchen keinen Touchscreen."));
        String[] vPos = {T.t("Free (drag)", "Frei (ziehen)"), T.t("Top", "Oben"), T.t("Middle", "Mitte"), T.t("Bottom", "Unten")};
        String[] hPos = {T.t("Left", "Links"), T.t("Centre", "Mitte"), T.t("Right", "Rechts")};
        SettingRow hRow = SettingRow.choice(this, T.t("Horizontal", "Waagerecht"), null, hPos, p.getInt(Prefs.POS_H, 0),
                v -> p.edit().putInt(Prefs.POS_H, v).apply());
        row(700, SettingRow.choice(this, T.t("Vertical", "Senkrecht"), null, vPos, p.getInt(Prefs.POS_V, 0), v -> {
            p.edit().putInt(Prefs.POS_V, v).apply();
            hRow.setEnabled(v != 0);
        }));
        row(710, hRow);
        hRow.setEnabled(p.getInt(Prefs.POS_V, 0) != 0);

        // ---- 4. Values ----
        card("4", T.t("Values and order", "Werte und Reihenfolge"));
        note(T.t("On/off: tap or press. Order: ▲ ▼, or with the knob press ▲▼, turn, press again.",
                "An/Aus: antippen oder drücken. Reihenfolge: ▲ ▼, oder mit dem Knopf ▲▼ drücken, drehen, nochmal drücken."));
        valuesBox = new LinearLayout(this);
        valuesBox.setOrientation(LinearLayout.VERTICAL);
        cur.addView(valuesBox);
        renderValues();
        note(T.t("Fault memory: shows the number of emission-related faults stored in the engine control unit (OBD). \"MIL\" = check engine light on. Faults of other control units (airbag, ABS …) and all details still need a full diagnostic app.", "Fehlerspeicher: zeigt die Anzahl der abgasrelevanten Fehler im Motorsteuergerät (OBD). „MKL“ = Motorkontrollleuchte an. Fehler anderer Steuergeräte (Airbag, ABS …) und alle Details zeigt weiterhin eine Diagnose-App."));
        note(T.t("All values are standard OBD2. Which ones a car supplies differs: after the first connection, values your car does not supply are marked here, and the overlay shows \"n/a\" for them.",
                "Alle Werte sind Standard-OBD2. Welche ein Auto liefert, ist verschieden: Nach der ersten Verbindung sind hier die Werte markiert, die dein Auto nicht liefert; das Overlay zeigt dafür „n. v.“."));

        // ---- 5. Warning ----
        card("5", T.t("Warning", "Warnung"));
        warn = p.getInt(Prefs.WARN, 105);
        row(820, SettingRow.number(this, T.t("Warning from", "Warnung ab"), T.t("Coolant turns red", "Kühlmittel wird rot"),
                70, 130, warn, T::temp, v -> { warn = v; save(); }));
        beepRow = row(830, SettingRow.toggle(this, T.t("Beep when the limit is exceeded", "Warnton bei Überschreitung"), null,
                p.getBoolean(Prefs.BEEP, true), v -> save()));

        // ---- 6. General ----
        card("6", T.t("General", "Allgemein"));
        row(600, SettingRow.choice(this, "Language / Sprache", null, new String[]{"English", "Deutsch"}, T.de ? 1 : 0,
                v -> setLanguage(v == 1)));
        row(610, SettingRow.choice(this, T.t("Temperature unit", "Temperatureinheit"), null,
                new String[]{"Celsius (°C)", "Fahrenheit (°F)"}, T.fahrenheit ? 1 : 0, v -> {
                    if ((v == 1) == T.fahrenheit) return;
                    save();
                    T.fahrenheit = v == 1;
                    p.edit().putString(Prefs.UNIT, T.fahrenheit ? "f" : "c").apply();
                    reopen(610);   // redraw all texts in the new unit
                }));
        autostartRow = row(840, SettingRow.toggle(this, T.t("Start automatically when the radio boots", "Beim Hochfahren des Radios automatisch starten"), null,
                p.getBoolean(Prefs.AUTOSTART, true), v -> save()));
        demoRow = row(850, SettingRow.toggle(this, T.t("Demo mode", "Demo-Modus"), T.t("Test without a car", "Ohne Auto testen"),
                p.getBoolean(Prefs.DEMO, false), v -> save()));

        // ---- 7. Reliable autostart ----
        card("7", T.t("Reliable autostart", "Zuverlässiger Autostart"));
        accessText = note("");
        button(T.t("Turn on accessibility service \"OBD PiP Autostart\"", "Bedienungshilfe „OBD PiP Autostart“ einschalten"), v -> {
            try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
            catch (Exception e) { toast(T.t("Please turn it on in Settings under Accessibility", "Bitte in den Einstellungen unter Bedienungshilfen einschalten")); }
        });

        // ---- 8. Update ----
        card("8", "Update");
        updateText = note("");
        updateText.setTextColor(0xFFFFFFFF);
        updateAutoRow = row(860, SettingRow.toggle(this, T.t("Check once a day", "Einmal am Tag prüfen"), T.t("Automatically", "Automatisch"),
                p.getBoolean(Prefs.AUTO_UPDATE, true), v -> save()));
        button(T.t("Check for updates", "Nach Updates suchen"), v -> checkUpdate());
        installBtn = button(T.t("Install update", "Update installieren"), v -> installUpdate());
        installBtn.setBackground(Ui.buttonBg(this, 0xFF0A84FF));
        installBtn.setVisibility(View.GONE);
        notesText = note("");
        notesText.setVisibility(View.GONE);

        // ---- 9. Backup ----
        card("9", T.t("Backup", "Sicherung"));
        note(T.t("Saves all settings (adapter, display, values, order …) to a file, e.g. before a reset of the radio.",
                "Speichert alle Einstellungen (Adapter, Anzeige, Werte, Reihenfolge …) in einer Datei, z. B. vor einem Zurücksetzen des Radios."));
        button(T.t("Save settings to a file", "Einstellungen in Datei sichern"), v -> backupSave());
        button(T.t("Restore settings from a file", "Einstellungen aus Datei wiederherstellen"), v -> backupLoad());

        // ---- Help ----
        card("?", T.t("How to use", "Bedienung"));
        note(T.t("• Move the overlay: press and drag (or choose a fixed position)\n", "• Overlay verschieben: gedrückt halten und ziehen (oder feste Position wählen)\n")
                + T.t("• Tap: pause – frees the adapter, e.g. for another OBD app. Tap again: resume\n", "• Kurz antippen: Pause – der Adapter wird freigegeben, z. B. für eine andere OBD-App. Nochmal antippen: weiter\n")
                + T.t("• Long press: open these settings\n", "• Lange drücken: diese Einstellungen öffnen\n")
                + T.t("• Colours: blue < " + T.temp(70) + ", green normal, orange close to the warning limit, red from the warning limit", "• Farben: blau < " + T.temp(70) + ", grün normal, orange kurz vor der Warnschwelle, rot ab Warnschwelle"));

        int focus = getIntent().getIntExtra(EXTRA_FOCUS, 0);
        if (focus != 0) {
            View f = findViewById(focus);
            if (f != null) h.post(() -> { f.requestFocus(); });
        }
        requestRuntimePermissions();
    }

    /** Switch the app language; a running overlay restarts so it uses the new language too. */
    private void setLanguage(boolean german) {
        if (german == T.de) return;
        save();
        p.edit().putString(Prefs.LANG, german ? "de" : "en").apply();
        T.de = german;
        if (OverlayService.running) {
            stopService(new Intent(this, OverlayService.class));
            h.postDelayed(() -> OverlayService.start(getApplicationContext()), 300);
        }
        reopen(600);
    }

    /**
     * Opens this screen anew from the saved settings so every text is redrawn. The setting with the
     * given id gets the focus again, so a car controller stays where it was.
     */
    private void reopen(int focusId) {
        skipSave = true;
        finish();
        overridePendingTransition(0, 0);
        startActivity(new Intent(this, MainActivity.class).putExtra(EXTRA_FOCUS, focusId));
        overridePendingTransition(0, 0);
    }

    @Override protected void onResume() {
        super.onResume();
        h.post(tick);
        if (p.getBoolean(Prefs.AUTO_UPDATE, true) && System.currentTimeMillis() - p.getLong(Prefs.LAST_CHECK, 0) > 24 * 3600_000L)
            checkUpdate();
    }
    @Override protected void onPause() { super.onPause(); h.removeCallbacks(tick); if (!skipSave) save(); }

    // ---------- Car controller (iDrive knob, steering wheel keys, D-pad) ----------

    private <V extends View> V ring(V v) { return Ui.ring(v); }

    /** The row the knob is editing right now (null = turning moves between settings). */
    private Ui.Editable editing;

    private void setEditing(Ui.Editable e) {
        if (editing != null) editing.setEditing(false);
        editing = e;
        if (e != null) e.setEditing(true);
    }

    @Override public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        if (editing != null) setEditing(null);
        return super.dispatchTouchEvent(ev);
    }

    /**
     * Turning the knob (or pressing up/down/left/right) walks through all settings one after
     * another, top to bottom. Pressing the knob (OK / Enter) switches on/off, or starts editing a
     * setting with ‹ ›: then turning changes the value and another press (or Back) finishes.
     */
    @Override public boolean dispatchKeyEvent(android.view.KeyEvent e) {
        int k = e.getKeyCode();
        boolean down = e.getAction() == android.view.KeyEvent.ACTION_DOWN;
        boolean ok = k == android.view.KeyEvent.KEYCODE_ENTER || k == android.view.KeyEvent.KEYCODE_DPAD_CENTER
                || k == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER;
        int dir = 0;
        if (k == android.view.KeyEvent.KEYCODE_DPAD_DOWN || k == android.view.KeyEvent.KEYCODE_DPAD_RIGHT) dir = View.FOCUS_FORWARD;
        else if (k == android.view.KeyEvent.KEYCODE_DPAD_UP || k == android.view.KeyEvent.KEYCODE_DPAD_LEFT) dir = View.FOCUS_BACKWARD;

        if (editing != null) {
            if (dir != 0) { if (down) editing.step(dir == View.FOCUS_FORWARD ? 1 : -1); return true; }
            if (ok || k == android.view.KeyEvent.KEYCODE_BACK || k == android.view.KeyEvent.KEYCODE_ESCAPE) {
                if (!down) setEditing(null);
                return true;
            }
        }
        View f = getCurrentFocus();
        if (ok && f instanceof Ui.Editable) {
            // Act when the knob is released, so the same press cannot also end the editing again.
            if (!down) {
                if (f instanceof SettingRow && (((SettingRow) f).isToggle() || ((SettingRow) f).choices() == 2)) ((SettingRow) f).step(1);
                else setEditing((Ui.Editable) f);
            }
            return true;
        }
        if (dir == 0) return super.dispatchKeyEvent(e);
        if (down) {
            View next = f == null ? null : f.focusSearch(dir);
            if (next == null) {
                java.util.ArrayList<View> all = root.getFocusables(View.FOCUS_FORWARD);
                if (!all.isEmpty()) next = dir == View.FOCUS_FORWARD ? all.get(0) : all.get(all.size() - 1);
            }
            if (next != null) {
                next.requestFocus();
                if (next == root.getFocusables(View.FOCUS_FORWARD).get(0)) sv.smoothScrollTo(0, 0);
            }
        }
        return true;
    }

    private static String sizeName(int level) {
        String[][] n = {{"Tiny", "Winzig"}, {"Extra small", "Sehr klein"}, {"Smaller", "Kleiner"}, {"Small", "Klein"},
                {"Medium", "Mittel"}, {"Large", "Groß"}, {"Extra large", "Sehr groß"}};
        return T.t(n[level][0], n[level][1]);
    }

    private static String transpName(int step) {
        return step == 0 ? T.t("0 % (solid)", "0 % (deckend)")
                : step == Prefs.TRANSP_STEPS - 1 ? T.t("100 % (none)", "100 % (keiner)")
                : (step * 20) + " %";
    }

    // ---------- Backup ----------

    private static final int REQ_SAVE = 41, REQ_LOAD = 42;

    private void backupSave() {
        save();
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/json").putExtra(Intent.EXTRA_TITLE, Backup.FILE_NAME);
        try { startActivityForResult(i, REQ_SAVE); }
        catch (Exception noPicker) {
            java.io.File f = Backup.fallbackFile(this);
            try (java.io.FileOutputStream o = new java.io.FileOutputStream(f)) {
                o.write(Backup.export(this).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                toast(T.t("Saved: ", "Gespeichert: ") + f.getAbsolutePath());
            } catch (Exception e) { toast(T.t("Saving failed: ", "Sichern fehlgeschlagen: ") + e.getMessage()); }
        }
    }

    private void backupLoad() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
        try { startActivityForResult(i, REQ_LOAD); }
        catch (Exception noPicker) {
            try (java.io.InputStream in = new java.io.FileInputStream(Backup.fallbackFile(this))) { restoreFrom(Backup.read(in)); }
            catch (Exception e) { toast(T.t("Restoring failed: ", "Wiederherstellen fehlgeschlagen: ") + e.getMessage()); }
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri u = data.getData();
        if (req == REQ_SAVE) {
            try (java.io.OutputStream o = getContentResolver().openOutputStream(u, "wt")) {
                if (o == null) throw new java.io.IOException("no stream");
                o.write(Backup.export(this).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                toast(T.t("Settings saved", "Einstellungen gesichert"));
            } catch (Exception e) { toast(T.t("Saving failed: ", "Sichern fehlgeschlagen: ") + e.getMessage()); }
        } else if (req == REQ_LOAD) {
            try (java.io.InputStream in = getContentResolver().openInputStream(u)) {
                if (in == null) throw new java.io.IOException("no stream");
                restoreFrom(Backup.read(in));
            } catch (Exception e) { toast(T.t("Restoring failed: ", "Wiederherstellen fehlgeschlagen: ") + e.getMessage()); }
        }
    }

    private void restoreFrom(String json) throws org.json.JSONException {
        int n = Backup.restore(this, json);
        toast(T.t(n + " settings restored", n + " Einstellungen wiederhergestellt"));
        if (OverlayService.running) {
            stopService(new Intent(this, OverlayService.class));
            h.postDelayed(() -> OverlayService.start(getApplicationContext()), 300);
        }
        reopen(0);
    }

    // ---------- UI helpers ----------

    /** Starts a new section: a rounded card with a number badge and a title. Following views go into it. */
    private void card(String num, String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(12), dp(12), dp(12), dp(12));
        c.setBackground(Ui.round(this, 0xFF1C1F24, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        root.addView(c, lp);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        head.setPadding(dp(4), 0, 0, dp(6));
        if (num != null) {
            TextView badge = new TextView(this);
            badge.setText(num);
            badge.setGravity(android.view.Gravity.CENTER);
            badge.setTextColor(0xFF111316);
            badge.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            badge.setBackground(Ui.round(this, SettingRow.ACCENT, 14));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(28), dp(28));
            bp.rightMargin = dp(10);
            head.addView(badge, bp);
        }
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        t.setTextColor(0xFFFFFFFF);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        head.addView(t);
        c.addView(head);
        cur = c;
    }

    private SettingRow row(int id, SettingRow r) {
        r.setId(id);
        cur.addView(r, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return r;
    }

    private TextView text(String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setPadding(dp(4), dp(4), dp(4), dp(4));
        cur.addView(t);
        return t;
    }

    /** Explanation text in grey. */
    private TextView note(String s) {
        TextView t = text(s, 14);
        t.setTextColor(0xFFA8ADB3);
        return t;
    }

    private Button makeButton(String s, View.OnClickListener l, int color) {
        Button b = ring(new Button(this));
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        b.setTextColor(0xFFFFFFFF);
        b.setBackground(Ui.buttonBg(this, color));
        b.setStateListAnimator(null);
        b.setPadding(dp(12), 0, dp(12), 0);
        b.setOnClickListener(l);
        return b;
    }

    private Button button(String s, View.OnClickListener l) {
        Button b = makeButton(s, l, 0xFF2E333A);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        lp.topMargin = dp(8);
        cur.addView(b, lp);
        return b;
    }

    /** Name of each value in the current language, and its on/off setting (null = always on). */
    private static String[] value(String k) {
        switch (k) {
            case "cool": return new String[]{T.t("Coolant temperature (always on)", "Kühlmitteltemperatur (immer an)"), null};
            case "volt": return new String[]{T.t("Battery voltage (V)", "Batteriespannung (V)"), Prefs.SHOW_VOLT};
            case "boost": return new String[]{T.t("Boost (bar)", "Ladedruck (bar)"), Prefs.SHOW_BOOST};
            case "iat": return new String[]{T.t("Intake air temperature", "Ansauglufttemperatur"), Prefs.SHOW_IAT};
            case "rpm": return new String[]{T.t("RPM", "Drehzahl (U/min)"), Prefs.SHOW_RPM};
            case "oil": return new String[]{T.t("Engine oil temperature", "Motoröltemperatur"), Prefs.SHOW_OIL};
            case "speed": return new String[]{T.t("Speed (km/h)", "Geschwindigkeit (km/h)"), Prefs.SHOW_SPEED};
            case "load": return new String[]{T.t("Engine load (%)", "Motorlast (%)"), Prefs.SHOW_LOAD};
            case "fuel": return new String[]{T.t("Fuel level (%)", "Tankfüllstand (%)"), Prefs.SHOW_FUEL};
            case "amb": return new String[]{T.t("Outside temperature", "Außentemperatur"), Prefs.SHOW_AMB};
            case "thr": return new String[]{T.t("Throttle position (%)", "Drosselklappe (%)"), Prefs.SHOW_THR};
            default: return new String[]{T.t("Engine fault memory (count)", "Fehlerspeicher Motor (Anzahl)"), Prefs.SHOW_DTC};
        }
    }

    /** ▲▼ handle of one value: tap the arrows, or press it with the knob and turn to move the value. */
    private final class MoveHandle extends LinearLayout implements Ui.Editable {
        final int idx, count;
        final TextView up, down;

        MoveHandle(int idx, int count) {
            super(MainActivity.this);
            this.idx = idx; this.count = count;
            setOrientation(HORIZONTAL);
            setGravity(android.view.Gravity.CENTER_VERTICAL);
            setPadding(dp(4), dp(4), dp(4), dp(4));
            setFocusable(true);
            setClickable(true);
            setContentDescription(T.t("Move ", "Verschieben ") + (idx + 1));
            ring(this);
            up = arrowView("▲", idx > 0, -1);
            down = arrowView("▼", idx < count - 1, 1);
            addView(up);
            addView(down);
        }

        private TextView arrowView(String s, boolean on, int d) {
            TextView t = new TextView(MainActivity.this);
            t.setText(s);
            t.setGravity(android.view.Gravity.CENTER);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            t.setTextColor(0xFFDDDDDD);
            t.setBackground(Ui.round(MainActivity.this, 0xFF2E333A, 10));
            t.setAlpha(on ? 1f : 0.3f);
            t.setOnClickListener(v -> step(d));
            t.setFocusable(false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(52), dp(48));
            lp.leftMargin = dp(4);
            t.setLayoutParams(lp);
            return t;
        }

        @Override public void step(int d) {
            int to = idx + d;
            if (to < 0 || to >= count) return;
            boolean wasEditing = editing == this;
            if (wasEditing) editing = null;
            move(idx, d);
            MoveHandle h2 = handles.get(to);
            if (wasEditing) { h2.requestFocus(); MainActivity.this.setEditing(h2); }
        }

        @Override public void setEditing(boolean on) {
            setBackground(on ? Ui.round(MainActivity.this, 0x33FF9F0A, 10) : null);
            up.setTextColor(on ? SettingRow.ACCENT : 0xFFDDDDDD);
            down.setTextColor(on ? SettingRow.ACCENT : 0xFFDDDDDD);
        }
    }

    private final List<MoveHandle> handles = new ArrayList<>();

    /** List of the values: on/off and order. */
    private void renderValues() {
        valuesBox.removeAllViews();
        handles.clear();
        List<String> order = Prefs.order(p);
        String sup = p.getString(Prefs.SUPPORTED, "");
        List<String> supported = sup.isEmpty() ? null : java.util.Arrays.asList(sup.split(","));
        for (int i = 0; i < order.size(); i++) {
            String[] v = value(order.get(i));
            String missing = supported != null && !supported.contains(order.get(i))
                    ? T.t("Your car does not supply this value", "Liefert dein Auto nicht") : null;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            View name;
            if (v[1] == null) {
                TextView t = new TextView(this);
                t.setText((i + 1) + ". " + v[0]);
                t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                t.setTextColor(0xFFF2F2F2);
                t.setPadding(dp(12), 0, dp(8), 0);
                name = t;
            } else {
                final String key = v[1];
                name = SettingRow.toggle(this, (i + 1) + ". " + v[0], missing, p.getBoolean(key, false),
                        x -> p.edit().putBoolean(key, x == 1).apply());
                name.setId(900 + i);
            }
            row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            MoveHandle mh = new MoveHandle(i, order.size());
            mh.setId(950 + i);
            handles.add(mh);
            row.addView(mh);
            row.setMinimumHeight(dp(60));
            valuesBox.addView(row, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    private void move(int i, int d) {
        List<String> order = Prefs.order(p);
        java.util.Collections.swap(order, i, i + d);
        p.edit().putString(Prefs.ORDER, android.text.TextUtils.join(",", order)).apply();
        renderValues();
    }

    private void refresh() {
        statusText.setText((OverlayService.running ? T.t("● Running: ", "● Läuft: ") : "○ ") + OverlayService.status);
        String t = p.getString(Prefs.TRANSPORT, "classic");
        String a = p.getString(Prefs.ADDRESS, "");
        if ("wifi".equals(t)) adapterText.setText(T.t("Address: ", "Adresse: ") + (a.isEmpty() ? T.t("192.168.0.10:35000 (default)", "192.168.0.10:35000 (Standard)") : a));
        else adapterText.setText(a.isEmpty() ? T.t("No adapter chosen yet", "Noch kein Adapter gewählt") : T.t("Chosen: ", "Gewählt: ") + p.getString(Prefs.NAME, "") + " (" + a + ")");
        boolean canDraw = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
        overlayPermBtn.setVisibility(canDraw ? View.GONE : View.VISIBLE);
        String st = !Updater.installStatus.isEmpty() ? Updater.installStatus : updateState;
        updateText.setText(T.t("Installed version: ", "Installierte Version: ") + Updater.installed(this) + (st.isEmpty() ? "" : "\n" + st));
        accessText.setText(StartService.isEnabled(this)
                ? T.t("✓ On – the overlay starts by itself after every boot.", "✓ Eingeschaltet – das Overlay startet nach jedem Hochfahren von selbst.")
                : T.t("Some radios block the normal autostart. For those, turn on the service \"OBD PiP Autostart\" in Settings → Accessibility. Android starts it by itself at every boot.", "Manche Radios blockieren den normalen Autostart. Schalte dafür unter Einstellungen → Bedienungshilfen den Dienst „OBD PiP Autostart“ ein. Android startet ihn bei jedem Hochfahren selbst."));
    }

    private void save() {
        p.edit().putInt(Prefs.WARN, warn)
                .putInt(Prefs.SIZE_LEVEL, sizeLevel)
                .putInt(Prefs.TRANSP, transp)
                .putInt(Prefs.SIZE, Math.max(0, Math.min(2, sizeLevel - 3)))   // for older app versions
                .putBoolean(Prefs.BEEP, beepRow.isOn())
                .putBoolean(Prefs.AUTOSTART, autostartRow.isOn())
                .putBoolean(Prefs.DEMO, demoRow.isOn())
                .putBoolean(Prefs.AUTO_UPDATE, updateAutoRow.isOn())
                .apply();
    }

    // ---------- Berechtigungen ----------

    private void requestRuntimePermissions() {
        List<String> need = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 31) {
            need.add(Manifest.permission.BLUETOOTH_CONNECT);
            need.add(Manifest.permission.BLUETOOTH_SCAN);
        } else if (Build.VERSION.SDK_INT >= 23) {
            need.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        if (Build.VERSION.SDK_INT >= 33) need.add(Manifest.permission.POST_NOTIFICATIONS);
        List<String> missing = new ArrayList<>();
        for (String s : need) if (checkSelfPermission(s) != PackageManager.PERMISSION_GRANTED) missing.add(s);
        if (!missing.isEmpty()) requestPermissions(missing.toArray(new String[0]), 1);
    }

    private void requestOverlayPermission() {
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            Toast.makeText(this, T.t("Please allow \"Display over other apps\" in the Android settings under Apps → OBD PiP", "Bitte in den Android-Einstellungen unter Apps → OBD PiP „Über anderen Apps einblenden“ erlauben"), Toast.LENGTH_LONG).show();
        }
    }

    private void startOverlay() {
        save();
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            requestOverlayPermission();
            return;
        }
        p.edit().putBoolean(Prefs.USER_STOPPED, false).apply();
        stopService(new Intent(this, OverlayService.class));
        h.postDelayed(() -> OverlayService.start(this), 300);
    }

    // ---------- Adapter-Auswahl ----------

    private void chooseAdapter() {
        String t = p.getString(Prefs.TRANSPORT, "classic");
        if ("wifi".equals(t)) { chooseWifi(); return; }
        BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
        if (ba == null) { toast(T.t("This device has no Bluetooth", "Dieses Gerät hat kein Bluetooth")); return; }
        if (!ba.isEnabled()) { toast(T.t("Please turn on Bluetooth first", "Bitte zuerst Bluetooth einschalten")); return; }
        try {
            if ("ble".equals(t)) chooseBle(ba); else chooseClassic(ba);
        } catch (SecurityException e) {
            toast(T.t("Bluetooth permission missing – please allow it", "Bluetooth-Berechtigung fehlt – bitte erlauben"));
            requestRuntimePermissions();
        }
    }

    private void chooseClassic(BluetoothAdapter ba) {
        Set<BluetoothDevice> bonded = ba.getBondedDevices();
        final List<BluetoothDevice> list = new ArrayList<>(bonded);
        if (list.isEmpty()) {
            toast(T.t("No paired devices. Pair the adapter in the Bluetooth settings first (PIN usually 1234 or 0000).", "Keine gekoppelten Geräte. Adapter zuerst in den Bluetooth-Einstellungen koppeln (PIN meist 1234 oder 0000)."));
            return;
        }
        String[] names = new String[list.size()];
        for (int i = 0; i < list.size(); i++) names[i] = name(list.get(i)) + "\n" + list.get(i).getAddress();
        new AlertDialog.Builder(this).setTitle(T.t("Choose paired adapter", "Gekoppelten Adapter wählen"))
                .setItems(names, (d, i) -> select(list.get(i)))
                .setNegativeButton(T.t("Cancel", "Abbrechen"), null).show();
    }

    private void chooseBle(BluetoothAdapter ba) {
        final BluetoothLeScanner sc = ba.getBluetoothLeScanner();
        if (sc == null) { toast(T.t("Bluetooth LE not available", "Bluetooth LE nicht verfügbar")); return; }
        final Map<String, BluetoothDevice> found = new LinkedHashMap<>();
        final ArrayAdapter<String> items = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>());
        final ScanCallback cb = new ScanCallback() {
            @Override public void onScanResult(int type, ScanResult r) {
                BluetoothDevice d = r.getDevice();
                if (found.containsKey(d.getAddress())) return;
                found.put(d.getAddress(), d);
                items.add(name(d) + "\n" + d.getAddress());
            }
        };
        final AlertDialog dlg = new AlertDialog.Builder(this).setTitle(T.t("Searching for BLE adapters … (ignition on)", "Suche BLE-Adapter … (Zündung an)"))
                .setAdapter(items, (d, i) -> select(new ArrayList<>(found.values()).get(i)))
                .setNegativeButton(T.t("Cancel", "Abbrechen"), null).create();
        dlg.setOnDismissListener(d -> { try { sc.stopScan(cb); } catch (Exception ignored) { } });
        sc.startScan(cb);
        h.postDelayed(() -> { try { sc.stopScan(cb); } catch (Exception ignored) { } }, 15000);
        dlg.show();
    }

    private void chooseWifi() {
        final EditText e = new EditText(this);
        e.setText(p.getString(Prefs.ADDRESS, "").isEmpty() ? "192.168.0.10:35000" : p.getString(Prefs.ADDRESS, ""));
        new AlertDialog.Builder(this).setTitle(T.t("IP:port of the Wi-Fi adapter", "IP:Port des WLAN-Adapters"))
                .setMessage(T.t("Connect the radio to the adapter's Wi-Fi first.", "Radio zuerst mit dem WLAN des Adapters verbinden."))
                .setView(e)
                .setPositiveButton("OK", (d, i) -> {
                    p.edit().putString(Prefs.ADDRESS, e.getText().toString().trim()).putString(Prefs.NAME, "WLAN-Adapter").apply();
                    refresh();
                })
                .setNegativeButton(T.t("Cancel", "Abbrechen"), null).show();
    }

    private String name(BluetoothDevice d) {
        String n = null;
        try { n = d.getName(); } catch (SecurityException ignored) { }
        return n == null || n.isEmpty() ? T.t("(no name)", "(ohne Namen)") : n;
    }

    private void select(BluetoothDevice d) {
        p.edit().putString(Prefs.ADDRESS, d.getAddress()).putString(Prefs.NAME, name(d)).apply();
        refresh();
        toast(T.t("Saved. Now press \"Start / restart overlay\".", "Gespeichert. Jetzt „Overlay starten / neu starten“ drücken."));
    }

    // ---------- Update ----------

    private void checkUpdate() {
        updateState = T.t("Checking for updates …", "Suche nach Updates …");
        Updater.installStatus = "";
        new Thread(() -> {
            try {
                Updater.Release r = Updater.latest();
                p.edit().putLong(Prefs.LAST_CHECK, System.currentTimeMillis()).apply();
                boolean newer = Updater.compare(r.version, Updater.installed(this)) > 0;
                available = newer ? r : null;
                updateState = newer ? T.t("New version ", "Neue Version ") + r.version + T.t(" available", " verfügbar") : T.t("You have the latest version", "Du hast die neueste Version");
                runOnUiThread(() -> {
                    installBtn.setText(T.t("Install update ", "Update auf ") + r.version + T.t("", " installieren"));
                    installBtn.setVisibility(newer ? View.VISIBLE : View.GONE);
                    notesText.setText(newer && !r.notes.isEmpty() ? T.t("Changes in ", "Änderungen in ") + r.version + ":\n" + r.notes : "");
                    notesText.setVisibility(newer && !r.notes.isEmpty() ? View.VISIBLE : View.GONE);
                });
            } catch (Exception e) {
                updateState = T.t("Update check failed: ", "Update-Suche fehlgeschlagen: ") + e.getMessage() + T.t(" (connected to the internet?)", " (Internet verbunden?)");
            }
        }, "update-check").start();
    }

    private void installUpdate() {
        Updater.Release r = available;
        if (r == null) return;
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            toast(T.t("Please turn on \"Allow from this source\", then tap update again.", "Bitte „Apps aus dieser Quelle zulassen“ einschalten und danach nochmal auf Update tippen."));
            try { startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))); }
            catch (Exception ignored) { }
            return;
        }
        installBtn.setEnabled(false);
        Updater.installStatus = T.t("Downloading …", "Lade herunter …");
        new Thread(() -> {
            try { Updater.install(this, r); }
            catch (Exception e) { Updater.installStatus = T.t("Update failed: ", "Update fehlgeschlagen: ") + e.getMessage(); }
            runOnUiThread(() -> installBtn.setEnabled(true));
        }, "update-install").start();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
