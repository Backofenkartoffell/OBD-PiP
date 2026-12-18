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
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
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
    private RadioGroup transportGroup;
    private int sizeLevel, transp;
    private TextView sizeText, transpText;
    private int warn = 105;
    private ScrollView sv;
    private boolean skipSave;
    private TextView warnText;
    private CheckBox autostartBox, beepBox, demoBox;
    private Button overlayPermBtn;
    private TextView accessText;
    private LinearLayout valuesBox;
    private TextView updateText, notesText;
    private CheckBox updateAuto;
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
        sv = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(16), dp(20), dp(24));
        sv.addView(root);
        setContentView(sv);

        statusText = text("", 15);
        statusText.setPadding(dp(12), dp(10), dp(12), dp(10));
        statusText.setBackgroundColor(0xFF2A2D31);

        text("Language / Sprache:", 14);
        RadioGroup langGroup = new RadioGroup(this);
        langGroup.setOrientation(LinearLayout.HORIZONTAL);
        String[] langs = {"English", "Deutsch"};
        for (int i = 0; i < 2; i++) {
            RadioButton rb = ring(new RadioButton(this));
            rb.setId(600 + i);
            rb.setText(langs[i]);
            langGroup.addView(rb);
        }
        langGroup.check(T.de ? 601 : 600);
        langGroup.setOnCheckedChangeListener((g, id) -> setLanguage(id == 601));
        root.addView(langGroup);

        header(T.t("1. OBD adapter", "1. OBD-Adapter"));
        transportGroup = new RadioGroup(this);
        String[] labels = {T.t("Bluetooth (classic, e.g. OBDLink, ELM327)", "Bluetooth (klassisch, z. B. OBDLink, ELM327)"), T.t("Bluetooth LE (e.g. Veepeak BLE, vLinker)", "Bluetooth LE (z. B. Veepeak BLE, vLinker)"), T.t("Wi-Fi adapter", "WLAN-Adapter")};
        for (int i = 0; i < 3; i++) {
            RadioButton rb = ring(new RadioButton(this));
            rb.setId(100 + i);
            rb.setText(labels[i]);
            transportGroup.addView(rb);
        }
        int ti = java.util.Arrays.asList(TRANSPORTS).indexOf(p.getString(Prefs.TRANSPORT, "classic"));
        transportGroup.check(100 + Math.max(0, ti));
        transportGroup.setOnCheckedChangeListener((g, id) -> {
            p.edit().putString(Prefs.TRANSPORT, TRANSPORTS[id - 100]).putString(Prefs.ADDRESS, "").putString(Prefs.NAME, "").apply();
            refresh();
        });
        root.addView(transportGroup);
        adapterText = text("", 14);
        button(T.t("Choose adapter", "Adapter auswählen"), v -> chooseAdapter());

        header(T.t("2. Display", "2. Anzeige"));
        text(T.t("Temperature unit:", "Temperatureinheit:"), 14);
        RadioGroup unitGroup = new RadioGroup(this);
        unitGroup.setOrientation(LinearLayout.HORIZONTAL);
        String[] units = {T.t("Celsius (°C)", "Celsius (°C)"), T.t("Fahrenheit (°F)", "Fahrenheit (°F)")};
        for (int i = 0; i < 2; i++) {
            RadioButton rb = ring(new RadioButton(this));
            rb.setId(610 + i);
            rb.setText(units[i]);
            unitGroup.addView(rb);
        }
        unitGroup.check(T.fahrenheit ? 611 : 610);
        unitGroup.setOnCheckedChangeListener((g, id) -> {
            if ((id == 611) == T.fahrenheit) return;
            save();
            T.fahrenheit = id == 611;
            p.edit().putString(Prefs.UNIT, T.fahrenheit ? "f" : "c").apply();
            reopen();   // redraw all texts in the new unit
        });
        root.addView(unitGroup);
        text(T.t("Warning (red + beep) from:", "Warnung (rot + Warnton) ab:"), 14);
        warn = p.getInt(Prefs.WARN, 105);
        LinearLayout warnRow = new LinearLayout(this);
        warnRow.setOrientation(LinearLayout.HORIZONTAL);
        warnRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        warnRow.addView(stepButton("−", -1));
        warnText = new TextView(this);
        warnText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        warnText.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        warnText.setPadding(dp(20), 0, dp(20), 0);
        warnText.setText(T.temp(warn));
        warnRow.addView(warnText);
        warnRow.addView(stepButton("+", 1));
        root.addView(warnRow);
        text(T.t("Size:", "Größe:"), 14);
        sizeLevel = Prefs.sizeLevel(p);
        LinearLayout sizeRow = new LinearLayout(this);
        sizeRow.setOrientation(LinearLayout.HORIZONTAL);
        sizeRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        sizeRow.addView(sizeButton("−", -1));
        sizeText = new TextView(this);
        sizeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        sizeText.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        sizeText.setGravity(android.view.Gravity.CENTER);
        sizeText.setMinWidth(dp(150));
        sizeText.setText(sizeName(sizeLevel));
        sizeRow.addView(sizeText);
        sizeRow.addView(sizeButton("+", 1));
        root.addView(sizeRow);
        text(T.t("Background transparency:", "Transparenz des Hintergrunds:"), 14);
        transp = Prefs.transp(p);
        LinearLayout transpRow = new LinearLayout(this);
        transpRow.setOrientation(LinearLayout.HORIZONTAL);
        transpRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        transpRow.addView(transpButton("−", -1));
        transpText = new TextView(this);
        transpText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        transpText.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        transpText.setGravity(android.view.Gravity.CENTER);
        transpText.setMinWidth(dp(150));
        transpText.setText(transpName(transp));
        transpRow.addView(transpText);
        transpRow.addView(transpButton("+", 1));
        root.addView(transpRow);
        text(T.t("Text size (only the text, independent of the size above):", "Textgröße (nur die Schrift, unabhängig von der Größe oben):"), 14);
        RadioGroup textGroup = new RadioGroup(this);
        textGroup.setOrientation(RadioGroup.HORIZONTAL);
        String[] texts = {T.t("Small", "Klein"), "Normal", T.t("Large", "Groß"), T.t("Extra large", "Sehr groß")};
        for (int i = 0; i < 4; i++) {
            RadioButton rb = ring(new RadioButton(this));
            rb.setId(500 + i);
            rb.setText(texts[i]);
            textGroup.addView(rb);
        }
        textGroup.check(500 + p.getInt(Prefs.TEXT, 1));
        textGroup.setOnCheckedChangeListener((g, id) -> p.edit().putInt(Prefs.TEXT, id - 500).apply());
        root.addView(textGroup);
        text("Design:", 14);
        RadioGroup styleGroup = new RadioGroup(this);
        styleGroup.setOrientation(RadioGroup.HORIZONTAL);
        String[] styles = {T.t("Standard (numbers)", "Standard (Zahlen)"), T.t("Gauges", "Rundinstrumente (Gauge)")};
        for (int i = 0; i < 2; i++) {
            RadioButton rb = ring(new RadioButton(this));
            rb.setId(400 + i);
            rb.setText(styles[i]);
            styleGroup.addView(rb);
        }
        styleGroup.check(400 + p.getInt(Prefs.STYLE, 0));
        styleGroup.setOnCheckedChangeListener((g, id) -> p.edit().putInt(Prefs.STYLE, id - 400).apply());
        root.addView(styleGroup);
        text(T.t("Layout:", "Anordnung:"), 14);
        RadioGroup layoutGroup = new RadioGroup(this);
        String[] layouts = {T.t("Classic (coolant large, the rest small below)", "Klassisch (Kühlmittel groß, Rest klein darunter)"), T.t("Side by side (all values the same size)", "Nebeneinander (alle Werte gleich groß)"), T.t("Stacked (all values the same size)", "Untereinander (alle Werte gleich groß)")};
        for (int i = 0; i < 3; i++) {
            RadioButton rb = ring(new RadioButton(this));
            rb.setId(300 + i);
            rb.setText(layouts[i]);
            layoutGroup.addView(rb);
        }
        layoutGroup.check(300 + p.getInt(Prefs.LAYOUT, 0));
        layoutGroup.setOnCheckedChangeListener((g, id) -> p.edit().putInt(Prefs.LAYOUT, id - 300).apply());
        root.addView(layoutGroup);
        text(T.t("Position (fixed positions need no touch screen):", "Position (feste Positionen brauchen keinen Touchscreen):"), 14);
        String[] vPos = {T.t("Free (drag)", "Frei (ziehen)"), T.t("Top", "Oben"), T.t("Middle", "Mitte"), T.t("Bottom", "Unten")};
        RadioGroup vGroup = radioRow(vPos, 700, p.getInt(Prefs.POS_V, 0));
        String[] hPos = {T.t("Left", "Links"), T.t("Centre", "Mitte"), T.t("Right", "Rechts")};
        RadioGroup hGroup = radioRow(hPos, 710, p.getInt(Prefs.POS_H, 0));
        setGroupEnabled(hGroup, p.getInt(Prefs.POS_V, 0) != 0);
        vGroup.setOnCheckedChangeListener((g, id) -> {
            p.edit().putInt(Prefs.POS_V, id - 700).apply();
            setGroupEnabled(hGroup, id != 700);
        });
        hGroup.setOnCheckedChangeListener((g, id) -> p.edit().putInt(Prefs.POS_H, id - 710).apply());
        text(T.t("Values and order (tick = show, arrows = move):", "Werte und Reihenfolge (Haken = anzeigen, Pfeile = verschieben):"), 14);
        valuesBox = new LinearLayout(this);
        valuesBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(valuesBox);
        renderValues();
        text(T.t("Fault memory: shows the number of emission-related faults stored in the engine control unit (OBD). \"MIL\" = check engine light on. Faults of other control units (airbag, ABS …) and all details still need a full diagnostic app.", "Fehlerspeicher: zeigt die Anzahl der abgasrelevanten Fehler im Motorsteuergerät (OBD). „MKL“ = Motorkontrollleuchte an. Fehler anderer Steuergeräte (Airbag, ABS …) und alle Details liest du weiter mit BimmerLink."), 13);
        text(T.t("If your engine does not provide a value, the overlay shows \"n/a\".", "Liefert dein Motor einen Wert nicht, zeigt das Overlay dafür „n. v.“."), 13);
        beepBox = check(T.t("Beep when the limit is exceeded", "Warnton bei Überschreitung"), p.getBoolean(Prefs.BEEP, true));
        autostartBox = check(T.t("Start automatically when the radio boots", "Beim Hochfahren des Radios automatisch starten"), p.getBoolean(Prefs.AUTOSTART, true));
        demoBox = check(T.t("Demo mode (test without a car)", "Demo-Modus (ohne Auto testen)"), p.getBoolean(Prefs.DEMO, false));

        header(T.t("3. Start", "3. Starten"));
        overlayPermBtn = button(T.t("Grant \"Display over other apps\" permission", "Berechtigung „Über anderen Apps einblenden“ erteilen"), v -> requestOverlayPermission());
        button(T.t("Start / restart overlay", "Overlay starten / neu starten"), v -> startOverlay());
        button(T.t("Stop overlay", "Overlay beenden"), v -> { save(); p.edit().putBoolean(Prefs.USER_STOPPED, true).apply(); stopService(new Intent(this, OverlayService.class)); });

        header(T.t("4. Reliable autostart", "4. Zuverlässiger Autostart"));
        accessText = text("", 14);
        button(T.t("Turn on accessibility service \"OBD PiP Autostart\"", "Bedienungshilfe „OBD PiP Autostart“ einschalten"), v -> {
            try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
            catch (Exception e) { toast(T.t("Please turn it on in Settings under Accessibility", "Bitte in den Einstellungen unter Bedienungshilfen einschalten")); }
        });

        header("5. Update");
        updateText = text("", 14);
        updateAuto = check(T.t("Check for updates automatically once a day", "Einmal am Tag automatisch nach Updates suchen"), p.getBoolean(Prefs.AUTO_UPDATE, true));
        button(T.t("Check for updates", "Nach Updates suchen"), v -> checkUpdate());
        installBtn = button(T.t("Install update", "Update installieren"), v -> installUpdate());
        installBtn.setVisibility(View.GONE);
        notesText = text("", 13);
        notesText.setVisibility(View.GONE);

        header(T.t("6. Backup", "6. Sicherung"));
        text(T.t("Saves all settings (adapter, display, values, order …) to a file, e.g. before a reset of the radio.",
                "Speichert alle Einstellungen (Adapter, Anzeige, Werte, Reihenfolge …) in einer Datei, z. B. vor einem Zurücksetzen des Radios."), 13);
        button(T.t("Save settings to a file", "Einstellungen in Datei sichern"), v -> backupSave());
        button(T.t("Restore settings from a file", "Einstellungen aus Datei wiederherstellen"), v -> backupLoad());

        header(T.t("How to use", "Bedienung"));
        text(T.t("• Move the overlay: press and drag\n", "• Overlay verschieben: gedrückt halten und ziehen\n")
                + T.t("• Tap: pause – frees the adapter, e.g. for BimmerLink. Tap again: resume\n", "• Kurz antippen: Pause – der Adapter wird freigegeben, z. B. für BimmerLink. Nochmal antippen: weiter\n")
                + T.t("• Long press: open these settings\n", "• Lange drücken: diese Einstellungen öffnen\n")
                + T.t("• Colours: blue < " + T.temp(70) + ", green normal, orange close to the warning limit, red from the warning limit", "• Farben: blau < " + T.temp(70) + ", grün normal, orange kurz vor der Warnschwelle, rot ab Warnschwelle"), 14);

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
        reopen();
    }

    /**
     * Opens this screen anew from the saved settings. Not recreate(): that would put back the old
     * state of the radio buttons, and their listeners would write the old values over the new ones.
     */
    private void reopen() {
        skipSave = true;
        finish();
        overridePendingTransition(0, 0);
        startActivity(new Intent(this, MainActivity.class));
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

    /** Bright frame around the control that the knob is on; invisible when using touch. */
    private <V extends View> V ring(V v) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0x22FF9F0A);
        g.setStroke(dp(3), 0xFFFF9F0A);
        g.setCornerRadius(dp(8));
        android.graphics.drawable.StateListDrawable st = new android.graphics.drawable.StateListDrawable();
        st.addState(new int[]{android.R.attr.state_focused}, g);
        st.addState(new int[]{}, new android.graphics.drawable.ColorDrawable(0));
        v.setForeground(st);
        return v;
    }

    /**
     * Turning the knob (or pressing up/down/left/right) walks through all controls one after
     * another, top to bottom, so every option is reachable without touch. Pressing the knob
     * (OK / Enter) clicks, Back leaves the screen.
     */
    @Override public boolean dispatchKeyEvent(android.view.KeyEvent e) {
        int k = e.getKeyCode();
        int dir = 0;
        if (k == android.view.KeyEvent.KEYCODE_DPAD_DOWN || k == android.view.KeyEvent.KEYCODE_DPAD_RIGHT) dir = View.FOCUS_FORWARD;
        else if (k == android.view.KeyEvent.KEYCODE_DPAD_UP || k == android.view.KeyEvent.KEYCODE_DPAD_LEFT) dir = View.FOCUS_BACKWARD;
        if (dir == 0) return super.dispatchKeyEvent(e);
        if (e.getAction() == android.view.KeyEvent.ACTION_DOWN) {
            View cur = getCurrentFocus();
            View next = cur == null ? null : cur.focusSearch(dir);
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

    /** A horizontal row of radio buttons with ids base, base+1, … */
    private RadioGroup radioRow(String[] labels, int base, int checked) {
        RadioGroup g = new RadioGroup(this);
        g.setOrientation(RadioGroup.HORIZONTAL);
        for (int i = 0; i < labels.length; i++) {
            RadioButton rb = ring(new RadioButton(this));
            rb.setId(base + i);
            rb.setText(labels[i]);
            g.addView(rb);
        }
        g.check(base + Math.max(0, Math.min(labels.length - 1, checked)));
        root.addView(g);
        return g;
    }

    private static void setGroupEnabled(RadioGroup g, boolean on) {
        for (int i = 0; i < g.getChildCount(); i++) g.getChildAt(i).setEnabled(on);
    }

    private static String sizeName(int level) {
        String[][] n = {{"Tiny", "Winzig"}, {"Extra small", "Sehr klein"}, {"Smaller", "Kleiner"}, {"Small", "Klein"},
                {"Medium", "Mittel"}, {"Large", "Groß"}, {"Extra large", "Sehr groß"}};
        return T.t(n[level][0], n[level][1]);
    }

    private static String transpName(int step) {
        return step == 0 ? T.t("0 % (solid)", "0 % (deckend)")
                : step == Prefs.TRANSP_STEPS - 1 ? T.t("100 % (no background)", "100 % (kein Hintergrund)")
                : (step * 20) + " %";
    }

    private Button transpButton(String label, int step) {
        Button b = ring(new Button(this));
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        b.setOnClickListener(v -> {
            transp = Math.max(0, Math.min(Prefs.TRANSP_STEPS - 1, transp + step));
            transpText.setText(transpName(transp));
            save();
        });
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(72), dp(56)));
        return b;
    }

    private Button sizeButton(String label, int step) {
        Button b = ring(new Button(this));
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        b.setOnClickListener(v -> {
            sizeLevel = Math.max(0, Math.min(Prefs.SIZE_SCALE.length - 1, sizeLevel + step));
            sizeText.setText(sizeName(sizeLevel));
            save();
        });
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(72), dp(56)));
        return b;
    }

    private Button stepButton(String label, int step) {
        Button b = ring(new Button(this));
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        b.setOnClickListener(v -> {
            warn = Math.max(70, Math.min(130, warn + step));
            warnText.setText(T.temp(warn));
            save();
        });
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(72), dp(56)));
        return b;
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
        reopen();
    }

    // ---------- UI-Helfer ----------

    private TextView text(String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setPadding(0, dp(4), 0, dp(4));
        root.addView(t);
        return t;
    }

    private void header(String s) {
        TextView t = text(s, 18);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(18), 0, dp(4));
    }

    private Button button(String s, View.OnClickListener l) {
        Button b = ring(new Button(this));
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        root.addView(b);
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
            default: return new String[]{T.t("Engine fault memory (count)", "Fehlerspeicher Motor (Anzahl)"), Prefs.SHOW_DTC};
        }
    }

    /** Liste der Werte: an/aus und Reihenfolge mit ▲/▼. */
    private void renderValues() {
        valuesBox.removeAllViews();
        List<String> order = Prefs.order(p);
        for (int i = 0; i < order.size(); i++) {
            final int idx = i;
            String[] v = value(order.get(i));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            View name;
            if (v[1] == null) {
                TextView t = new TextView(this);
                t.setText((i + 1) + ". " + v[0]);
                t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                t.setPadding(dp(8), 0, 0, 0);
                name = t;
            } else {
                CheckBox c = ring(new CheckBox(this));
                c.setText((i + 1) + ". " + v[0]);
                c.setChecked(p.getBoolean(v[1], false));
                final String key = v[1];
                c.setOnCheckedChangeListener((x, y) -> p.edit().putBoolean(key, y).apply());
                name = c;
            }
            row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(arrow("▲", i > 0, () -> move(idx, -1)));
            row.addView(arrow("▼", i < order.size() - 1, () -> move(idx, 1)));
            valuesBox.addView(row, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));
        }
    }

    private Button arrow(String s, boolean enabled, Runnable r) {
        Button b = ring(new Button(this));
        b.setText(s);
        b.setEnabled(enabled);
        b.setOnClickListener(v -> r.run());
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(56), dp(48)));
        return b;
    }

    private void move(int i, int d) {
        List<String> order = Prefs.order(p);
        java.util.Collections.swap(order, i, i + d);
        p.edit().putString(Prefs.ORDER, android.text.TextUtils.join(",", order)).apply();
        renderValues();
    }

    private CheckBox check(String s, boolean v) {
        CheckBox c = ring(new CheckBox(this));
        c.setText(s);
        c.setChecked(v);
        c.setOnCheckedChangeListener((x, y) -> save());
        root.addView(c);
        return c;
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
                .putBoolean(Prefs.BEEP, beepBox.isChecked())
                .putBoolean(Prefs.AUTOSTART, autostartBox.isChecked())
                .putBoolean(Prefs.DEMO, demoBox.isChecked())
                .putBoolean(Prefs.AUTO_UPDATE, updateAuto.isChecked())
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
        String t = TRANSPORTS[transportGroup.getCheckedRadioButtonId() - 100];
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
