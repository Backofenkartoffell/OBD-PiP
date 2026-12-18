package de.e91.kuehlmittel;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

/** Rückmeldung des Android-Installers: Bestätigung anzeigen oder Ergebnis merken. */
public class InstallReceiver extends BroadcastReceiver {
    @Override
    @SuppressWarnings("deprecation")
    public void onReceive(Context c, Intent i) {
        int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { c.startActivity(confirm); } catch (Exception e) { Updater.installStatus = T.t("Please confirm the installation", "Bitte Installation bestätigen"); }
            }
            Updater.installStatus = T.t("Please confirm the installation", "Bitte Installation bestätigen");
        } else if (status == PackageInstaller.STATUS_SUCCESS) {
            Updater.installStatus = T.t("Update installed", "Update installiert");
        } else {
            String msg = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            Updater.installStatus = T.t("Update failed", "Update fehlgeschlagen") + (msg != null ? ": " + msg : "");
        }
    }
}
