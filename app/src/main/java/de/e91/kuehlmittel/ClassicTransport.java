package de.e91.kuehlmittel;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;

import java.io.IOException;
import java.util.UUID;

@SuppressLint("MissingPermission")
class ClassicTransport extends StreamTransport {
    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private final String address;
    private BluetoothSocket socket;

    ClassicTransport(String address) { this.address = address; }

    @Override
    void connect() throws Exception {
        BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
        if (ba == null) throw new IOException(T.t("No Bluetooth available", "Kein Bluetooth vorhanden"));
        if (!ba.isEnabled()) throw new IOException(T.t("Bluetooth is turned off", "Bluetooth ist ausgeschaltet"));
        BluetoothDevice d = ba.getRemoteDevice(address);
        try { ba.cancelDiscovery(); } catch (SecurityException ignored) { }
        try {
            socket = d.createRfcommSocketToServiceRecord(SPP);
            socket.connect();
        } catch (IOException e) {
            // Rückfall für manche ELM327-Klone: direkt Kanal 1
            try { if (socket != null) socket.close(); } catch (IOException ignored) { }
            socket = (BluetoothSocket) d.getClass().getMethod("createRfcommSocket", int.class).invoke(d, 1);
            socket.connect();
        }
        start(socket.getInputStream(), socket.getOutputStream());
    }

    @Override
    void close() {
        markClosed();
        try { if (socket != null) socket.close(); } catch (IOException ignored) { }
    }
}
