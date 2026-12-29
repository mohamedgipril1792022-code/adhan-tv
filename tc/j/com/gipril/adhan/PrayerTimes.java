package com.gipril.adhan;

import java.util.Calendar;
import java.util.TimeZone;

/** Prayer times, Egyptian General Authority of Survey method (Fajr 19.5, Isha 17.5, Asr standard). */
public class PrayerTimes {
    public static final String[] NAMES = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
    public static final TimeZone TZ = TimeZone.getTimeZone("Africa/Cairo");

    public static final String[] CITIES = {"القاهرة", "الجيزة", "الإسكندرية", "المنصورة", "طنطا", "أسيوط", "الأقصر", "أسوان", "بورسعيد", "السويس", "شرم الشيخ",
        "القليوبية (بنها)", "البحيرة (دمنهور)", "كفر الشيخ", "دمياط", "الشرقية (الزقازيق)", "المنوفية (شبين الكوم)", "الإسماعيلية", "الفيوم", "بني سويف", "المنيا", "سوهاج", "قنا", "الوادي الجديد (الخارجة)", "مرسى مطروح", "شمال سيناء (العريش)", "جنوب سيناء (الطور)", "البحر الأحمر (الغردقة)"};
    public static final double[][] COORDS = {
        {30.0444, 31.2357}, {30.0131, 31.2089}, {31.2001, 29.9187}, {31.0409, 31.3785}, {30.7865, 31.0004},
        {27.1809, 31.1837}, {25.6872, 32.6396}, {24.0889, 32.8998}, {31.2653, 32.3019}, {29.9668, 32.5498}, {27.9158, 34.3300},
        {30.4660, 31.1848}, {31.0341, 30.4682}, {31.1107, 30.9388}, {31.4165, 31.8133}, {30.5877, 31.5020}, {30.5972, 30.9876},
        {30.5965, 32.2715}, {29.3084, 30.8428}, {29.0661, 31.0994}, {28.1099, 30.7503}, {26.5591, 31.6957}, {26.1551, 32.7160},
        {25.4390, 30.5586}, {31.3543, 27.2373}, {31.1316, 33.7984}, {28.2410, 33.6222}, {27.2579, 33.8116}};

    public static int nearest(double lat, double lng) {
        int best = 0; double bd = 1e18;
        for (int i = 0; i < COORDS.length; i++) {
            double dy = COORDS[i][0] - lat, dx = (COORDS[i][1] - lng) * Math.cos(Math.toRadians(lat));
            double d = dy * dy + dx * dx;
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }

    static double dsin(double d) { return Math.sin(Math.toRadians(d)); }
    static double dcos(double d) { return Math.cos(Math.toRadians(d)); }
    static double dtan(double d) { return Math.tan(Math.toRadians(d)); }
    static double fixAngle(double a) { a = a - 360.0 * Math.floor(a / 360.0); return a; }
    static double fixHour(double a) { a = a - 24.0 * Math.floor(a / 24.0); return a; }

    static double julian(int y, int m, int d) {
        if (m <= 2) { y -= 1; m += 12; }
        double A = Math.floor(y / 100.0);
        double B = 2 - A + Math.floor(A / 4.0);
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + B - 1524.5;
    }

    double jd, lat, lng;

    double[] sun(double j) {
        double D = j - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * D);
        double q = fixAngle(280.459 + 0.98564736 * D);
        double L = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g));
        double e = 23.439 - 0.00000036 * D;
        double RA = Math.toDegrees(Math.atan2(dcos(e) * dsin(L), dcos(L))) / 15.0;
        RA = fixHour(RA);
        double eqt = q / 15.0 - RA;
        double decl = Math.toDegrees(Math.asin(dsin(e) * dsin(L)));
        return new double[]{decl, eqt};
    }

    double midDay(double t) { return fixHour(12 - sun(jd + t)[1]); }

    double angleTime(double angle, double t, boolean ccw) {
        double decl = sun(jd + t)[0];
        double noon = midDay(t);
        double x = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat));
        double h = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, x)))) / 15.0;
        return noon + (ccw ? -h : h);
    }

    double asrTime(double factor, double t) {
        double decl = sun(jd + t + 1)[0];   // the published tables take the shadow from the next day's sun
        double angle = -Math.toDegrees(Math.atan(1.0 / (factor + dtan(Math.abs(lat - decl)))));
        return angleTime(angle, t, false);
    }

    /** Returns epoch millis for Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha on the given Cairo-local day. */
    public static long[] compute(int city, int year, int month, int day) {
        return compute(COORDS[city][0], COORDS[city][1], year, month, day);
    }

    /** Manual per-prayer adjustment in milliseconds (signed), loaded from settings. */
    public static volatile long[] OFFS_MS = new long[6];
    public static boolean hasSeconds() { for (long o : OFFS_MS) if (o % 60000L != 0) return true; return false; }

    public static void loadOffsets(android.content.Context c) {
        long[] o = new long[6];
        for (int i = 0; i < 6; i++) o[i] = 1000L * c.getSharedPreferences("adhan", android.content.Context.MODE_PRIVATE).getInt("off" + i, 0);
        OFFS_MS = o;
        Timetable.load(c);
    }

    public static String offsetLabel(long ms) {
        if (ms == 0) return "بدون تعديل";
        long s = Math.abs(ms) / 1000;
        return (ms > 0 ? "+" : "-") + (s / 3600) + " س " + ((s % 3600) / 60) + " د " + (s % 60) + " ث";
    }

    public static long[] compute(double lat, double lng, int year, int month, int day) {
        PrayerTimes p = new PrayerTimes();
        p.lat = lat;
        p.lng = lng;
        p.jd = julian(year, month, day) - p.lng / (15.0 * 24.0);
        Calendar c = Calendar.getInstance(TZ);
        c.clear();
        c.set(year, month - 1, day, 12, 0, 0);
        double tz = TZ.getOffset(c.getTimeInMillis()) / 3600000.0;
        double[] h = new double[6];
        h[0] = p.angleTime(19.5, 5.0 / 24, true);
        h[1] = p.angleTime(0.833, 6.0 / 24, true);
        h[2] = p.midDay(12.0 / 24);
        h[3] = p.asrTime(1, 13.0 / 24);
        h[4] = p.angleTime(0.833, 18.0 / 24, false);
        h[5] = p.angleTime(17.5, 18.0 / 24, false);
        long[] out = new long[6];
        long b = c.getTimeInMillis() - 12 * 3600000L;   // from noon: the day summer time starts has no midnight, and counting from it put every prayer an hour late
        for (int i = 0; i < 6; i++) {
            double t = fixHour(h[i] + tz - p.lng / 15.0);
            // to the nearest minute, like the published tables
            long ms = b + (long) (Math.floor(t * 60.0 + 0.5) * 60000.0);
            int[] tt = Timetable.lookup(lat, lng, year, month, day);
            if (tt != null) ms = b + tt[i] * 60000L;
            out[i] = ms + OFFS_MS[i];
        }
        return out;
    }

    public static long[] today(double lat, double lng) {
        Calendar c = Calendar.getInstance(TZ);
        return compute(lat, lng, c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    public static long[] today(int city) {
        Calendar c = Calendar.getInstance(TZ);
        return compute(city, c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }
}
