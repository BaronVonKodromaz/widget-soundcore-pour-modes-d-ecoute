package fr.libertywidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RemoteViews;

/** Two buttons, side by side or stacked depending on the shape the user gives the widget. */
abstract class ModeWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) update(c, m, id, this instanceof WideWidget);
    }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle options) {
        update(c, m, id, this instanceof WideWidget);
    }

    static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) return;
        for (int id : m.getAppWidgetIds(new ComponentName(c, WideWidget.class))) update(c, m, id, true);
        for (int id : m.getAppWidgetIds(new ComponentName(c, TallWidget.class))) update(c, m, id, false);
    }

    private static void update(Context c, AppWidgetManager m, int id, boolean wideByDefault) {
        Bundle o = m.getAppWidgetOptions(id);
        int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
        int h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        boolean wide = w > 0 && h > 0 ? w >= h : wideByDefault;
        m.updateAppWidget(id, views(c, wide, Earbuds.mode(c), Earbuds.busy));
    }

    static RemoteViews views(Context c, boolean wide, int mode, int busy) {
        RemoteViews v = new RemoteViews(c.getPackageName(), wide ? R.layout.widget_wide : R.layout.widget_tall);
        cell(c, v, R.id.slot_anc, Proto.ANC, mode, busy, R.string.anc, R.drawable.anc_on, R.drawable.anc_off);
        cell(c, v, R.id.slot_tr, Proto.TRANSPARENCY, mode, busy, R.string.transparency,
                R.drawable.tr_on, R.drawable.tr_off);
        return v;
    }

    private static void cell(Context c, RemoteViews parent, int slot, int target, int mode, int busy,
                             int label, int iconOn, int iconOff) {
        boolean pending = busy == target;
        boolean on = busy < 0 && mode == target;
        RemoteViews v = new RemoteViews(c.getPackageName(),
                pending ? R.layout.cell_busy : on ? R.layout.cell_on : R.layout.cell_off);
        v.setImageViewResource(R.id.icon, on ? iconOn : iconOff);
        v.setTextViewText(R.id.label, pending ? "…" : c.getString(label));
        parent.removeAllViews(slot);
        parent.addView(slot, v);
        parent.setContentDescription(slot, c.getString(label) + (on ? ", activé" : ""));
        parent.setOnClickPendingIntent(slot, PendingIntent.getBroadcast(c, target,
                new Intent(c, TapReceiver.class).putExtra("target", target),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    }
}
