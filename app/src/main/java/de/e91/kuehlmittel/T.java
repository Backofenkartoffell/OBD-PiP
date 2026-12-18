package de.e91.kuehlmittel;

import android.content.Context;

import java.util.Locale;

/** App language: English (default) or German, chosen in the settings. */
final class T {
    static volatile boolean de = false;

    static void init(Context c) { de = "de".equals(Prefs.get(c).getString(Prefs.LANG, "en")); }

    /** Text in the chosen language. */
    static String t(String en, String german) { return de ? german : en; }

    /** Number format: decimal comma in German, decimal point in English. */
    static Locale locale() { return de ? Locale.GERMANY : Locale.US; }

    private T() { }
}
