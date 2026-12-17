package de.e91.kuehlmittel;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

class WifiTransport extends StreamTransport {
    private final String host;
    private final int port;
    private Socket socket;

    WifiTransport(String hostPort) {
        String hp = hostPort == null || hostPort.isEmpty() ? "192.168.0.10:35000" : hostPort;
        int i = hp.lastIndexOf(':');
        host = i > 0 ? hp.substring(0, i) : hp;
        int p = 35000;
        try { if (i > 0) p = Integer.parseInt(hp.substring(i + 1)); } catch (NumberFormatException ignored) { }
        port = p;
    }

    @Override
    void connect() throws Exception {
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 5000);
        socket.setTcpNoDelay(true);
        start(socket.getInputStream(), socket.getOutputStream());
    }

    @Override
    void close() {
        markClosed();
        try { if (socket != null) socket.close(); } catch (IOException ignored) { }
    }
}
