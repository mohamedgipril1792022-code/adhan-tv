package com.gipril.adhan;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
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

    static Typeface REG = Typeface.DEFAULT, BOLD = Typeface.DEFAULT_BOLD;
    static final int GOLD = 0xFFE8C66A, SOFT = 0xFFDCE8E2;
    static final float LINE = 1.45f;   // height of a drawn line, in text sizes

    static Paint paint(boolean bold, float size) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(bold ? BOLD : REG); p.setTextSize(size); p.setTextAlign(Paint.Align.CENTER);
        return p;
    }
    /** The width of a text, in text sizes. */
    static float wide(String s, boolean bold) { return Math.max(0.1f, paint(bold, 100f).measureText(s) / 100f); }

    /** How far the ink of a one-line text sits below the middle of its line in a TextView, in text sizes. Some phone fonts sit very low. */
    static float sag(String s) {
        try {
            android.text.TextPaint p = new android.text.TextPaint(paint(true, 100f));
            p.setTextAlign(Paint.Align.LEFT);
            Rect r = new Rect();
            p.getTextBounds(s, 0, s.length(), r);
            if (Build.VERSION.SDK_INT < 23) return 0f;
            android.text.StaticLayout.Builder b = android.text.StaticLayout.Builder.obtain(s, 0, s.length(), p, 5000).setIncludePad(false);
            if (Build.VERSION.SDK_INT >= 28) b.setUseLineSpacingFromFallbacks(true);
            android.text.StaticLayout l = b.build();
            return (l.getLineBaseline(0) + r.exactCenterY() - l.getHeight() / 2f) / 100f;
        } catch (Throwable t) { return 0f; }
    }

    /** Lines of text as one picture. Each line is centred on its own ink, so nothing depends on the line height of the phone's font. */
    static Bitmap words(Context c, String[] s, float[] size, int[] color, int boldLine) {
        float k = Math.min(4f, c.getResources().getDisplayMetrics().density), w = 0, h = 0;
        for (int i = 0; i < s.length; i++) { w = Math.max(w, wide(s[i], i == boldLine) * size[i]); h += LINE * size[i]; }
        Bitmap b = Bitmap.createBitmap(Math.max(1, (int) Math.ceil((w + 4f) * k)), Math.max(1, (int) Math.ceil(h * k)), Bitmap.Config.ARGB_8888);
        b.setDensity(Math.round(160f * k));
        Canvas v = new Canvas(b);
        float y = 0;
        for (int i = 0; i < s.length; i++) {
            Paint p = paint(i == boldLine, size[i] * k); p.setColor(color[i]);
            Rect r = new Rect();
            p.getTextBounds(s[i], 0, s[i].length(), r);
            float row = LINE * size[i] * k;
            v.drawText(s[i], b.getWidth() / 2f, y + row / 2f - r.exactCenterY(), p);
            y += row;
        }
        return b;
    }

    /** The radio button: a rounded frame with the state in words and a play or pause circle. */
    static Bitmap pill(Context c, float w, float h, int state) {
        float k = Math.min(4f, c.getResources().getDisplayMetrics().density);
        String t = state == RadioService.ON ? "شغّالة" : state == RadioService.WAIT ? "بتتوصّل…" : "إذاعة القرآن";
        float hh = Math.min(h, 36f), circle = hh - 8f, ic = hh * 0.5f, em = wide("إذاعة القرآن", true), most = Math.min(14f, hh * 0.4f);
        float size = Math.min(most, (w - circle - ic - 24f) / em);
        boolean icon = size >= 11f;   // in a narrow place the words matter more than the little radio
        if (!icon) { ic = 0f; size = Math.min(most, (w - circle - 15f) / em); }
        float ww = Math.min(w, circle + ic + (icon ? 24f : 15f) + size * em);
        Bitmap b = Bitmap.createBitmap(Math.max(1, Math.round(ww * k)), Math.max(1, Math.round(hh * k)), Bitmap.Config.ARGB_8888);
        b.setDensity(Math.round(160f * k));
        Canvas v = new Canvas(b); v.scale(k, k);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1f); p.setColor(0xAAFFD54F);
        v.drawRoundRect(new android.graphics.RectF(1f, 1f, ww - 1f, hh - 1f), hh / 2f, hh / 2f, p);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFD54F);
        v.drawCircle(4f + circle / 2f, hh / 2f, circle / 2f, p);
        draw(c, v, state == RadioService.OFF ? R.drawable.ic_play : R.drawable.ic_pause, 4f + circle * 0.25f, hh / 2f - circle * 0.25f, circle * 0.5f, 0xFF0B3D2E);
        if (icon) draw(c, v, R.drawable.ic_radio, ww - ic - 8f, (hh - ic) / 2f, ic, 0xFFFFD54F);
        Paint q = paint(true, size); q.setColor(0xFFFFFFFF);
        Rect r = new Rect(); Paint big = paint(true, size * 20f); big.getTextBounds(t, 0, t.length(), r);
        v.drawText(t, (4f + circle + ww - (icon ? ic + 8f : 6f)) / 2f, hh / 2f - r.exactCenterY() / 20f, q);
        return b;
    }
    static void draw(Context c, Canvas v, int id, float x, float y, float s, int color) {
        android.graphics.drawable.Drawable d = c.getDrawable(id).mutate();
        d.setTint(color);
        v.save(); v.translate(x, y); v.scale(s / 100f, s / 100f);
        d.setBounds(0, 0, 100, 100); d.draw(v); v.restore();
    }

    /** The whole widget for a size in dp. */
    static RemoteViews view(Context c, float w, float h, long now, long when, String name) {
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_countdown);
        long left = when - now;
        rv.setChronometer(R.id.w_chrono, SystemClock.elapsedRealtime() + left, "\u200E\u2212%s", true);
        if (Build.VERSION.SDK_INT >= 24) rv.setChronometerCountDown(R.id.w_chrono, true);

        int[] j = hijri(now);
        Calendar g = Calendar.getInstance(PrayerTimes.TZ); g.setTimeInMillis(now);
        String title = "باقي على أذان " + name, day = DAYS[g.get(Calendar.DAY_OF_WEEK) - 1];
        String hs = MainActivity.arNum(j[2] + " ") + HIJRI[j[1]], gs = MainActivity.arNum(g.get(Calendar.DAY_OF_MONTH) + " ") + GREG[g.get(Calendar.MONTH)];
        String hl = hs + MainActivity.arNum(" " + j[0]) + " هـ", gl = gs + MainActivity.arNum(" " + g.get(Calendar.YEAR)) + " م";

        boolean side = w >= 230f, dates = !side && h >= 50f;   // lower than that there is no room for a third line
        rv.setViewVisibility(R.id.w_side, side ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.w_dates, dates ? View.VISIBLE : View.GONE);
        float in = Math.max(80f, w - 20f), full = Math.max(28f, h - 10f), tall = full, mid = side ? in * 0.63f : in;

        boolean radio = h >= 100f && w >= 140f;   // the radio button needs a taller widget
        rv.setViewVisibility(R.id.w_radio, radio && side ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.w_radio2, radio && !side ? View.VISIBLE : View.GONE);
        float dateTall = tall, spread = Math.min(full, 135f);
        if (radio) {
            int id = side ? R.id.w_radio : R.id.w_radio2;
            rv.setImageViewBitmap(id, pill(c, side ? in * 0.37f - 13f : in, spread * (side ? 0.35f : 0.242f) - 2f, RadioService.state));
            rv.setContentDescription(id, (RadioService.state == RadioService.OFF ? "تشغيل " : "إيقاف ") + RadioService.NAME);
            rv.setOnClickPendingIntent(id, RadioService.pressLater(c));
            if (side) dateTall = spread * 0.65f; else tall = spread * 0.758f;
        }

        // the longest the countdown gets before the next prayer, in either kind of digits
        String digits = left >= 36000000L ? "\u2212٠٠:٠٠:٠٠" : "\u2212٠:٠٠:٠٠", latin = digits.replace('٠', '0');
        float digitW = Math.max(wide(digits, true), wide(latin, true));
        float d = Math.min(mid * 0.95f / digitW, tall * (dates ? 0.5f : 0.667f) / 1.05f);
        float lab = Math.min(mid * 0.95f / wide(title, false), Math.min(17f, tall * (dates ? 0.25f : 0.333f) / LINE));
        float used = d * 1.05f * (dates ? 2f : 1.5f);
        if (side) {
            float room = in * 0.37f - 15f;
            float b = Math.min(room / wide(hl, true), Math.min(22f, dateTall / (LINE * 2.84f)));
            float s = Math.min(room / wide(gl, false), b * 0.92f);
            rv.setImageViewBitmap(R.id.w_day, words(c, new String[]{day, hl, gl}, new float[]{s, b, s}, new int[]{SOFT, GOLD, SOFT}, 1));
            rv.setContentDescription(R.id.w_day, day + " " + hl + " " + gl);
            used = Math.max(used, LINE * (b + 2 * s));
        }
        rv.setImageViewBitmap(R.id.w_name, words(c, new String[]{title}, new float[]{lab}, new int[]{GOLD}, -1));
        rv.setContentDescription(R.id.w_name, title);
        if (dates) {
            String both = hs + " · " + gs;
            float dt = Math.min(in * 0.95f / wide(both, false), Math.min(17f, tall * 0.25f / LINE));
            rv.setImageViewBitmap(R.id.w_dates, words(c, new String[]{both}, new float[]{dt}, new int[]{SOFT}, -1));
            rv.setContentDescription(R.id.w_dates, both);
        }
        d = Math.max(13f, d);
        rv.setTextViewTextSize(R.id.w_chrono, TypedValue.COMPLEX_UNIT_DIP, d);
        // a tall widget keeps its lines together in the middle
        float k = c.getResources().getDisplayMetrics().density;
        boolean ar = java.text.DecimalFormatSymbols.getInstance().getZeroDigit() == '٠' || "ar".equals(java.util.Locale.getDefault().getLanguage());
        int up = Math.round(2f * k * d * sag(ar ? digits.replace('٠', '٣') : latin));
        rv.setViewPadding(R.id.w_chrono, 0, Math.max(0, -up), 0, Math.max(0, up));
        int px = Math.round(10f * k), py = Math.round((5f + Math.max(0f, (full - (radio ? spread : Math.max(used, 60f))) / 2f)) * k);
        rv.setViewPadding(R.id.w_root, px, py, px, py);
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
