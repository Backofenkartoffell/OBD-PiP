package de.e91.kuehlmittel;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Für klassisches Bluetooth (SPP) und WLAN: Datenstrom mit Lese-Thread. */
abstract class StreamTransport extends Transport {
    protected OutputStream out;

    protected void start(InputStream in, OutputStream o) {
        out = o;
        Thread t = new Thread(() -> {
            byte[] b = new byte[256];
            try {
                int n;
                while (!closed && (n = in.read(b)) >= 0) {
                    if (n > 0) onData(b, n);
                }
            } catch (IOException ignored) {
            } finally {
                markClosed();
            }
        }, "obd-reader");
        t.setDaemon(true);
        t.start();
    }

    @Override
    protected void write(byte[] data) throws IOException {
        if (closed || out == null) throw new IOException(T.t("Connection lost", "Verbindung getrennt"));
        out.write(data);
        out.flush();
    }
}
