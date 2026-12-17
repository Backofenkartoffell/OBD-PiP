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
    private RadioGroup transportGroup, sizeGroup;
    private EditText warnEdit;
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
        ScrollView sv = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(16), dp(20), dp(24));
        sv.addView(root);
        setContentView(sv);

        statusText = text("", 15);
        statusText.setPadding(dp(12), dp(10), dp(12), dp(10));
        statusText.setBackgroundColor(0xFFEFEFEF);

        header("1. OBD adapter");
        transportGroup = new RadioGroup(this);
        String[] labels = {"Bluetooth (classic, e.g. OBDLink, ELM327)", "Bluetooth LE (e.g. Veepeak BLE, vLinker)", "Wi-Fi adapter"};
        for (int i = 0; i < 3; i++) {
            RadioButton rb = new RadioButton(this);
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
        button("Choose adapter", v -> chooseAdapter());

        header("2. Display");
        text("Warning (red + beep) from °C:", 14);
        warnEdit = new EditText(this);
        warnEdit.setInputType(InputType.TYPE_CLASS_NUMBER);
        warnEdit.setText(String.valueOf(p.getInt(Prefs.WARN, 105)));
        root.addView(warnEdit);
        text("Size:", 14);
        sizeGroup = new RadioGroup(this);
        sizeGroup.setOrientation(RadioGroup.HORIZONTAL);
        String[] sizes = {"Small", "Medium", "Large"};
        for (int i = 0; i < 3; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(200 + i);
            rb.setText(sizes[i]);
            sizeGroup.addView(rb);
        }
        sizeGroup.check(200 + p.getInt(Prefs.SIZE, 1));
        sizeGroup.setOnCheckedChangeListener((g, id) -> p.edit().putInt(Prefs.SIZE, id - 200).apply());
        root.addView(sizeGroup);
        text("Text size (only the text, independent of the size above):", 14);
        RadioGroup textGroup = new RadioGroup(this);
        textGroup.setOrientation(RadioGroup.HORIZONTAL);
        String[] texts = {"Small", "Normal", "Large", "Extra large"};
        for (int i = 0; i < 4; i++) {
            RadioButton rb = new RadioButton(this);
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
        String[] styles = {"Standard (numbers)", "Gauges"};
        for (int i = 0; i < 2; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(400 + i);
            rb.setText(styles[i]);
            styleGroup.addView(rb);
        }
        styleGroup.check(400 + p.getInt(Prefs.STYLE, 0));
        styleGroup.setOnCheckedChangeListener((g, id) -> p.edit().putInt(Prefs.STYLE, id - 400).apply());
        root.addView(styleGroup);
        text("Layout:", 14);
        RadioGroup layoutGroup = new RadioGroup(this);
        String[] layouts = {"Classic (coolant large, the rest small below)", "Side by side (all values the same size)", "Stacked (all values the same size)"};
        for (int i = 0; i < 3; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(300 + i);
            rb.setText(layouts[i]);
            layoutGroup.addView(rb);
        }
        layoutGroup.check(300 + p.getInt(Prefs.LAYOUT, 0));
        layoutGroup.setOnCheckedChangeListener((g, id) -> p.edit().putInt(Prefs.LAYOUT, id - 300).apply());
        root.addView(layoutGroup);
        text("Values and order (tick = show, arrows = move):", 14);
        valuesBox = new LinearLayout(this);
        valuesBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(valuesBox);
        renderValues();
        text("Fault memory: shows the number of emission-related faults stored in the engine control unit (OBD). \"MIL\" = check engine light on. Faults of other control units (airbag, ABS …) and all details still need a full diagnostic app.", 13);
        text("If your engine does not provide a value, the overlay shows \"n/a\".", 13);
        beepBox = check("Beep when the limit is exceeded", p.getBoolean(Prefs.BEEP, true));
        autostartBox = check("Start automatically when the radio boots", p.getBoolean(Prefs.AUTOSTART, true));
        demoBox = check("Demo mode (test without a car)", p.getBoolean(Prefs.DEMO, false));

        header("3. Start");
        overlayPermBtn = button("Grant \"Display over other apps\" permission", v -> requestOverlayPermission());
        button("Start / restart overlay", v -> startOverlay());
        button("Overlay beenden", v -> { save(); p.edit().putBoolean(Prefs.USER_STOPPED, true).apply(); stopService(new Intent(this, OverlayService.class)); });

        header("4. Reliable autostart");
        accessText = text("", 14);
        button("Turn on accessibility service \"OBD PiP Autostart\"", v -> {
            try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
            catch (Exception e) { toast("Please turn it on in Settings under Accessibility"); }
        });

        header("5. Update");
        updateText = text("", 14);
        updateAuto = check("Check for updates automatically once a day", p.getBoolean(Prefs.AUTO_UPDATE, true));
        button("Check for updates", v -> checkUpdate());
        installBtn = button("Install update", v -> installUpdate());
        installBtn.setVisibility(View.GONE);
        notesText = text("", 13);
        notesText.setVisibility(View.GONE);

        header("How to use");
        text("• Move the overlay: press and drag\n"
                + "• Tap: pause – frees the adapter, e.g. for BimmerLink. Tap again: resume\n"
                + "• Long press: open these settings\n"
                + "• Colours: blue < 70 °C, green normal, orange close to the warning limit, red from the warning limit", 14);

        requestRuntimePermissions();
    }

    @Override protected void onResume() {
        super.onResume();
        h.post(tick);
        if (p.getBoolean(Prefs.AUTO_UPDATE, true) && System.currentTimeMillis() - p.getLong(Prefs.LAST_CHECK, 0) > 24 * 3600_000L)
            checkUpdate();
    }
    @Override protected void onPause() { super.onPause(); h.removeCallbacks(tick); save(); }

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
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        root.addView(b);
        return b;
    }

    private static final java.util.Map<String, String[]> VALUES = new java.util.HashMap<>();
    static {
        VALUES.put("cool", new String[]{"Coolant temperature (always on)", null});
        VALUES.put("volt", new String[]{"Battery voltage (V)", Prefs.SHOW_VOLT});
        VALUES.put("boost", new String[]{"Boost (bar)", Prefs.SHOW_BOOST});
        VALUES.put("iat", new String[]{"Intake air temperature (°C)", Prefs.SHOW_IAT});
        VALUES.put("rpm", new String[]{"RPM", Prefs.SHOW_RPM});
        VALUES.put("dtc", new String[]{"Engine fault memory (count)", Prefs.SHOW_DTC});
    }

    /** Liste der Werte: an/aus und Reihenfolge mit ▲/▼. */
    private void renderValues() {
        valuesBox.removeAllViews();
        List<String> order = Prefs.order(p);
        for (int i = 0; i < order.size(); i++) {
            final int idx = i;
            String[] v = VALUES.get(order.get(i));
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
                CheckBox c = new CheckBox(this);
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
        Button b = new Button(this);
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
        CheckBox c = new CheckBox(this);
        c.setText(s);
        c.setChecked(v);
        c.setOnCheckedChangeListener((x, y) -> save());
        root.addView(c);
        return c;
    }

    private void refresh() {
        statusText.setText((OverlayService.running ? "● Running: " : "○ ") + OverlayService.status);
        String t = p.getString(Prefs.TRANSPORT, "classic");
        String a = p.getString(Prefs.ADDRESS, "");
        if ("wifi".equals(t)) adapterText.setText("Address: " + (a.isEmpty() ? "192.168.0.10:35000 (default)" : a));
        else adapterText.setText(a.isEmpty() ? "No adapter chosen yet" : "Chosen: " + p.getString(Prefs.NAME, "") + " (" + a + ")");
        boolean canDraw = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
        overlayPermBtn.setVisibility(canDraw ? View.GONE : View.VISIBLE);
        String st = !Updater.installStatus.isEmpty() ? Updater.installStatus : updateState;
        updateText.setText("Installed version: " + Updater.installed(this) + (st.isEmpty() ? "" : "\n" + st));
        accessText.setText(StartService.isEnabled(this)
                ? "✓ On – the overlay starts by itself after every boot."
                : "Some radios block the normal autostart. For those, turn on the service \"OBD PiP Autostart\" in Settings → Accessibility. Android starts it by itself at every boot.");
    }

    private void save() {
        int warn = 105;
        try { warn = Integer.parseInt(warnEdit.getText().toString().trim()); } catch (NumberFormatException ignored) { }
        p.edit().putInt(Prefs.WARN, warn)
                .putInt(Prefs.SIZE, sizeGroup.getCheckedRadioButtonId() - 200)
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
            Toast.makeText(this, "Please allow \"Display over other apps\" in the Android settings under Apps → OBD PiP", Toast.LENGTH_LONG).show();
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
        if (ba == null) { toast("This device has no Bluetooth"); return; }
        if (!ba.isEnabled()) { toast("Please turn on Bluetooth first"); return; }
        try {
            if ("ble".equals(t)) chooseBle(ba); else chooseClassic(ba);
        } catch (SecurityException e) {
            toast("Bluetooth permission missing – please allow it");
            requestRuntimePermissions();
        }
    }

    private void chooseClassic(BluetoothAdapter ba) {
        Set<BluetoothDevice> bonded = ba.getBondedDevices();
        final List<BluetoothDevice> list = new ArrayList<>(bonded);
        if (list.isEmpty()) {
            toast("No paired devices. Pair the adapter in the Bluetooth settings first (PIN usually 1234 or 0000).");
            return;
        }
        String[] names = new String[list.size()];
        for (int i = 0; i < list.size(); i++) names[i] = name(list.get(i)) + "\n" + list.get(i).getAddress();
        new AlertDialog.Builder(this).setTitle("Choose paired adapter")
                .setItems(names, (d, i) -> select(list.get(i)))
                .setNegativeButton("Cancel", null).show();
    }

    private void chooseBle(BluetoothAdapter ba) {
        final BluetoothLeScanner sc = ba.getBluetoothLeScanner();
        if (sc == null) { toast("Bluetooth LE not available"); return; }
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
        final AlertDialog dlg = new AlertDialog.Builder(this).setTitle("Searching for BLE adapters … (ignition on)")
                .setAdapter(items, (d, i) -> select(new ArrayList<>(found.values()).get(i)))
                .setNegativeButton("Cancel", null).create();
        dlg.setOnDismissListener(d -> { try { sc.stopScan(cb); } catch (Exception ignored) { } });
        sc.startScan(cb);
        h.postDelayed(() -> { try { sc.stopScan(cb); } catch (Exception ignored) { } }, 15000);
        dlg.show();
    }

    private void chooseWifi() {
        final EditText e = new EditText(this);
        e.setText(p.getString(Prefs.ADDRESS, "").isEmpty() ? "192.168.0.10:35000" : p.getString(Prefs.ADDRESS, ""));
        new AlertDialog.Builder(this).setTitle("IP:port of the Wi-Fi adapter")
                .setMessage("Connect the radio to the adapter's Wi-Fi first.")
                .setView(e)
                .setPositiveButton("OK", (d, i) -> {
                    p.edit().putString(Prefs.ADDRESS, e.getText().toString().trim()).putString(Prefs.NAME, "WLAN-Adapter").apply();
                    refresh();
                })
                .setNegativeButton("Cancel", null).show();
    }

    private String name(BluetoothDevice d) {
        String n = null;
        try { n = d.getName(); } catch (SecurityException ignored) { }
        return n == null || n.isEmpty() ? "(no name)" : n;
    }

    private void select(BluetoothDevice d) {
        p.edit().putString(Prefs.ADDRESS, d.getAddress()).putString(Prefs.NAME, name(d)).apply();
        refresh();
        toast("Saved. Now press \"Start overlay\".");
    }

    // ---------- Update ----------

    private void checkUpdate() {
        updateState = "Checking for updates …";
        Updater.installStatus = "";
        new Thread(() -> {
            try {
                Updater.Release r = Updater.latest();
                p.edit().putLong(Prefs.LAST_CHECK, System.currentTimeMillis()).apply();
                boolean newer = Updater.compare(r.version, Updater.installed(this)) > 0;
                available = newer ? r : null;
                updateState = newer ? "New version " + r.version + " available" : "You have the latest version";
                runOnUiThread(() -> {
                    installBtn.setText("Install update " + r.version + "");
                    installBtn.setVisibility(newer ? View.VISIBLE : View.GONE);
                    notesText.setText(newer && !r.notes.isEmpty() ? "Changes in " + r.version + ":\n" + r.notes : "");
                    notesText.setVisibility(newer && !r.notes.isEmpty() ? View.VISIBLE : View.GONE);
                });
            } catch (Exception e) {
                updateState = "Update check failed: " + e.getMessage() + " (connected to the internet?)";
            }
        }, "update-check").start();
    }

    private void installUpdate() {
        Updater.Release r = available;
        if (r == null) return;
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            toast("Please turn on \"Allow from this source\", then tap update again.");
            try { startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))); }
            catch (Exception ignored) { }
            return;
        }
        installBtn.setEnabled(false);
        Updater.installStatus = "Downloading …";
        new Thread(() -> {
            try { Updater.install(this, r); }
            catch (Exception e) { Updater.installStatus = "Update failed: " + e.getMessage(); }
            runOnUiThread(() -> installBtn.setEnabled(true));
        }, "update-install").start();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
