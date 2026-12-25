package fr.libertywidget;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.bluetooth.BluetoothDevice;
import android.content.ComponentName;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Grants the Bluetooth permission, tests the two modes and adds the widgets. */
public final class MainActivity extends Activity {
    private TextView status;
    private LinearLayout box;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);
        status = new TextView(this);
        status.setTextSize(16);
        status.setTextIsSelectable(true);
        status.setPadding(0, 0, 0, pad);
        box.addView(status);
        button(getString(R.string.anc), new View.OnClickListener() {
            @Override public void onClick(View v) { test(Proto.ANC); }
        });
        button(getString(R.string.transparency), new View.OnClickListener() {
            @Override public void onClick(View v) { test(Proto.TRANSPARENCY); }
        });
        if (getSystemService(AppWidgetManager.class).isRequestPinAppWidgetSupported()) {
            pin(R.string.widget_wide, WideWidget.class);
            pin(R.string.widget_tall, TallWidget.class);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(box);
        setContentView(scroll);
        if (!Earbuds.allowed(this)) askPermission();
    }

    @Override protected void onResume() {
        super.onResume();
        show();
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        show();
    }

    private void askPermission() {
        if (Build.VERSION.SDK_INT >= 31) {
            requestPermissions(new String[] {Manifest.permission.BLUETOOTH_CONNECT}, 1);
        }
    }

    private void test(int target) {
        if (!Earbuds.allowed(this)) {
            askPermission();
            return;
        }
        status.setText("Connexion aux écouteurs…");
        Earbuds.run(this, target, new Runnable() {
            @Override public void run() {
                runOnUiThread(new Runnable() {
                    @Override public void run() { show(); }
                });
            }
        });
    }

    private void show() {
        if (!Earbuds.allowed(this)) {
            status.setText("Autorise « Appareils à proximité » : l’appli en a besoin pour parler aux écouteurs.");
            return;
        }
        BluetoothDevice d = Earbuds.find(this);
        String log = Earbuds.prefs(this).getString("log", "aucun essai");
        status.setText("Écouteurs : " + (d == null ? "aucun Liberty 5 Pro associé" : d.getName())
                + "\nDernier échange : " + log);
    }

    private void pin(int label, final Class<?> provider) {
        button("Ajouter le widget " + getString(label), new View.OnClickListener() {
            @Override public void onClick(View v) {
                getSystemService(AppWidgetManager.class).requestPinAppWidget(
                        new ComponentName(MainActivity.this, provider), null, null);
            }
        });
    }

    private void button(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        box.addView(b);
    }
}
