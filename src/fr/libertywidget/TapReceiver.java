package fr.libertywidget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class TapReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        int target = i.getIntExtra("target", -1);
        if (target != Proto.ANC && target != Proto.TRANSPARENCY) return;
        final PendingResult pending = goAsync();
        Earbuds.run(c, target, new Runnable() {
            @Override public void run() { pending.finish(); }
        });
    }
}
