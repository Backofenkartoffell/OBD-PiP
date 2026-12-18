package de.e91.kuehlmittel;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;

/** Saves all settings to a JSON file and restores them from one. */
final class Backup {
    static final String FILE_NAME = "OBD-PiP-settings.json";
    private static final String APP = "OBD PiP";

    /** State that belongs to this device and moment, not to the user's choices. */
    private static boolean skip(String key) {
        return Prefs.LAST_CHECK.equals(key) || Prefs.USER_STOPPED.equals(key) || Prefs.SUPPORTED.equals(key);
    }

    static String export(Context c) throws JSONException {
        JSONObject settings = new JSONObject();
        for (Map.Entry<String, ?> e : Prefs.get(c).getAll().entrySet()) {
            if (skip(e.getKey())) continue;
            Object v = e.getValue();
            String type = v instanceof Boolean ? "bool" : v instanceof Integer ? "int" : v instanceof Long ? "long"
                    : v instanceof Float ? "float" : v instanceof String ? "string" : null;
            if (type == null) continue;
            JSONObject o = new JSONObject();
            o.put("type", type);
            o.put("value", v);
            settings.put(e.getKey(), o);
        }
        JSONObject root = new JSONObject();
        root.put("app", APP);
        root.put("version", Updater.installed(c));
        root.put("settings", settings);
        return root.toString(2);
    }

    /** Writes the settings from a backup; returns how many were restored. */
    static int restore(Context c, String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        if (!APP.equals(root.optString("app"))) throw new JSONException(T.t("This is not an OBD PiP backup", "Das ist keine OBD-PiP-Sicherung"));
        JSONObject settings = root.getJSONObject("settings");
        SharedPreferences.Editor ed = Prefs.get(c).edit();
        // Backups from before 26.6 only know the 3-level size: use that one
        if (!settings.has(Prefs.SIZE_LEVEL)) ed.remove(Prefs.SIZE_LEVEL);
        int n = 0;
        for (Iterator<String> it = settings.keys(); it.hasNext(); ) {
            String k = it.next();
            if (skip(k)) continue;
            JSONObject o = settings.getJSONObject(k);
            switch (o.getString("type")) {
                case "bool": ed.putBoolean(k, o.getBoolean("value")); break;
                case "int": ed.putInt(k, o.getInt("value")); break;
                case "long": ed.putLong(k, o.getLong("value")); break;
                case "float": ed.putFloat(k, (float) o.getDouble("value")); break;
                case "string": ed.putString(k, o.getString("value")); break;
                default: continue;
            }
            n++;
        }
        ed.apply();
        T.init(c);
        return n;
    }

    /** Used when the device has no file picker: the app's own folder on the internal storage. */
    static File fallbackFile(Context c) {
        File dir = c.getExternalFilesDir(null);
        return new File(dir != null ? dir : c.getFilesDir(), FILE_NAME);
    }

    static String read(InputStream in) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) {
            bo.write(b, 0, n);
            if (bo.size() > 1_000_000) throw new IOException(T.t("File too large", "Datei zu groß"));
        }
        return new String(bo.toByteArray(), StandardCharsets.UTF_8);
    }

    private Backup() { }
}
