package de.e91.kuehlmittel;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Updates aus den GitHub-Releases des Projekts.
 *
 * Versionen heißen Jahr.Nummer, z. B. 26.1 = erste Version 2026, 26.2 = zweite, 26.2.1 = Fehlerkorrektur.
 * Ein Release auf GitHub heißt v26.2 (Tag), enthält im Text die Änderungen und die APK als Anhang.
 * Nur veröffentlichte Releases zählen – Änderungen auf main und Vorabversionen werden nicht angeboten.
 *
 * Wer das Projekt forkt, trägt hier sein eigenes Repository ein.
 */
final class Updater {
    static final String REPO = "Backofenkartoffell/OBD-PiP";
    private static final String API = "https://api.github.com/repos/" + REPO + "/releases/latest";
    private static final Pattern VER = Pattern.compile("^\\d{2}\\.\\d{1,3}(\\.\\d{1,3})?$");
    private static final int MAX_SIZE = 30 * 1024 * 1024;

    static final class Release {
        final String version, notes, apkUrl; final long size;
        Release(String version, String notes, String apkUrl, long size) { this.version = version; this.notes = notes; this.apkUrl = apkUrl; this.size = size; }
    }

    /** Fortschritt/Ergebnis der Installation, für die Anzeige in der App. */
    static volatile String installStatus = "";

    static int[] parse(String v) {
        v = v == null ? "" : v.trim().replaceFirst("^[vV]", "");
        if (!VER.matcher(v).matches()) return null;
        String[] p = v.split("\\.");
        int[] r = new int[3];
        for (int i = 0; i < p.length; i++) r[i] = Integer.parseInt(p[i]);
        return r;
    }

    /** > 0, wenn a neuer ist als b. Ungültige Versionen gelten als älteste. */
    static int compare(String a, String b) {
        int[] x = parse(a), y = parse(b);
        if (x == null) return y == null ? 0 : -1;
        if (y == null) return 1;
        for (int i = 0; i < 3; i++) if (x[i] != y[i]) return Integer.compare(x[i], y[i]);
        return 0;
    }

    static String installed(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (Exception e) { return ""; }
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(10000);
        h.setReadTimeout(20000);
        h.setInstanceFollowRedirects(true);
        h.setRequestProperty("User-Agent", "OBD-PiP-Updater");
        h.setRequestProperty("Accept", "application/vnd.github+json");
        return h;
    }

    /** Neuestes veröffentlichtes Release mit APK-Anhang. Wirft eine Exception mit lesbarer Meldung. */
    static Release latest() throws Exception {
        HttpURLConnection h = open(API);
        int code = h.getResponseCode();
        if (code == 404) throw new IOException(T.t("No release published yet", "Noch kein Release veröffentlicht"));
        if (code == 403) throw new IOException(T.t("GitHub rate limit reached, please try again later", "GitHub hat die Anfrage begrenzt, bitte später nochmal"));
        if (code != 200) throw new IOException(T.t("GitHub answered with error ", "GitHub antwortet mit Fehler ") + code);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (InputStream in = h.getInputStream()) {
            byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0) { bo.write(b, 0, n); if (bo.size() > 2_000_000) throw new IOException(T.t("Response too large", "Antwort zu groß")); }
        }
        JSONObject j = new JSONObject(bo.toString(StandardCharsets.UTF_8.name()));
        String tag = j.optString("tag_name", "");
        if (parse(tag) == null) throw new IOException(T.t("Release name \"" + tag + "\" is not in the format v26.1", "Release-Name „" + tag + "“ hat nicht das Format v26.1"));
        if (j.optBoolean("draft") || j.optBoolean("prerelease")) throw new IOException(T.t("Not a published release", "Kein veröffentlichtes Release"));
        String url = null; long size = 0;
        JSONArray as = j.optJSONArray("assets");
        for (int i = 0; as != null && i < as.length(); i++) {
            JSONObject a = as.getJSONObject(i);
            if (a.optString("name").toLowerCase().endsWith(".apk")) { url = a.optString("browser_download_url"); size = a.optLong("size"); break; }
        }
        if (url == null || !url.startsWith("https://github.com/" + REPO + "/releases/download/"))
            throw new IOException("Release " + tag + T.t(" has no APK file", " hat keine APK-Datei"));
        return new Release(tag.replaceFirst("^[vV]", ""), plain(j.optString("body", "")), url, size);
    }

    /** Release notes as plain text: no Markdown marks, list dashes become bullets. */
    static String plain(String md) {
        StringBuilder sb = new StringBuilder();
        for (String line : md.replace("\r", "").split("\n")) {
            String l = line.replaceAll("\\*\\*|__|`", "").replaceFirst("^(\\s*)[-*] ", "$1• ").replaceFirst("^#+\\s*", "");
            sb.append(l).append('\n');
        }
        return sb.toString().trim();
    }

    /** Lädt die APK und übergibt sie dem Android-Installer. Läuft im Hintergrund-Thread. */
    static void install(Context c, Release r) throws Exception {
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        sp.setAppPackageName(c.getPackageName());
        if (Build.VERSION.SDK_INT >= 31) sp.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        int id = pi.createSession(sp);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            HttpURLConnection h = open(r.apkUrl);
            h.setRequestProperty("Accept", "application/octet-stream");
            if (h.getResponseCode() != 200) throw new IOException(T.t("Download failed (", "Download fehlgeschlagen (") + h.getResponseCode() + ")");
            long total = r.size > 0 ? r.size : h.getContentLengthLong();
            if (total > MAX_SIZE) throw new IOException(T.t("APK is unusually large", "APK ist ungewöhnlich groß"));
            try (InputStream in = h.getInputStream(); OutputStream out = s.openWrite("app.apk", 0, total > 0 ? total : -1)) {
                byte[] b = new byte[16384]; int n; long done = 0;
                while ((n = in.read(b)) > 0) {
                    done += n;
                    if (done > MAX_SIZE) throw new IOException(T.t("APK is unusually large", "APK ist ungewöhnlich groß"));
                    out.write(b, 0, n);
                    if (total > 0) installStatus = T.t("Downloading … ", "Lade herunter … ") + (done * 100 / total) + " %";
                }
                s.fsync(out);
            }
            installStatus = T.t("Installing ", "Installiere ") + r.version + " …";
            int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            PendingIntent done = PendingIntent.getBroadcast(c, id, new Intent(c, InstallReceiver.class), fl);
            s.commit(done.getIntentSender());
        } catch (Exception e) {
            try { pi.abandonSession(id); } catch (Exception ignored) { }
            throw e;
        }
    }
}
