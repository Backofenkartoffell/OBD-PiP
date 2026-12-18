package de.e91.kuehlmittel;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.os.Build;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Bluetooth-LE-Adapter (z. B. Veepeak BLE, vLinker): sucht automatisch den seriellen UART-Dienst. */
@SuppressLint("MissingPermission")
@SuppressWarnings("deprecation")
class BleTransport extends Transport {
    private static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    private static final List<String> KNOWN = Arrays.asList("fff0", "ffe0", "18f0", "ffe5", "6e400001");

    private final Context ctx;
    private final String address;
    private final CountDownLatch ready = new CountDownLatch(1);
    private volatile String error;
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic writeChar;

    BleTransport(Context ctx, String address) { this.ctx = ctx.getApplicationContext(); this.address = address; }

    private final BluetoothGattCallback cb = new BluetoothGattCallback() {
        @Override
        public void onConnectionStateChange(BluetoothGatt g, int status, int newState) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                g.discoverServices();
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                if (ready.getCount() > 0) { error = T.t("BLE connection failed (status ", "BLE-Verbindung fehlgeschlagen (Status ") + status + ")"; ready.countDown(); }
                markClosed();
            }
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt g, int status) {
            BluetoothGattCharacteristic[] pair = pick(g.getServices());
            if (pair == null) { error = T.t("No OBD data service found on the adapter", "Kein OBD-Datendienst auf dem Adapter gefunden"); ready.countDown(); return; }
            BluetoothGattCharacteristic notify = pair[0];
            writeChar = pair[1];
            g.setCharacteristicNotification(notify, true);
            BluetoothGattDescriptor d = notify.getDescriptor(CCCD);
            if (d == null) { ready.countDown(); return; }
            boolean useNotify = (notify.getProperties() & BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0;
            d.setValue(useNotify ? BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE : BluetoothGattDescriptor.ENABLE_INDICATION_VALUE);
            if (!g.writeDescriptor(d)) ready.countDown();
        }

        @Override
        public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int status) { ready.countDown(); }

        @Override
        public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c, byte[] value) {
            onData(value, value.length);
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
            if (Build.VERSION.SDK_INT < 33) { byte[] v = c.getValue(); if (v != null) onData(v, v.length); }
        }
    };

    private static BluetoothGattCharacteristic[] pick(List<BluetoothGattService> services) {
        BluetoothGattCharacteristic[] fallback = null;
        for (BluetoothGattService s : services) {
            String u = s.getUuid().toString().toLowerCase();
            if (u.startsWith("00001800") || u.startsWith("00001801") || u.startsWith("0000180a")) continue;
            BluetoothGattCharacteristic n = null, w = null;
            for (BluetoothGattCharacteristic c : s.getCharacteristics()) {
                int p = c.getProperties();
                boolean canNotify = (p & (BluetoothGattCharacteristic.PROPERTY_NOTIFY | BluetoothGattCharacteristic.PROPERTY_INDICATE)) != 0;
                boolean canWrite = (p & (BluetoothGattCharacteristic.PROPERTY_WRITE | BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0;
                if (canNotify && n == null) n = c;
                if (canWrite && w == null) w = c;
            }
            if (n == null || w == null) continue;
            BluetoothGattCharacteristic[] pair = {n, w};
            String shortId = u.startsWith("0000") ? u.substring(4, 8) : u.substring(0, 8);
            if (KNOWN.contains(shortId)) return pair;
            if (fallback == null) fallback = pair;
        }
        return fallback;
    }

    @Override
    void connect() throws Exception {
        BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
        if (ba == null) throw new IOException(T.t("No Bluetooth available", "Kein Bluetooth vorhanden"));
        if (!ba.isEnabled()) throw new IOException(T.t("Bluetooth is turned off", "Bluetooth ist ausgeschaltet"));
        BluetoothDevice d = ba.getRemoteDevice(address);
        gatt = d.connectGatt(ctx, false, cb, BluetoothDevice.TRANSPORT_LE);
        if (!ready.await(15, TimeUnit.SECONDS)) throw new IOException(T.t("BLE: connection timed out", "BLE: Zeitüberschreitung beim Verbinden"));
        if (error != null) throw new IOException(error);
        Thread.sleep(300);
    }

    @Override
    protected void write(byte[] data) throws IOException {
        if (closed || gatt == null || writeChar == null) throw new IOException(T.t("Connection lost", "Verbindung getrennt"));
        boolean noResp = (writeChar.getProperties() & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0;
        writeChar.setWriteType(noResp ? BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE : BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        for (int off = 0; off < data.length; off += 20) {
            byte[] chunk = Arrays.copyOfRange(data, off, Math.min(data.length, off + 20));
            writeChar.setValue(chunk);
            boolean ok = false;
            for (int i = 0; i < 5 && !ok; i++) {
                ok = gatt.writeCharacteristic(writeChar);
                if (!ok) try { Thread.sleep(30); } catch (InterruptedException e) { throw new IOException(e); }
            }
            if (!ok) throw new IOException(T.t("BLE: sending failed", "BLE: Senden fehlgeschlagen"));
        }
    }

    @Override
    void close() {
        markClosed();
        if (gatt != null) {
            try { gatt.disconnect(); gatt.close(); } catch (Exception ignored) { }
        }
    }
}
