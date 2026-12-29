package com.gipril.adhan;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.util.Calendar;

/** Home-screen widget: live countdown to the next adhan, with the Hijri and Gregorian dates beside it. Phone flavor only (registered in src/phone manifest). */
public class CountdownWidget extends AppWidgetProvider {
    static final String DAY = "com.gipril.adhan.WIDGET_DAY";
    static final String[] HIJRI = {"المحرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"};
    static final String[] GREG = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
    static final String[] DAYS = {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};

    @Override public void onReceive(Context c, Intent i) {
        if (DAY.equals(i.getAction())) { android.util.Log.i("adhan-widget", "new day"); updateAll(c); return; }
        super.onReceive(c, i);
    }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, android.os.Bundle o) {
        render(c, m, new int[]{id});
    }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        render(c, m, ids);
    }

    /** Called by Scheduler every time the next prayer is (re)scheduled. Safe on TV: no widgets exist there. */
    public static void updateAll(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, CountdownWidget.class));
            if (ids != null && ids.length > 0) render(c, m, ids);
        } catch (Throwable t) { }
    }

    /** {year, month 0-11, day}: Umm al-Qura where the system has it (Android 7+), else the arithmetic calendar. */
    static int[] hijri(long at) {
        if (Build.VERSION.SDK_INT >= 24) try { return Icu.hijri(at); } catch (Throwable t) { }
        Calendar g = Calendar.getInstance(PrayerTimes.TZ); g.setTimeInMillis(at);
        long jd = (long) Math.floor(PrayerTimes.julian(g.get(Calendar.YEAR), g.get(Calendar.MONTH) + 1, g.get(Calendar.DAY_OF_MONTH)) + 0.5);
        long d = jd - 1948440;
        int y = (int) ((30 * d + 10646) / 10631);
        long first = 354L * (y - 1) + (3 + 11L * y) / 30;
        int m = (int) Math.min(11, Math.ceil((d - 29 - first) / 29.5));
        if (m < 0) m = 0;
        return new int[]{y, m, (int) (d - first - (long) Math.ceil(29.5 * m)) + 1};
    }
    static class Icu {
        static int[] hijri(long at) {
            android.icu.util.IslamicCalendar h = new android.icu.util.IslamicCalendar(android.icu.util.TimeZone.getTimeZone("Africa/Cairo"));
            h.setCalculationType(android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
            h.setTimeInMillis(at);
            return new int[]{h.get(android.icu.util.Calendar.YEAR), h.get(android.icu.util.Calendar.MONTH), h.get(android.icu.util.Calendar.DAY_OF_MONTH)};
        }
    }

    /** Width in dp of a text set at 100dp. */
    static float wide(String s, boolean bold) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(100f);
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        return Math.max(1f, p.measureText(s));
    }
    /** The size at which the text is not wider than room, and not more than max. */
    static float fit(String s, boolean bold, float room, float max) { return Math.min(max, 96f * room / wide(s, bold)); }
    static void size(RemoteViews rv, int id, float dp) { rv.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp); }

    /** The whole widget for a size in dp. */
    static RemoteViews view(Context c, float w, float h, long now, long when, String name) {
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_countdown);
        long left = when - now;
        String title = "باقي على أذان " + name;
        rv.setTextViewText(R.id.w_title, title);
        rv.setChronometer(R.id.w_chrono, SystemClock.elapsedRealtime() + left, "\u200E\u2212%s", true);
        if (Build.VERSION.SDK_INT >= 24) rv.setChronometerCountDown(R.id.w_chrono, true);

        int[] j = hijri(now);
        Calendar g = Calendar.getInstance(PrayerTimes.TZ); g.setTimeInMillis(now);
        String day = DAYS[g.get(Calendar.DAY_OF_WEEK) - 1];
        String hs = MainActivity.arNum(j[2] + " ") + HIJRI[j[1]], gs = MainActivity.arNum(g.get(Calendar.DAY_OF_MONTH) + " ") + GREG[g.get(Calendar.MONTH)];
        String hl = hs + MainActivity.arNum(" " + j[0]) + " هـ", gl = gs + MainActivity.arNum(" " + g.get(Calendar.YEAR)) + " م";
        // the longest the countdown gets before the next prayer, so the size does not depend on the second
        String digits = left >= 36000000L ? "\u2212٠٠:٠٠:٠٠" : "\u2212٠:٠٠:٠٠";
        float digitW = Math.max(wide(digits, true), wide(digits.replace('٠', '0'), true)) / 96f;
        float in = Math.max(80f, w - 20f), tall = Math.max(30f, h - 12f);

        boolean side = w >= 230f, dates = !side && h >= 50f;   // lower than that there is no room for a third line
        rv.setViewVisibility(R.id.w_side, side ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.w_dates, dates ? View.VISIBLE : View.GONE);
        if (side) {
            rv.setTextViewText(R.id.w_day, day);
            rv.setTextViewText(R.id.w_hijri, hl);
            rv.setTextViewText(R.id.w_greg, gl);
            float room = in * 0.36f;
            float b = Math.min(fit(hl, true, room, 22f), (tall - 6f) / 3.6f);
            float s = Math.min(fit(gl, false, room, b * 0.9f), b * 0.9f);
            size(rv, R.id.w_day, s); size(rv, R.id.w_hijri, b); size(rv, R.id.w_greg, s);
            float used = Math.max(wide(hl, true) * b, wide(gl, false) * s) / 100f + 21f;
            float mid = in - used;
            float lab = fit(title, false, mid, Math.max(12f, Math.min(tall * 0.2f, 18f)));
            size(rv, R.id.w_title, lab);
            size(rv, R.id.w_chrono, Math.max(16f, Math.min(mid / digitW, (tall - lab * 1.3f) / 1.25f)));
        } else {
            String both = hs + " · " + gs;
            rv.setTextViewText(R.id.w_dates, both);
            float most = Math.max(9f, Math.min(tall * 0.19f, 18f));
            float lab = fit(title, false, in, most), dt = fit(both, false, in, most);
            size(rv, R.id.w_title, lab);
            size(rv, R.id.w_dates, dt);
            size(rv, R.id.w_chrono, Math.max(14f, Math.min(in / digitW, (tall - (lab + (dates ? dt : 0f)) * 1.3f) / 1.25f)));
        }
        PendingIntent open = PendingIntent.getActivity(c, 12, new Intent(c, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | Scheduler.immutable());
        rv.setOnClickPendingIntent(R.id.w_root, open);
        return rv;
    }

    static void render(Context c, AppWidgetManager m, int[] ids) {
        try {
            long[] n = Scheduler.next(c);
            for (int id : ids) {
                float w = 160, h = 60;
                try {
                    android.os.Bundle o = m.getAppWidgetOptions(id);
                    w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160);
                    float h1 = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 60), h2 = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 60);
                    h = Math.min(h1 > 0 ? h1 : 60, h2 > 0 ? h2 : 60);
                } catch (Throwable t) { }
                m.updateAppWidget(id, view(c, w > 0 ? w : 160, h, System.currentTimeMillis(), n[0], PrayerTimes.NAMES[(int) n[1]]));
            }
        } catch (Throwable t) { android.util.Log.e("adhan-widget", "render", t); }
        midnight(c);
    }

    /** The date turns at midnight. It does not wake the phone: if it is asleep, this comes when the screen is next turned on. */
    static void midnight(Context c) {
        try {
            Calendar d = Calendar.getInstance(PrayerTimes.TZ);
            d.add(Calendar.DAY_OF_MONTH, 1);
            d.set(Calendar.HOUR_OF_DAY, 0); d.set(Calendar.MINUTE, 0); d.set(Calendar.SECOND, 1); d.set(Calendar.MILLISECOND, 0);
            PendingIntent p = PendingIntent.getBroadcast(c, 40, new Intent(c, CountdownWidget.class).setAction(DAY), PendingIntent.FLAG_UPDATE_CURRENT | Scheduler.immutable());
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            try { am.setExact(AlarmManager.RTC, d.getTimeInMillis(), p); }
            catch (SecurityException e) { am.setWindow(AlarmManager.RTC, d.getTimeInMillis(), 600000L, p); }
        } catch (Throwable t) { android.util.Log.e("adhan-widget", "midnight", t); }
    }
}
