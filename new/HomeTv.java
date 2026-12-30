package com.gipril.adhan;

import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

/** sajo-adhan-hometv: the TV home. Right: the Kaaba photo with the next prayer. Left: the day's prayers and the Quran cards.
 *  Editing a time opens in place of the photo, so the page never scrolls. */
class HomeTv {
    static String focus = null;   // the control the remote was on, restored after every rebuild

    static void build(final MainActivity m) {
        PrayerTimes.loadOffsets(m);
        final double[] loc = Scheduler.loc(m);
        final long[] t = PrayerTimes.today(loc[0], loc[1]);
        final long[] nx = Scheduler.next(m);
        int[] rs = Ui.realSize(m);
        final float H = rs[1] * Math.min(1f, m.screenPct() / 100f) * 0.92f, u = H * Math.max(0.85f, Math.min(1.15f, Ui.scale(m)));
        final int gap = Math.round(H * 0.013f);
        final float r = H * 0.028f;
        if (HomePhone.photo == null) HomePhone.load(m);

        m.box.setPadding(70, 4, 70, 4);   // the frame around the page already keeps clear of the TV's cut edges
        LinearLayout page = HomePhone.line(m, LinearLayout.HORIZONTAL);
        m.box.addView(page, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout side = QUi.v(m), list = QUi.v(m);
        page.addView(side, HomePhone.weight(0.74f, 0, 0));
        page.addView(list, HomePhone.weight(1f, gap * 3, 0));

        // ---- the photo, or the editor ----
        final int ed = m.expanded;
        LinearLayout hero = HomePhone.line(m, LinearLayout.VERTICAL);
        final HomePhone.Fit[] tmRef = new HomePhone.Fit[6];
        if (ed < 0) {
            hero.setBackground(new HomePhone.Hero());
            hero.setClipToOutline(true);
            final float rr = r;
            hero.setOutlineProvider(new android.view.ViewOutlineProvider() { @Override public void getOutline(View v, android.graphics.Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), rr); } });
            hero.setPadding(gap, 0, gap, 0);
            final HomePhone.Fit h1 = QUi.text(m, "الصلاة الجاية", u * 0.044f, Color.WHITE, false, Gravity.CENTER);
            final HomePhone.Fit h2 = QUi.text(m, PrayerTimes.NAMES[(int) nx[1]], u * 0.135f, HomePhone.GOLD, true, Gravity.CENTER);
            final HomePhone.Fit h3 = QUi.text(m, HomePhone.time(nx[0]) + " · " + HomePhone.left(nx[0]), u * 0.048f, Color.WHITE, false, Gravity.CENTER);
            for (HomePhone.Fit x : new HomePhone.Fit[]{h1, h2, h3}) { x.setShadowLayer(H * 0.008f, 0, H * 0.002f, Color.BLACK); hero.addView(x, QUi.lp(-1, -2)); }
            h3.postDelayed(new Runnable() { @Override public void run() {
                if (h3.getWindowToken() == null) return;
                if (System.currentTimeMillis() >= nx[0]) { if (m.expanded < 0) m.build(); return; }
                QUi.set(h3, HomePhone.time(nx[0]) + " · " + HomePhone.left(nx[0]));
                h3.postDelayed(this, 5000);
            } }, 5000);
        } else hero.setBackground(HomePhone.shape(Color.parseColor("#0f4a3c"), QUi.GOLD, Math.max(2, m.dp(1)), r));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, 0, 1f);
        side.addView(hero, hp);

        // the Quran radio; the editor needs its room
        if (ed < 0) side.addView(key(RadioService.barTv(m, u, r), "radio"), QUi.top(-1, Math.round(H * 0.118f), gap));

        LinearLayout two = HomePhone.line(m, LinearLayout.HORIZONTAL);
        boolean warn = !m.overlayOk() || !m.batteryOk() || Updater.available(m);
        String who = Voices.label(m, Voices.selected(m)).replaceAll("\\s*\\([^)]*\\)\\s*$", "");
        two.addView(key(QUi.pill(m, R.drawable.ic_mic, who, u * 0.78f, false, new View.OnClickListener() { @Override public void onClick(View v) { m.startActivity(new Intent(m, VoiceActivity.class)); } }), "المؤذن"), HomePhone.weight(1.5f, 0, 0));
        two.addView(key(QUi.pill(m, R.drawable.ic_gear, warn ? "الإعدادات ●" : "الإعدادات", u * 0.78f, false, new View.OnClickListener() { @Override public void onClick(View v) { m.tab = 2; m.build(); } }), "settings"), HomePhone.weight(1f, gap, 0));
        side.addView(two, QUi.top(-1, Math.round(H * 0.085f), gap));

        // ---- the prayers ----
        for (int i = 0; i < 6; i++) {
            final int pi = i;
            boolean next = i == (int) nx[1], sun = i == 1;
            int col = next ? HomePhone.GOLD : sun ? HomePhone.SOFT : Color.WHITE, ico = next ? HomePhone.GOLD : HomePhone.SOFT;
            float sz = u * (sun ? 0.032f : 0.043f);
            LinearLayout row = HomePhone.line(m, LinearLayout.HORIZONTAL);
            row.setPadding(gap * 3, 0, gap, 0);
            row.setPaddingRelative(gap * 3, 0, gap, 0);
            row.setBackground(HomePhone.shape(next ? QUi.SEL : sun ? Color.parseColor("#0f4a3c") : HomePhone.ROW, HomePhone.GOLD, next ? Math.max(3, m.dp(1)) : 0, r * 0.8f));
            row.addView(QUi.text(m, PrayerTimes.NAMES[i] + (!sun && Voices.hasOwn(m, i) ? " 🎙" : ""), sz, col, next, Gravity.START), HomePhone.weight(1f, 0, 0));
            HomePhone.Fit tm = QUi.text(m, HomePhone.time(next ? nx[0] : t[i]), sz, col, next, Gravity.CENTER);
            tmRef[i] = tm;
            row.addView(tm, HomePhone.weight(0.9f, 0, 0));
            int vw = Math.round(H * 0.2f), pw = Math.round(H * 0.095f), is = Math.round(H * 0.042f);
            if (sun) row.addView(new View(m), QUi.lp(vw + pw + gap, 1));
            else {
                final LinearLayout vol = HomePhone.line(m, LinearLayout.HORIZONTAL);
                int v0 = Scheduler.volume(m, i);
                final ImageView vi = HomePhone.icon(m, HomePhone.volIcon(v0), ico);
                final HomePhone.Fit vt = QUi.text(m, HomePhone.volName(v0), u * 0.031f, ico, false, Gravity.START);
                vol.addView(vi, QUi.lp(is, is));
                vol.addView(vt, QUi.lp(-2, -2, 0, gap));
                vol.setBackground(QUi.bg(m, Color.TRANSPARENT, 0, 0, r * 0.7f));
                QUi.press(vol, "vol" + i, new View.OnClickListener() { @Override public void onClick(View x) {
                    int cur = Scheduler.volume(m, pi), nv = cur == 2 ? 1 : cur == 1 ? 0 : 2;
                    Scheduler.prefs(m).edit().putInt("vol" + pi, nv).apply();
                    vi.setImageResource(HomePhone.volIcon(nv)); QUi.set(vt, HomePhone.volName(nv));
                } });
                LinearLayout.LayoutParams vp = QUi.lp(vw, -1); vp.topMargin = vp.bottomMargin = gap / 2;
                row.addView(key(vol, "vol" + i), vp);
                ImageView pen = HomePhone.icon(m, R.drawable.ic_pen, ico);
                int pp = (pw - is) / 2;
                pen.setPadding(pp, 0, pp, 0);
                pen.setBackground(QUi.bg(m, Color.TRANSPARENT, 0, 0, r * 0.7f));
                QUi.press(pen, "pen" + i, new View.OnClickListener() { @Override public void onClick(View x) { m.expanded = m.expanded == pi ? -2 : pi; m.build(); } });
                LinearLayout.LayoutParams ep = QUi.lp(pw, -1, 0, gap); ep.topMargin = ep.bottomMargin = gap / 2;
                row.addView(key(pen, "pen" + i), ep);
            }
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, 0, sun ? 0.62f : 1f);
            if (i > 0) rp.topMargin = gap;
            list.addView(row, rp);
        }

        // ---- the Quran ----
        String first = "المؤذن";
        if (Scheduler.prefs(m).getBoolean("quranTab", true)) {
            LinearLayout q = HomePhone.line(m, LinearLayout.HORIZONTAL);
            String[] qn = {MainActivity.TILE_READ, MainActivity.TILE_LISTEN, MainActivity.TILE_LEARN};
            int[] qi = {R.drawable.ic_read, R.drawable.ic_listen, R.drawable.ic_learn};
            final Class<?>[] qc = {MushafActivity.class, QuranActivity.class, LearnSurahsActivity.class};
            for (int i = 0; i < 3; i++) {
                final int k = i;
                LinearLayout tl = HomePhone.line(m, LinearLayout.VERTICAL);
                tl.setPadding(gap, gap, gap, gap);
                tl.setBackground(QUi.bg(m, HomePhone.ROW, 0, 0, r));
                tl.addView(HomePhone.icon(m, qi[i], HomePhone.GOLD), new LinearLayout.LayoutParams(-1, 0, 1.2f));
                tl.addView(QUi.text(m, qn[i], u * 0.034f, Color.WHITE, false, Gravity.CENTER), new LinearLayout.LayoutParams(-1, 0, 1f));
                QUi.press(tl, qn[i], new View.OnClickListener() { @Override public void onClick(View v) { m.startActivity(new Intent(m, qc[k])); } });
                q.addView(key(tl, qn[i]), HomePhone.weight(1f, i == 0 ? 0 : gap, 0));
            }
            LinearLayout.LayoutParams qp = new LinearLayout.LayoutParams(-1, 0, 1.45f);
            qp.topMargin = gap;
            list.addView(q, qp);
            first = qn[0];
        }

        View want = null;
        if (ed >= 0) {
            hero.setPadding(gap * 2, gap * 2, gap * 2, gap * 2);
            hero.addView(QUi.text(m, "تعديل وقت " + PrayerTimes.NAMES[ed], u * 0.052f, HomePhone.GOLD, true, Gravity.CENTER), QUi.lp(-1, -2));
            LinearLayout pn = m.editPanel(ed, tmRef[ed]);
            hero.addView(pn, QUi.top(-1, -2, gap));
            LinearLayout ok = QUi.pill(m, R.drawable.ic_ok, "تمام", u * 0.8f, false, new View.OnClickListener() { @Override public void onClick(View v) { focus = "pen" + ed; m.expanded = -2; m.build(); } });
            hero.addView(ok, QUi.top(-2, Math.round(H * 0.08f), gap * 2));
            want = ok;
        }
        android.util.Log.i("adhan-ui", "hometv H=" + H + " edit=" + ed + " focus=" + focus);
        if (want == null) want = find(m.box, focus);
        if (want == null) want = find(m.box, first);
        final View w = want;
        if (w != null) { w.requestFocus(); w.post(new Runnable() { @Override public void run() { if (m.getCurrentFocus() == null || m.getCurrentFocus() == m.svRef) w.requestFocus(); } }); }
    }

    /** Names a control so the remote can come back to it. */
    static View key(View v, final String k) {
        v.setTag(R.id.home_key, k);
        v.setOnFocusChangeListener(new View.OnFocusChangeListener() { @Override public void onFocusChange(View x, boolean on) { if (on) focus = k; } });
        return v;
    }
    static View find(View v, String k) {
        if (k == null || v == null) return null;
        if (k.equals(v.getTag(R.id.home_key))) return v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View f = find(((ViewGroup) v).getChildAt(i), k); if (f != null) return f; }
        return null;
    }
}
