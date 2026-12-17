package de.e91.kuehlmittel;

import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        String a = intent.getAction();
        // Beim echten Systemstart gilt ein früheres „Beenden“ nicht mehr
        if (!BluetoothDevice.ACTION_ACL_CONNECTED.equals(a)) {
            Prefs.get(c).edit().putBoolean(Prefs.USER_STOPPED, false).apply();
        }
        StartService.tryStart(c);
    }
}
