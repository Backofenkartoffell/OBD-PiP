package de.e91.kuehlmittel;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static final String TRANSPORT = "transport";   // classic | ble | wifi
    static final String ADDRESS = "address";       // BT-Adresse oder host:port
    static final String NAME = "name";
    static final String AUTOSTART = "autostart";
    static final String BEEP = "beep";
    static final String WARN = "warn";
    static final String SIZE = "size";             // 0 klein, 1 mittel, 2 groß
    static final String AUTO_UPDATE = "autoUpdate";  // einmal am Tag nach Updates suchen
    static final String LAST_CHECK = "lastUpdateCheck";
    static final String TEXT = "text";             // Textgröße: 0 klein, 1 normal, 2 groß, 3 sehr groß
    static final String STYLE = "style";           // 0 Standard, 1 Rundinstrumente
    static final String ORDER = "order";           // z. B. "cool,volt,boost,iat,rpm"
    static final String LAYOUT = "layout";         // 0 klassisch, 1 nebeneinander, 2 untereinander
    static final String DEMO = "demo";
    static final String UNIT = "unit";             // c (Celsius, Standard) oder f (Fahrenheit)
    static final String LANG = "lang";             // en (Standard) oder de
    static final String X = "x", Y = "y";
    static final String POS_V = "posV";            // 0 frei (ziehen), 1 oben, 2 Mitte, 3 unten
    static final String POS_H = "posH";            // 0 links, 1 Mitte, 2 rechts (nur bei fester Position)
    static final String USER_STOPPED = "userStopped";
    // Zusätzliche Werte (an/aus)
    static final String SHOW_VOLT = "showVolt", SHOW_BOOST = "showBoost", SHOW_IAT = "showIat", SHOW_RPM = "showRpm", SHOW_DTC = "showDtc";
    // Since 26.9: more standard OBD2 values (off by default)
    static final String SHOW_OIL = "showOil", SHOW_SPEED = "showSpeed", SHOW_LOAD = "showLoad", SHOW_FUEL = "showFuel",
            SHOW_AMB = "showAmb", SHOW_THR = "showThr";
    /** Values the car supplied at the last connection (comma-separated ids); empty = never connected. */
    static final String SUPPORTED = "supported";

    /** Overlay size in 7 levels (0 tiny … 6 extra large). Replaces the old 3-level SIZE (0 small, 1 medium, 2 large). */
    static final String SIZE_LEVEL = "sizeLevel";
    static final float[] SIZE_SCALE = {0.4f, 0.5f, 0.65f, 0.8f, 1.0f, 1.4f, 1.8f};

    static int sizeLevel(SharedPreferences p) {
        int v = p.contains(SIZE_LEVEL) ? p.getInt(SIZE_LEVEL, 4) : p.getInt(SIZE, 1) + 3;
        return Math.max(0, Math.min(SIZE_SCALE.length - 1, v));
    }

    /** Background transparency of the overlay in 6 steps: 0 %, 20 % (default), 40 %, 60 %, 80 %, 100 % (invisible). */
    static final String TRANSP = "transp";
    static final int TRANSP_STEPS = 6;

    static int transp(SharedPreferences p) { return Math.max(0, Math.min(TRANSP_STEPS - 1, p.getInt(TRANSP, 1))); }

    /** Background colour of the overlay for the chosen transparency. */
    static int overlayBackground(SharedPreferences p) {
        int alpha = Math.round(255 * (1f - transp(p) * 0.2f));
        return (alpha << 24) | 0x101010;
    }

    static final float[] TEXT_SCALE = {0.85f, 1.0f, 1.2f, 1.4f};

    static float textScale(SharedPreferences p) { return TEXT_SCALE[Math.max(0, Math.min(3, p.getInt(TEXT, 1)))]; }

    static final String[] ORDER_KEYS = {"cool", "volt", "boost", "iat", "rpm", "dtc", "oil", "speed", "load", "fuel", "amb", "thr"};

    /** Reihenfolge der Werte; fehlende oder unbekannte Einträge werden ergänzt bzw. entfernt. */
    static java.util.List<String> order(SharedPreferences p) {
        java.util.List<String> l = new java.util.ArrayList<>();
        java.util.List<String> known = java.util.Arrays.asList(ORDER_KEYS);
        for (String k : p.getString(ORDER, "").split(",")) if (known.contains(k) && !l.contains(k)) l.add(k);
        for (String k : ORDER_KEYS) if (!l.contains(k)) l.add(k);
        return l;
    }

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }
}
