package com.gipril.adhan;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Phone: the bars above and under the mushaf page. The reading visit has no player at all; the visit opened
 *  from «اسمع المصحف» on a surah has one. */
class MushafBar {
    final MushafActivity m;
    final LinearLayout top, dock, surah, juz, pg;
    LinearLayout who;
    HomePhone.Fit info;
    ImageView play, rep, textMode;
    final int topH, dockH;

    MushafBar(final MushafActivity m, FrameLayout root) {
        this.m = m;
        final float u = QUi.unit(m);
        int s = Math.round(u * 0.125f), p = Math.round(s * 0.26f), g = Math.round(u * 0.02f);
        topH = Math.round(u * 0.145f);
        top = QUi.h(m);
        top.setBackgroundColor(QUi.DARK);
        top.setPadding(g / 2, 0, g / 2, 0);
        top.addView(QUi.btn(m, R.drawable.ic_back, QUi.SOFT, s, p, "رجوع", new View.OnClickListener() { public void onClick(View v) { m.finish(); } }));
        surah = QUi.pill(m, 0, "", u, false, new View.OnClickListener() { public void onClick(View v) { m.index(0); } });
        juz = QUi.pill(m, 0, "", u, false, new View.OnClickListener() { public void onClick(View v) { m.index(1); } });
        top.addView(surah, QUi.lp(0, -2, 1.25f, g / 2));
        top.addView(juz, QUi.lp(0, -2, 1f, g));
        top.addView(QUi.btn(m, R.drawable.ic_mark, QUi.GOLD, s, p, "وقفتي", new View.OnClickListener() { public void onClick(View v) { m.gotoMark(); } }));
        top.addView(QUi.btn(m, R.drawable.ic_menu, Color.WHITE, s, p, "القايمة", new View.OnClickListener() { public void onClick(View v) { m.menu(); } }));
        root.addView(top, new FrameLayout.LayoutParams(-1, topH, Gravity.TOP));

        dock = QUi.v(m);
        dock.setBackground(QUi.dock(m, u * 0.05f));
        dock.setPadding(g * 2, 0, g * 2, 0);
        LinearLayout r1 = QUi.h(m);
        pg = QUi.pill(m, 0, "", u, false, new View.OnClickListener() { public void onClick(View v) { m.pagePrompt(); } });
        textMode = QUi.btn(m, R.drawable.ic_read, QUi.SOFT, s, p, "نص مريح", new View.OnClickListener() { public void onClick(View v) { m.mode = m.mode == 0 ? 1 : 0; m.load(); } });
        int rowH = Math.round(u * 0.15f);
        if (m.readPos) {
            r1.addView(pg, QUi.lp(-2, -2));
            info = QUi.text(m, "", u * 0.04f, QUi.SOFT, false, Gravity.CENTER);
            r1.addView(info, QUi.lp(0, -2, 1f, g));
            r1.addView(textMode);
            dock.addView(r1, QUi.lp(-1, rowH));
            dockH = rowH;
        } else {
            who = QUi.pill(m, R.drawable.ic_mic, "", u, false, new View.OnClickListener() { public void onClick(View v) { m.reciterPicker(); } });
            r1.addView(who, QUi.lp(-2, -2));
            info = QUi.text(m, "", u * 0.04f, QUi.SOFT, false, Gravity.CENTER);
            r1.addView(info, QUi.lp(0, -2, 1f, 0));
            r1.addView(pg, QUi.lp(-2, -2));
            dock.addView(r1, QUi.lp(-1, rowH));
            LinearLayout r2 = QUi.h(m);
            r2.setGravity(Gravity.CENTER);
            rep = QUi.btn(m, R.drawable.ic_rep, QUi.SOFT, s, p, "تكرار الآية", new View.OnClickListener() { public void onClick(View v) { AyahAudio.toggleRepeat(m); sync(); } });
            r2.addView(rep);
            View b1 = QUi.btn(m, R.drawable.ic_prev, Color.WHITE, s, p, "الآية السابقة", new View.OnClickListener() { public void onClick(View v) { m.stepAyah(-1); } });
            r2.addView(b1, QUi.lp(s, s, 0, g * 2));
            int big = Math.round(u * 0.165f);
            play = QUi.round(m, R.drawable.ic_play, big, "تشغيل", new View.OnClickListener() { public void onClick(View v) { m.playPause(); } });
            r2.addView(play, QUi.lp(big, big, 0, g * 2));
            View b2 = QUi.btn(m, R.drawable.ic_next, Color.WHITE, s, p, "الآية التالية", new View.OnClickListener() { public void onClick(View v) { m.stepAyah(1); } });
            r2.addView(b2, QUi.lp(s, s, 0, g * 2));
            r2.addView(textMode, QUi.lp(s, s, 0, g * 2));
            int h2 = big + g * 2;
            dock.addView(r2, QUi.lp(-1, h2));
            dockH = rowH + h2;
        }
        root.addView(dock, new FrameLayout.LayoutParams(-1, dockH, Gravity.BOTTOM));
    }

    int lastPlay = -1, lastRep = -1, lastMode = -1;
    /** Called on every page change and by the player tick; touches a view only when its value changed. */
    void sync() {
        int[] at = m.spot();
        QUi.pillText(surah, "سورة " + QuranActivity.SURAH[at[0] - 1]);
        QUi.pillText(juz, "الجزء " + MushafActivity.arDigits(MushafActivity.juzOf(m.page)));
        QUi.pillText(pg, "صفحة " + MushafActivity.arDigits(m.page) + " من ٦٠٤");
        if (lastMode != m.mode) { lastMode = m.mode; textMode.setColorFilter(m.mode == 1 ? QUi.GOLD : QUi.SOFT); textMode.setContentDescription(m.mode == 1 ? "صفحة المصحف" : "نص مريح"); }
        if (m.readPos) { QUi.set(info, m.selA > 0 && QuranPages.pageOf(m.selS, m.selA) == m.page ? "آية " + MushafActivity.arDigits(m.selA) : ""); return; }
        QUi.pillText(who, m.shortReciter().replace("محمد صديق ", "").replace("عبد الباسط عبد الصمد", "عبد الباسط"));
        QUi.set(info, AyahAudio.playing && AyahAudio.basmalaOnAir ? "البسملة" : "آية " + MushafActivity.arDigits(at[1]));
        int pl = AyahAudio.playing ? 1 : 0, rp = AyahAudio.repeat ? 1 : 0;
        if (pl != lastPlay) { lastPlay = pl; play.setImageResource(pl == 1 ? R.drawable.ic_pause : R.drawable.ic_play); play.setContentDescription(pl == 1 ? "إيقاف مؤقت" : "تشغيل"); }
        if (rp != lastRep) { lastRep = rp; rep.setColorFilter(rp == 1 ? QUi.GOLD : QUi.SOFT); rep.setContentDescription(rp == 1 ? "تكرار الآية: مفعّل" : "تكرار الآية: مغلق"); }
    }
}
