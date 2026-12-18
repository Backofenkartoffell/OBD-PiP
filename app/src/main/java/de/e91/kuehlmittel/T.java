package de.e91.kuehlmittel;

import android.content.Context;

import java.util.Locale;

/** App language: English (default) or German, chosen in the settings. */
final class T {
    static volatile boolean de = false;

    /** Temperature unit: Celsius (default) or Fahrenheit. Values are kept in °C internally. */
    static volatile boolean fahrenheit = false;

    static void init(Context c) {
        android.content.SharedPreferences p = Prefs.get(c);
        de = "de".equals(p.getString(Prefs.LANG, "en"));
        fahrenheit = "f".equals(p.getString(Prefs.UNIT, "c"));
    }

    /** A temperature given in °C, shown in the chosen unit, e.g. "90 °C" or "194 °F". */
    static String temp(double celsius) {
        return fahrenheit ? Math.round(celsius * 9 / 5 + 32) + " °F" : Math.round(celsius) + " °C";
    }

    /** Text in the chosen language. */
    static String t(String en, String german) { return de ? german : en; }

    /** Number format: decimal comma in German, decimal point in English. */
    static Locale locale() { return de ? Locale.GERMANY : Locale.US; }

    private T() { }
}
