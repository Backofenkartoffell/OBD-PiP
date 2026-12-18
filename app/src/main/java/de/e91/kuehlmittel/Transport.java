package de.e91.kuehlmittel;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Gemeinsame Basis: sendet ELM327-Befehle und sammelt die Antwort bis zum '>'-Prompt. */
abstract class Transport {
    private final StringBuilder buf = new StringBuilder();
    protected volatile boolean closed;

    abstract void connect() throws Exception;
    protected abstract void write(byte[] data) throws IOException;
    abstract void close();

    protected void onData(byte[] d, int len) {
        synchronized (buf) {
            for (int i = 0; i < len; i++) buf.append((char) (d[i] & 0xff));
            buf.notifyAll();
        }
    }

    protected void markClosed() {
        closed = true;
        synchronized (buf) { buf.notifyAll(); }
    }

    String command(String cmd, long timeoutMs) throws IOException, InterruptedException {
        synchronized (buf) { buf.setLength(0); }
        write((cmd + "\r").getBytes(StandardCharsets.US_ASCII));
        long end = System.currentTimeMillis() + timeoutMs;
        synchronized (buf) {
            int idx;
            while ((idx = buf.indexOf(">")) < 0) {
                if (closed) throw new IOException(T.t("Connection lost", "Verbindung getrennt"));
                long rem = end - System.currentTimeMillis();
                if (rem <= 0) throw new IOException(T.t("No answer to ", "Keine Antwort auf ") + cmd);
                buf.wait(Math.min(rem, 200));
            }
            String r = buf.substring(0, idx);
            buf.setLength(0);
            return r.trim();
        }
    }

    static Transport create(Context c, SharedPreferences p) {
        String type = p.getString(Prefs.TRANSPORT, "classic");
        String addr = p.getString(Prefs.ADDRESS, "");
        switch (type) {
            case "ble": return new BleTransport(c, addr);
            case "wifi": return new WifiTransport(addr);
            default: return new ClassicTransport(addr);
        }
    }
}
