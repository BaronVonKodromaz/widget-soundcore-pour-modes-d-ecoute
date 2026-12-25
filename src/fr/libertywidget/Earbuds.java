package fr.libertywidget;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.util.Log;
import android.widget.Toast;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Short Bluetooth exchanges: connect, talk, disconnect, so the Soundcore app can still be used. */
final class Earbuds {
    static final int READ_ONLY = -1;
    static final int UNKNOWN = -1;

    private static final String UUID_PREFIX = "0cf12d31-fac3-4553-bd80-d6832e7";
    private static final UUID DEFAULT_UUID = UUID.fromString(UUID_PREFIX + "b3956");
    private static final long TIMEOUT_MS = 9000;

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    /** In memory only: if the process dies, no button stays stuck as busy. */
    static volatile int busy = UNKNOWN;
    private static int lastTap;

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("state", Context.MODE_PRIVATE);
    }

    static int mode(Context c) {
        return prefs(c).getInt("mode", UNKNOWN);
    }

    static void setMode(Context c, int mode) {
        prefs(c).edit().putInt("mode", mode).commit();
        ModeWidget.updateAll(c);
    }

    static boolean allowed(Context c) {
        return Build.VERSION.SDK_INT < 31 || c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Runs in the background, then calls done (never null) whatever happens. */
    static void run(Context context, final int target, final Runnable done) {
        final Context c = context.getApplicationContext();
        final int tap;
        synchronized (Earbuds.class) {
            if (target != READ_ONLY) {
                lastTap++;
                busy = target;
            }
            tap = lastTap;
        }
        if (target != READ_ONLY) ModeWidget.updateAll(c);
        WORKER.execute(new Runnable() {
            @Override public void run() {
                try {
                    if (superseded(tap)) return;
                    String error = null, detail = "";
                    int mode = mode(c);
                    try {
                        mode = exchange(c, target);
                        log(c, "OK, mode = " + mode);
                        if (target != READ_ONLY && mode != target) error = "Les écouteurs ont refusé ce mode";
                    } catch (UserError e) {
                        error = e.getMessage();
                    } catch (Exception e) {
                        Log.w("ModesLiberty", e);
                        detail = " [" + e + "]";
                        error = "Écouteurs injoignables. Sont-ils connectés, et l’appli Soundcore fermée ?";
                    }
                    if (superseded(tap)) return;
                    if (target != READ_ONLY) {
                        busy = UNKNOWN;
                        if (error != null) toast(c, error);
                    }
                    if (error != null) log(c, error + detail);
                    setMode(c, mode);
                } finally {
                    done.run();
                }
            }
        });
    }

    private static boolean superseded(int tap) {
        synchronized (Earbuds.class) {
            return tap != lastTap;
        }
    }

    private static final class UserError extends Exception {
        UserError(String m) { super(m); }
    }

    private static int exchange(Context c, int target) throws Exception {
        if (!allowed(c)) throw new UserError("Ouvre « Modes Liberty » pour autoriser le Bluetooth");
        BluetoothAdapter adapter = adapter(c);
        if (adapter == null || !adapter.isEnabled()) throw new UserError("Le Bluetooth est désactivé");
        BluetoothDevice device = find(c);
        if (device == null) throw new UserError("Aucun Liberty 5 Pro associé à ce téléphone");

        final BluetoothSocket socket = device.createRfcommSocketToServiceRecord(uuid(device));
        // Neither connect() nor read() has a timeout; closing the socket unblocks both.
        Timer timer = new Timer(true);
        timer.schedule(new TimerTask() {
            @Override public void run() { close(socket); }
        }, TIMEOUT_MS);
        try {
            socket.connect();
            return Proto.apply(new BufferedInputStream(socket.getInputStream()), socket.getOutputStream(), target);
        } finally {
            timer.cancel();
            close(socket);
        }
    }

    private static void close(BluetoothSocket s) {
        try { s.close(); } catch (IOException ignored) { }
    }

    private static BluetoothAdapter adapter(Context c) {
        BluetoothManager m = (BluetoothManager) c.getSystemService(Context.BLUETOOTH_SERVICE);
        return m == null ? null : m.getAdapter();
    }

    /** The paired Liberty 5 Pro; if it was renamed, the only paired device with the Soundcore service. */
    static BluetoothDevice find(Context c) {
        BluetoothAdapter adapter = adapter(c);
        if (adapter == null || !allowed(c)) return null;
        BluetoothDevice other = null;
        int others = 0;
        for (BluetoothDevice d : adapter.getBondedDevices()) {
            String name = d.getName();
            if (name != null && name.toLowerCase(Locale.ROOT).contains("liberty 5 pro")) return d;
            if (soundcoreUuid(d) != null) {
                other = d;
                others++;
            }
        }
        return others == 1 ? other : null;
    }

    private static UUID uuid(BluetoothDevice d) {
        UUID u = soundcoreUuid(d);
        return u != null ? u : DEFAULT_UUID;
    }

    private static UUID soundcoreUuid(BluetoothDevice d) {
        ParcelUuid[] uuids = d.getUuids();
        if (uuids != null) {
            for (ParcelUuid u : uuids) {
                if (u.toString().toLowerCase(Locale.ROOT).startsWith(UUID_PREFIX)) return u.getUuid();
            }
        }
        return null;
    }

    private static void toast(final Context c, final String text) {
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override public void run() { Toast.makeText(c, text, Toast.LENGTH_LONG).show(); }
        });
    }

    private static void log(Context c, String line) {
        prefs(c).edit().putString("log", line).commit();
    }

    private Earbuds() {}
}
