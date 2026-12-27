package com.gipril.adhan;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

/** The shared look of the three Quran screens and the TV home: colours, sizes, pressable shapes that show the remote's focus. */
class QUi {
    static final int BG = MainActivity.BG, DARK = Color.parseColor("#072a20"), ROW = HomePhone.ROW, SEL = Color.parseColor("#1d6b5a"),
            GOLD = HomePhone.GOLD, SOFT = HomePhone.SOFT, INK = Color.parseColor("#10201b");

    /** One size unit for the whole screen: the width on a phone, the height on a TV. */
    static float unit(Activity a) {
        float dn = a.getResources().getDisplayMetrics().density;
        if (!Ui.phone(a)) return Ui.realSize(a)[1] * 0.62f * Math.max(0.8f, Math.min(1.25f, Ui.scale(a)));
        float us = Math.max(0.75f, Math.min(1.3f, Ui.scale(a) / 1.8f)) * Math.max(0.92f, Math.min(1.12f, a.getResources().getConfiguration().fontScale));
        return Math.min(a.getResources().getDisplayMetrics().widthPixels, 520 * dn) * us;
    }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    /** Phone: ripple. TV: a thick gold ring and a lighter fill when the remote is on it. */
    static Drawable bg(Context c, int fill, int stroke, int sw, float r) {
        Drawable n = HomePhone.shape(fill, stroke, sw, r);
        if (Ui.phone(c)) return HomePhone.tap(n, r);
        boolean gold = fill == GOLD;
        Drawable f = HomePhone.shape(gold ? GOLD : Color.parseColor("#2a7d69"), gold ? Color.WHITE : GOLD, Math.max(4, dp(c, 3)), r);
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, f);
        s.addState(new int[]{android.R.attr.state_pressed}, f);
        s.addState(new int[]{}, n);
        return s;
    }
    static void press(View v, String name, View.OnClickListener l) {
        v.setContentDescription(name); v.setClickable(true); v.setFocusable(true); v.setOnClickListener(l);
    }
    static LinearLayout h(Context c) { LinearLayout l = HomePhone.line(c, LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    static LinearLayout v(Context c) { LinearLayout l = HomePhone.line(c, LinearLayout.VERTICAL); l.setGravity(Gravity.NO_GRAVITY); return l; }
    static HomePhone.Fit text(Context c, String s, float px, int color, boolean bold, int gravity) { return new HomePhone.Fit(c, s, px, color, bold, gravity); }
    static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    static LinearLayout.LayoutParams lp(int w, int h, float weight, int start) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, weight); p.setMarginStart(start); return p;
    }
    static LinearLayout.LayoutParams top(int w, int h, int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h); p.topMargin = top; return p; }
    static void set(HomePhone.Fit t, String s) { if (!s.contentEquals(t.getText())) { t.setText(s); t.requestLayout(); } }

    /** A square icon that can be pressed. */
    static ImageView btn(Context c, int res, int color, int size, int pad, String name, View.OnClickListener l) {
        ImageView i = HomePhone.icon(c, res, color);
        i.setPadding(pad, pad, pad, pad);
        i.setBackground(bg(c, Color.TRANSPARENT, 0, 0, size));
        press(i, name, l);
        i.setLayoutParams(lp(size, size));
        return i;
    }
    /** TV: buttons that sit inside a pressable row. Left goes from the row into them, right comes back to it. */
    static void inner(final View row, final View... in) {
        if (Ui.phone(row.getContext())) return;
        row.setOnKeyListener(new View.OnKeyListener() { @Override public boolean onKey(View v, int k, android.view.KeyEvent e) {
            if (k != android.view.KeyEvent.KEYCODE_DPAD_LEFT || !row.isFocused()) return false;
            if (e.getAction() == android.view.KeyEvent.ACTION_DOWN) for (View x : in) if (x.getVisibility() == View.VISIBLE) { x.requestFocus(); break; }
            return true;
        } });
        for (int i = 0; i < in.length; i++) {
            final int at = i;
            in[i].setOnKeyListener(new View.OnKeyListener() { @Override public boolean onKey(View v, int k, android.view.KeyEvent e) {
                int d = k == android.view.KeyEvent.KEYCODE_DPAD_LEFT ? 1 : k == android.view.KeyEvent.KEYCODE_DPAD_RIGHT ? -1 : 0;
                if (d == 0) return false;
                if (e.getAction() == android.view.KeyEvent.ACTION_DOWN) {
                    int j = at + d;
                    while (j >= 0 && j < in.length && in[j].getVisibility() != View.VISIBLE) j += d;
                    if (j < 0) row.requestFocus(); else if (j < in.length) in[j].requestFocus();
                }
                return true;
            } });
        }
    }
    /** The round gold button. */
    static ImageView round(Context c, int res, int size, String name, View.OnClickListener l) {
        ImageView i = HomePhone.icon(c, res, INK);
        int p = Math.round(size * 0.26f);
        i.setPadding(p, p, p, p);
        i.setBackground(bg(c, GOLD, 0, 0, size));
        press(i, name, l);
        i.setLayoutParams(lp(size, size));
        return i;
    }
    /** A pill with an optional icon at its start. The text is child 0 or 1: tag it with pillText. */
    static LinearLayout pill(Context c, int icon, String s, float u, boolean on, View.OnClickListener l) {
        LinearLayout b = h(c);
        b.setGravity(Gravity.CENTER);
        float r = u * 0.2f;
        b.setBackground(bg(c, on ? GOLD : Color.TRANSPARENT, on ? GOLD : 0xaaffd54f, Math.max(2, dp(c, 1)), r));
        b.setPadding(Math.round(u * 0.036f), Math.round(u * 0.008f), Math.round(u * 0.036f), Math.round(u * 0.012f));
        int is = Math.round(u * 0.044f);
        if (icon != 0) b.addView(HomePhone.icon(c, icon, on ? INK : GOLD), lp(is, is));
        HomePhone.Fit t = text(c, s, u * 0.042f, on ? INK : Color.WHITE, on, Gravity.CENTER);
        b.addView(t, lp(-2, -2, 0, icon != 0 ? Math.round(u * 0.014f) : 0));
        b.setTag(t);
        b.setMinimumHeight(Math.round(u * 0.105f));
        press(b, s, l);
        return b;
    }
    static void pillText(LinearLayout b, String s) { set((HomePhone.Fit) b.getTag(), s); b.setContentDescription(s); }

    /** The dark bar on top: a back arrow and the title. More buttons are added at its end by the screen. */
    static LinearLayout header(final Activity a, String title, float u) {
        LinearLayout b = h(a);
        boolean ph = Ui.phone(a);
        b.setBackgroundColor(DARK);
        int[] rs = Ui.realSize(a);
        int side = ph ? Math.round(u * 0.02f) : Math.round(rs[0] * 0.05f);
        b.setPadding(side, ph ? 0 : Math.round(rs[1] * 0.035f), side, 0);
        int s = Math.round(u * 0.13f);
        b.addView(btn(a, R.drawable.ic_back, SOFT, s, Math.round(s * 0.27f), "رجوع", new View.OnClickListener() { @Override public void onClick(View v) { a.onBackPressed(); } }));
        b.addView(text(a, title, u * 0.058f, GOLD, true, Gravity.START), lp(0, s, 1f, Math.round(u * 0.01f)));
        return b;
    }
    static Drawable dock(Context c, float r) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(DARK); d.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        return d;
    }
    /** Thin progress line filled from the right. */
    static class Line extends View {
        float f; final android.graphics.Paint p = new android.graphics.Paint(1);
        Line(Context c) { super(c); }
        void set(float x) { if (x != f) { f = x; invalidate(); } }
        @Override protected void onDraw(android.graphics.Canvas c) {
            float w = getWidth(), h = getHeight(), r = h / 2;
            p.setColor(0x33ffffff); c.drawRoundRect(0, 0, w, h, r, r, p);
            if (f > 0) { p.setColor(GOLD); c.drawRoundRect(Math.min(w - h, w - w * Math.min(1f, f)), 0, w, h, r, r, p); }
        }
    }
    /** False only when the device says there is no connection at all. */
    static boolean online(Context c) {
        try {
            android.net.NetworkInfo n = ((android.net.ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE)).getActiveNetworkInfo();
            return n != null && n.isConnected();
        } catch (Throwable t) { return true; }
    }
    static String ayat(int n) { return MainActivity.arNum("" + n) + (n >= 3 && n <= 10 ? " آيات" : " آية"); }
}
