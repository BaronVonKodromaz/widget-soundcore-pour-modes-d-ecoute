package fr.libertywidget;

import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

/** Keeps the highlighted mode right when the earbuds connect or disconnect. */
public final class LinkReceiver extends BroadcastReceiver {
    @Override public void onReceive(final Context c, Intent i) {
        String action = i.getAction();
        boolean connected = BluetoothDevice.ACTION_ACL_CONNECTED.equals(action);
        if (!connected && !BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)) return;
        BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
        if (d == null || !d.equals(Earbuds.find(c))) return;
        if (!connected) {
            Earbuds.setMode(c, Earbuds.UNKNOWN);
            return;
        }
        final PendingResult pending = goAsync();
        // Let the audio link settle first.
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() {
                Earbuds.run(c, Earbuds.READ_ONLY, new Runnable() {
                    @Override public void run() { pending.finish(); }
                });
            }
        }, 4000);
    }
}
