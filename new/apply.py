# The redesigned Quran screens and TV home (Dec 2026). Runs after the older patches in build.yml, on the unpacked source.
# Every edit must find its place exactly as many times as expected, otherwise the build stops.
import io, os, shutil, sys
HERE = os.path.dirname(os.path.abspath(__file__))
SRC = "android/app/src/main/"
J = SRC + "java/com/gipril/adhan/"
rd = lambda p: io.open(p, encoding="utf-8").read()
def wr(p, s): io.open(p, "w", encoding="utf-8").write(s)
def edit(fn, pairs):
    s = rd(J + fn)
    for k, x in enumerate(pairs):
        old, new, n = x if len(x) == 3 else (x[0], x[1], 1)
        if s.count(old) != n: sys.exit("%s #%d: found %d, expected %d: %s" % (fn, k, s.count(old), n, old[:90]))
        s = s.replace(old, new)
    wr(J + fn, s)
def span(fn, a, b, new):
    s = rd(J + fn)
    if s.count(a) != 1: sys.exit("%s: span start %d times: %s" % (fn, s.count(a), a))
    i = s.index(a); j = s.find(b, i)
    if j < 0: sys.exit("%s: span end missing: %s" % (fn, b))
    wr(J + fn, s[:i] + new + s[j:])
part = lambda n: rd(os.path.join(HERE, n))

for f in ("QUi.java", "MushafBar.java", "HomeTv.java"): shutil.copy(os.path.join(HERE, f), J + f)
os.makedirs(SRC + "assets", exist_ok=True)
for f in ("amiri_quran.ttf", "amiri_quran-OFL.txt"): shutil.copy(os.path.join(HERE, f), SRC + "assets/" + f)
os.makedirs(SRC + "res/values", exist_ok=True)
wr(SRC + "res/values/sajo_ids.xml", '<resources><item type="id" name="home_key" /></resources>')
S, F = 'android:strokeColor="#ffffffff" android:strokeWidth="1.9" android:strokeLineCap="round" android:strokeLineJoin="round"', ' android:fillColor="#ffffffff"'
ICONS = {
 "back": ("M9,5l7,7 -7,7", S), "mark": ("M6,3h12v18l-6,-5 -6,5z", S), "menu": ("M4,7h16M4,12h16M4,17h16", S),
 "play": ("M8,4l12,8 -12,8z", S + F), "pause": ("M7,5h3v14h-3zM14,5h3v14h-3z", S + F),
 "prev": ("M6,5l9,7 -9,7zM18,5v14", S + F), "next": ("M18,5l-9,7 9,7zM6,5v14", S + F),
 "rep": ("M4,12a8,8 0 0 1 14,-5l2,2M20,4v5h-5M20,12a8,8 0 0 1 -14,5l-2,-2M4,20v-5h5", S),
 "dl": ("M12,4v11M7,11l5,5 5,-5M5,20h14", S), "ok": ("M4,12l5,6L20,6", S), "close": ("M6,6l12,12M18,6L6,18", S),
 "search": ("M4.5,11a6.5,6.5 0 1,0 13,0a6.5,6.5 0 1,0 -13,0M16,16l5,5", S), "wait": ("M7,3h10M7,21h10M8,3v4l4,5 4,-5V3M8,21v-4l4,-5 4,5v4", S),
 "grid": ("M4,4h6v6H4zM14,4h6v6h-6zM4,14h6v6H4zM14,14h6v6h-6z", S),
}
for k, (d, st) in ICONS.items():
    wr(SRC + "res/drawable/ic_%s.xml" % k, '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:pathData="%s" %s /></vector>' % (d, st))

# ---- home ----
edit("HomePhone.java", [
 ("        if (photo == null) try {\n            BitmapFactory.Options o = new BitmapFactory.Options();\n            o.inSampleSize = W > 1200 ? 1 : 2; o.inPreferredConfig = Bitmap.Config.RGB_565; o.inScaled = false;\n            photo = BitmapFactory.decodeResource(m.getResources(), R.drawable.slide1, o);\n        } catch (Throwable e) { android.util.Log.w(\"adhan-ui\", \"hero: \" + e); }\n",
  "        if (photo == null) load(m);\n"),
 ("    static String time(long ms) {\n",
  "    static void load(Context c) {\n        try {\n            BitmapFactory.Options o = new BitmapFactory.Options();\n            o.inSampleSize = Ui.phone(c) && c.getResources().getDisplayMetrics().widthPixels > 1200 ? 1 : 2; o.inPreferredConfig = Bitmap.Config.RGB_565; o.inScaled = false;\n            photo = BitmapFactory.decodeResource(c.getResources(), R.drawable.slide1, o);\n        } catch (Throwable e) { android.util.Log.w(\"adhan-ui\", \"hero: \" + e); }\n    }\n\n    static String time(long ms) {\n"),
])
edit("MainActivity.java", [
 ("            buildMainPhone(); return;\n        }\n",
  "            buildMainPhone(); return;\n        }\n        try { HomeTv.build(this); return; }\n        catch (Throwable t) { Log.e(\"adhan-ui\", \"hometv\", t); box.removeAllViews(); }\n"),
])

# ---- the ayah player ----
edit("AyahAudio.java", [
 ("    static String label(String p) {\n",
  "    /** Reciters offered ayah by ayah. مصطفى إسماعيل is left out: the source has no files for most surahs. البنا has one recording there, so it is listed once. */\n"
  "    static final String[] PICK = {\"minshawi_r1\", \"minshawi_r2\", \"abdulbasit_r1\", \"abdulbasit_r3\", \"husary_r1\", \"husary_r2\", \"banna_r1\", \"tablawi_r1\", \"ajmi_r1\", \"afasy_r1\", \"qatami_r1\", \"ydosari_r1\"};\n"
  "    static String okPack(String p) { if (\"banna_r2\".equals(p)) return \"banna_r1\"; for (String x : PICK) if (x.equals(p)) return p; return \"minshawi_r1\"; }\n"
  "    /** An ayah is in the player, playing or paused, so it can go on from where it stopped. */\n"
  "    static boolean loaded() { AyahAudio i = inst; return i != null && i.mp != null && i.mpReady; }\n"
  "    static void unload() { AyahAudio i = inst; if (i != null && !playing) { i.releaseCur(); i.releasePre(); } }\n"
  "    static void toggleRepeat(Context c) { repeat = !repeat; AyahAudio i = inst; if (i != null) { i.refreshUi(); if (!repeat && playing) i.preloadNext(surah, ayah); } }\n"
  "    static int[] near(int s, int a, int d) {\n        a += d;\n        if (a < 1) { if (s > 1) { s--; a = ayahs(s); } else a = 1; }\n        else if (a > ayahs(s)) { if (s < 114) { s++; a = 1; } else a = ayahs(s); }\n        return new int[]{s, a};\n    }\n"
  "    static String label(String p) {\n        if (\"banna_r1\".equals(p)) return \"محمود علي البنا\";\n"),
 ("            surah = s; ayah = v;\n            if (!playing) preparePre(s, v);\n", "            if (!playing) { if (mp == null) { surah = s; ayah = v; } preparePre(s, v); }\n"),
 ("            if (!playing) repeat = false;\n", ""),
 ("    void step(int d) {\n", "    void step(int d) {\n        startFg();\n"),
 ("new Intent(this, MushafActivity.class),", "new Intent(this, MushafActivity.class).putExtra(\"surah\", surah).putExtra(\"ayah\", ayah),"),
 ("    int gen = 0, errCount = 0;\n", "    int gen = 0, errCount = 0;\n    String errTag = \"\"; int errN = 0;\n"),
 ("                    if (errCount < 1) { errCount++; h.postDelayed(new Runnable() { public void run() { play(fs, fa); } }, 600); }\n"
  "                    else h.postDelayed(new Runnable() { public void run() { skipAfter(fs, fa); } }, 400);\n",
  "                    errN = tag.equals(errTag) ? errN + 1 : 1; errTag = tag;\n"
  "                    if (errN < 2) h.postDelayed(new Runnable() { public void run() { if (m == mp) play(fs, fa); } }, 600);\n"
  "                    else {\n                        errTag = \"\"; releaseCur();\n"
  "                        android.widget.Toast.makeText(AyahAudio.this, \"التلاوة محتاجة نت. اتأكد من الإنترنت ودوس تشغيل\", android.widget.Toast.LENGTH_LONG).show();\n                    }\n"),
])
edit("AyahAudio.java", [("                mp.setDataSource(url(pack, s, a));\n", "                if (!QUi.online(this)) { noNet(); surah = s; ayah = a; return; }\n                mp.setDataSource(url(pack, s, a));\n"),
 ("    void skipOn() {\n", "    void skipOn() {\n"),
 ("    void pause() {\n", "    void noNet() {\n        releaseCur(); playing = false; refreshUi();\n        android.widget.Toast.makeText(this, \"التلاوة محتاجة نت. اتأكد من الإنترنت ودوس تشغيل\", android.widget.Toast.LENGTH_LONG).show();\n    }\n\n    void pause() {\n")])
m = rd(SRC + "AndroidManifest.xml")
if "ACCESS_NETWORK_STATE" not in m: wr(SRC + "AndroidManifest.xml", m.replace("    <application", '    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />\n    <application', 1))
if "ACCESS_NETWORK_STATE" not in rd(SRC + "AndroidManifest.xml"): sys.exit("manifest")
s = rd(J + "AyahAudio.java")
if "surah = s; ayah = a;" not in s: sys.exit("AyahAudio startNow")
# the ayah that is being loaded is the current one, also when it fails to load
edit("AyahAudio.java", [("        gen++; curTag = tag; startedAt = now; errCount = 0;\n", "        gen++; curTag = tag; startedAt = now; errCount = 0; surah = s; ayah = a;\n")])
edit("MushafDlService.java", [("startForeground(80,", "startForeground(83,", 2), ("notify(80,", "notify(83,", 2)])

# ---- «اقرأ المصحف» ----
edit("MushafActivity.java", [
 (",102,122,142,", ",102,121,142,"), (",182,202,222,", ",182,201,222,"),
 ("    static int juzOf(int pg) {",
  "    static final int[] JUZ_AT = {1001,2142,2253,3093,4024,4148,5082,6111,7088,8041,9093,11006,12053,15001,17001,18075,21001,23001,25021,27056,29046,33031,36028,39032,41047,46001,51031,58001,67001,78001};\n    static int juzOf(int pg) {"),
 ("        int[] f = firstOfPage(target);\n", "        int[] f = tab == 0 ? new int[]{w + 1, 1} : new int[]{JUZ_AT[w] / 1000, JUZ_AT[w] % 1000};\n"),
 ("    boolean tvRead() { return readPos && !Ui.phone(this); }", "    MushafBar bar;   // phone: the bars above and under the page\n    boolean tvRead() { return readPos; }"),
 ("        if (es > 0) { shownS = es;", "        manualPick = es > 0 && !(AyahAudio.playing && AyahAudio.surah == es);\n        if (es > 0) { shownS = es;"),
 ("        if (!tv0) root.addView(bPage, pl);\n", ""),
 ("        root.addView(abar, abl);\n",
  "        if (tv0) root.addView(abar, abl);\n        else {\n            bar = new MushafBar(this, root);\n            zl.bottomMargin = bar.dockH + (int) (10 * dn); zb.setLayoutParams(zl);\n            hl.bottomMargin = bar.dockH + (int) (16 * dn); hud.setLayoutParams(hl);\n        }\n"),
 ("\"لمسة تشغّل من الآية، ضغطة مطوّلة تحط «وقفت هنا»\");\n", "\"\");\n            if (!tv0) Toast.makeText(this, \"ضغطة مطوّلة على الآية تحط علامة «وقفتي»\", Toast.LENGTH_LONG).show();\n"),
 ("AyahAudio.pack = sp.getString(\"ayah_pack\", \"minshawi_r1\");", "AyahAudio.pack = AyahAudio.okPack(sp.getString(\"ayah_pack\", \"minshawi_r1\"));"),
 ("hdown = e.getY() < 56 * dn && !dlg; }", "hdown = bar == null && e.getY() < 56 * dn && !dlg; }"),
 ("        page = Math.max(1, Math.min(604, page + dir));\n        saveReadPage();\n", "        page = Math.max(1, Math.min(604, page + dir));\n        saveReadPage(); handTurn();\n        if (bar != null) bar.sync();\n"),
 ("            public void run() { page = page + d; load(); }\n", "            public void run() { page = page + d; handTurn(); load(); }\n"),
 ("    void nudge(int d) {\n",
  "    /** The reader turned the page himself: play now starts from what he sees, and the recitation does not pull him back. */\n"
  "    void handTurn() {\n        if (readPos) return;\n"
  "        if (AyahAudio.playing && QuranPages.pageOf(AyahAudio.surah, AyahAudio.ayah) == page) { manualPick = false; return; }\n"
  "        manualPick = true;\n"
  "        if (shownS <= 0 || QuranPages.pageOf(shownS, shownA) != page) { int[] f = firstOfPage(page); shownS = f[0]; shownA = f[1]; }\n    }\n\n    void nudge(int d) {\n"),
 ("        if (!AyahAudio.playing && mode == 0 && warmedPage != page && shownS > 0) {\n", "        if (!readPos && !AyahAudio.playing && mode == 0 && warmedPage != page && shownS > 0) {\n"),
 ("if (p >= 1 && p <= 604) { page = p; load(); }", "if (p >= 1 && p <= 604) { page = p; handTurn(); load(); }"),
 ("Toast.makeText(this, \"مفيش علامة\", Toast.LENGTH_SHORT).show(); return; }\n        page = p; load();\n", "Toast.makeText(this, \"مفيش علامة لسه. اضغط مطوّل على الآية اللي وقفت عندها\", Toast.LENGTH_LONG).show(); return; }\n        page = p; handTurn(); load();\n"),
 ("        boolean audioPos = live && !tvRead();\n", "        boolean audioPos = live && !tvRead() && (AyahAudio.playing || (AyahAudio.loaded() && !manualPick));\n"),
 ("        if (!tvRead()) {\n            if (live && !manualPick &&", "        if (bar != null) h.post(new Runnable() { public void run() { bar.sync(); } });\n        if (!tvRead()) {\n            if (live && !manualPick &&"),
 ("        if (Ui.phone(this)) ((android.widget.FrameLayout.LayoutParams) bPage.getLayoutParams()).bottomMargin = (mode == 1 ? 118 : 52) * dpx;\n", ""),
 ("        if (phone) ((android.widget.FrameLayout.LayoutParams) stage.getLayoutParams()).bottomMargin = 74 * dpx;\n",
  "        if (bar != null) {\n            android.widget.FrameLayout.LayoutParams sl = (android.widget.FrameLayout.LayoutParams) stage.getLayoutParams();\n            sl.topMargin = bar.topH; sl.bottomMargin = bar.dockH; stage.setLayoutParams(sl); bar.sync();\n        }\n"),
 ("            if (!(cx1 - cx0 > 10) || !(cy1 - cy0 > 10))",
  "            // the surah name and the basmala are printed above its first ayah: keep them inside the frame\n"
  "            if (!sparse) { cy0 = vby; cy1 = vby + vbh; }\n"
  "            else for (double[] o : ones) if (o[1] <= minY + 1) cy0 = Math.max(vby, o[1] - pitch * (o[0] == 1 || o[0] == 9 ? 1.3 : 2.2));\n"
  "            if (!(cx1 - cx0 > 10) || !(cy1 - cy0 > 10))"),
 ("double f = sparse ? (noBesm ? 2.15 : 3.25)", "double f = sparse ? (noBesm ? 1.2 : 2.1)"),
 ("                double hgt = pitch * 1.15 / ch * 100.0;\n", "                double hgt = pitch * (sparse ? 0.85 : 1.15) / ch * 100.0;\n"),
 ("    void loadB(final int my) {\n", "    void loadB(final int my) {\n        layerOk.put(web, false);   // the printed page is no longer in this layer\n"),
 ("        if (bSura != null) bSura.setText(\"سورة \" + QuranActivity.SURAH[firstOfPage(page)[0] - 1]);\n", "        if (bSura != null) bSura.setText(\"سورة \" + QuranActivity.SURAH[spot()[0] - 1]);\n", 2),
 ("(Ui.phone(this) ? \"<div id='hd'>", "(false ? \"<div id='hd'>", 2),
 ("            + \"<div id='ft'>\" + arDigits(pg) + \"</div></div><script>\"\n", "            + (bar != null ? \"\" : \"<div id='ft'>\" + arDigits(pg) + \"</div>\") + \"</div><script>\"\n"),
])
# the remote on the mushaf page
edit("MushafActivity.java", [
 ("    View barFirst() { return tvRead() ? bNow : bPrev; }\n",
  "    View barFirst() { return barOrder()[0]; }\n\n"
  "    /** Down on the page: the page scrolls while there is more of it below (enlarged text), then the bar gets the remote. */\n"
  "    void pageDown() {\n"
  "        final int st = Math.max(120, Math.round(web.getHeight() * 0.55f));\n"
  "        web.evaluateJavascript(\"(function(){var w=document.getElementById('w');if(!w||!window.scrollStep)return 0;var b=w.scrollTop;scrollStep(\" + st + \");return w.scrollTop-b>2?1:0;})()\", new android.webkit.ValueCallback<String>() {\n"
  "            @Override public void onReceiveValue(String v) { if (!\"1\".equals(v)) focusV(barFirst()); }\n        });\n    }\n"),
 ("    View[] barOrder() {\n        if (tvRead()) return new View[]{bNow, bSura, bPage, bJuz, zin, zout};\n        return new View[]{bPrev, bPlay, bNext, bRep, bNow, bSura, bPage, bJuz, zin, zout};\n",
  "    View[] barOrder() {\n        java.util.ArrayList<View> o = new java.util.ArrayList<>();\n        for (View v : new View[]{bPrev, bPlay, bNext, bRep, bNow, bSura, bPage, bJuz, zin, zout}) if (v != null && v.getVisibility() == View.VISIBLE) o.add(v);\n        return o.toArray(new View[0]);\n"),
 ("            if (k == KeyEvent.KEYCODE_DPAD_UP) {\n                return true;\n            }\n", "            if (k == KeyEvent.KEYCODE_DPAD_UP) {\n                if (e.getAction() == KeyEvent.ACTION_DOWN) scrollPage(-1);\n                return true;\n            }\n"),
 ("                if (e.getAction() == KeyEvent.ACTION_DOWN) focusV(barFirst());\n", "                if (e.getAction() == KeyEvent.ACTION_DOWN) pageDown();\n"),
 ("        if (onZoom && k == KeyEvent.KEYCODE_DPAD_LEFT && fo == zin) {\n            if (e.getAction() == KeyEvent.ACTION_DOWN) focusV(zout);\n            return true;\n        }\n        if (onZoom && k == KeyEvent.KEYCODE_DPAD_RIGHT && fo == zout) {\n            if (e.getAction() == KeyEvent.ACTION_DOWN) focusV(zin);\n            return true;\n        }\n", ""),
 ("        it.add(\"رقم الصفحة\"); ac.add(1);\n", "        it.add(\"رقم الصفحة\"); ac.add(1);\n        if (!Ui.phone(this)) { it.add(\"وقفت هنا (الصفحة دي)\"); ac.add(6); }   // no long press on a remote\n"),
 ("else if (a == 5) dlMenu();\n", "else if (a == 5) dlMenu(); else if (a == 6) markPage();\n"),
 ("    void gotoMark() {\n", "    void markPage() {\n        int[] f = selS > 0 && QuranPages.pageOf(selS, selA) == page ? new int[]{selS, selA} : firstOfPage(page);\n        sp.edit().putInt(\"mk_s\", f[0]).putInt(\"mk_a\", f[1]).putInt(\"mk_p\", page).apply();\n        web.evaluateJavascript(\"mark(\" + f[0] + \",\" + f[1] + \")\", null);\n        Toast.makeText(this, \"وقفت هنا: سورة \" + QuranActivity.SURAH[f[0] - 1] + \" آية \" + arDigits(f[1]), Toast.LENGTH_SHORT).show();\n    }\n\n    void gotoMark() {\n"),
])
span("MushafActivity.java", "    void playPause() {\n", "    /** Only a reading visit moves the reading page;", '''    void playPause() {
        if (AyahAudio.playing) { AyahAudio.send(this, "toggle"); return; }
        if (AyahAudio.loaded() && QuranPages.pageOf(AyahAudio.surah, AyahAudio.ayah) == page && (!manualPick || (shownS == AyahAudio.surah && shownA == AyahAudio.ayah))) {
            manualPick = false;
            AyahAudio.send(this, "toggle");   // go on from where it stopped
            return;
        }
        int[] f = shownS > 0 && QuranPages.pageOf(shownS, shownA) == page ? new int[]{shownS, shownA} : firstOfPage(page);
        manualPick = false;
        playFrom(f[0], f[1]);
    }

    void stepAyah(int d) {
        if (AyahAudio.playing || (AyahAudio.loaded() && !manualPick)) { manualPick = false; AyahAudio.send(this, d > 0 ? "next" : "prev"); return; }
        int[] at = spot(), n = AyahAudio.near(at[0], at[1], d);
        manualPick = false;
        playFrom(n[0], n[1]);
    }

    /** The surah and ayah the bars talk about: the recited one, else the picked one, else the first on the page. */
    int[] spot() {
        if (!readPos && (AyahAudio.playing || (AyahAudio.loaded() && !manualPick)) && QuranPages.pageOf(AyahAudio.surah, AyahAudio.ayah) == page) return new int[]{AyahAudio.surah, AyahAudio.ayah};
        if (shownS > 0 && QuranPages.pageOf(shownS, shownA) == page) return new int[]{shownS, shownA};
        return firstOfPage(page);
    }

''')
span("MushafActivity.java", "    void reciterPicker() {\n", "    boolean night()", '''    void reciterPicker() {
        final String[] ids = AyahAudio.PICK;
        String[] it = new String[ids.length];
        int cur = 0;
        for (int i = 0; i < ids.length; i++) { it[i] = AyahAudio.label(ids[i]).replace(" (حفص)", "").replaceAll("\\\\s*\\\\(\\\\d+kbps\\\\)", ""); if (ids[i].equals(AyahAudio.pack)) cur = i; }
        AlertDialog ad = new AlertDialog.Builder(this).setTitle("القارئ (آية آية)").setSingleChoiceItems(it, cur, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                AyahAudio.setPack(MushafActivity.this, ids[w]);
                sp.edit().putString("ayah_pack", ids[w]).apply();
                d.dismiss();
                if (AyahAudio.playing) AyahAudio.startFrom(MushafActivity.this, AyahAudio.surah, AyahAudio.ayah);
                else { AyahAudio.unload(); warmedPage = -1; }
                syncPlayer();
            }
        }).setNegativeButton("إغلاق", null).create();
        ad.show();
        Ui.tvDialog(ad);
        dlg = true; ad.setOnDismissListener(new DialogInterface.OnDismissListener() { public void onDismiss(DialogInterface d) { dlg = false; } });
    }

''')

# ---- «اسمع المصحف» ----
edit("QuranPlayService.java", [
 ("    public static volatile boolean playing = false;\n", "    public static volatile boolean playing = false;\n    public static volatile String error = null;   // why the last surah stopped, shown on the screen\n"),
 ("        pid = p; cur = Math.max(1, Math.min(114, n));\n", "        pid = p; cur = Math.max(1, Math.min(114, n)); error = null;\n"),
 ("@Override public boolean onError(MediaPlayer m, int w, int e) { shutdown(); return true; } });", "@Override public boolean onError(MediaPlayer m, int w, int e) { fail(); return true; } });"),
 ("            mp.prepareAsync();\n        } catch (Throwable t) { shutdown(); }\n", "            mp.prepareAsync();\n            final MediaPlayer mine = mp;\n            new android.os.Handler(getMainLooper()).postDelayed(new Runnable() { @Override public void run() { if (mp == mine && !prepared) fail(); } }, 25000);\n        } catch (Throwable t) { fail(); }\n"),
 ("            else mp.setDataSource(QuranService.BASE", "            else if (!QUi.online(this)) { fail(); return; }\n            else mp.setDataSource(QuranService.BASE"),
 ("    boolean next(int d) {\n",
  "    void fail() {\n        boolean here = false;\n        try { here = QuranService.file(this, pid, cur).length() > 1000; } catch (Throwable t) { }\n"
  "        error = title() + (here ? \": الملف مش راضي يشتغل. امسحه وحمّله تاني\" : \" محتاجة نت. اتأكد من الإنترنت، أو حمّلها عشان تشتغل من غيره\");\n"
  "        android.widget.Toast.makeText(this, error, android.widget.Toast.LENGTH_LONG).show();\n        shutdown();\n    }\n\n    boolean next(int d) {\n"),
])
span("QuranActivity.java", "    @Override protected void onCreate(android.os.Bundle b) {\n", "    @Override protected void onResume()", part("Quran_ui.txt"))
span("QuranActivity.java", "    void refresh() {\n", "    void openMushaf(int n) {", part("Quran_refresh.txt"))
edit("QuranActivity.java", [
 ("CustomRec.remove(QuranActivity.this, id); pid = null; build(); return; }\n                refresh();\n", "CustomRec.remove(QuranActivity.this, id); pid = null; build(); return; }\n                haveS = new boolean[115]; DONE.remove(id); BYTES.remove(id); statsAt = 0; refresh(); kickStats();\n"),
 ("setTitle(\"حذف الباك؟\")", "setTitle(\"حذف السور المتحمّلة للقارئ ده؟\")"),
])

# ---- «تعلم المصحف» ----
span("LearnSurahsActivity.java", "    @Override protected void onCreate(Bundle b) {\n", "    int dp(int v)", part("Learn_list.txt"))
edit("LearnSurahsActivity.java", [
 ("                .create();\n        dlg.show();\n", "                .setCancelable(false)\n                .create();\n        dlg.show();\n"),
 ("            int ok = 0, failed = 0;\n", "            int ok = 0, failed = 0;\n            final boolean text = LearnActivity.textsOf(LearnSurahsActivity.this, surah) != null;   // the ayat too, so the surah opens without internet\n"),
 ("                try { dlg.dismiss(); } catch (Throwable t) { }\n", "                try { dlg.dismiss(); } catch (Throwable t) { }\n                marks();\n"),
 ("(failf == 0 ? (\"السورة اتحمّلت — \"", "(failf == 0 && text ? (\"السورة اتحمّلت بالنص والصوت — \""),
 ("تحمّل السورة كلها للاستماع بدون نت؟", "تحمّل السورة كلها، النص والصوت، عشان تشتغل من غير نت؟"),
])
span("LearnActivity.java", "    void buildUi() {\n", "    ScrollView sv;\n", part("Learn_ui.txt"))
span("LearnActivity.java", "    void render() {\n", "    @Override public void onBackPressed()", part("Learn_play.txt"))
edit("LearnActivity.java", [
 ("static final Map<Integer, String[]> CACHE = new HashMap<Integer, String[]>();", "static final Map<Integer, String[][]> CACHE = new HashMap<Integer, String[][]>();"),
 ("    String[] texts = null;\n", "    String[] texts = null, plain = null;   // mushaf spelling, and everyday spelling for the search\n"),
 ("        b.setBackground(Ui.boxBg(this, dp(14)));\n", "        b.setBackground(Ui.boxBg(this, dp(14)));\n        b.setMinWidth(0); b.setMinimumWidth(0);\n        b.setPadding(dp(gridTab && label.matches(\"[0-9]+\") ? 2 : 14), dp(4), dp(gridTab && label.matches(\"[0-9]+\") ? 2 : 14), dp(4));\n"),
 ("        Button x = small(\"✕\");\n", "        Button x = small(\"✕\");\n        closeB = x;\n"),
 ("        panel.setVisibility(View.VISIBLE);\n", "        panel.setVisibility(View.VISIBLE);\n        behind.setDescendantFocusability(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS);   // the remote stays inside the panel\n"),
 ("else if (!grid && listBox.getChildCount() > 0) { listBox.getChildAt(0).requestFocus(); }", "else if (!grid && listBox.getChildCount() > 0) { listBox.getChildAt(listBox.getChildCount() >= total ? Math.max(0, Math.min(listBox.getChildCount() - 1, ayah - 1)) : 0).requestFocus(); }"),
 ("        if (panel != null) panel.setVisibility(View.GONE);\n", "        if (panel != null) panel.setVisibility(View.GONE);\n        behind.setDescendantFocusability(android.view.ViewGroup.FOCUS_BEFORE_DESCENDANTS);\n"),
 ("if (gridBtn != null) gridBtn.requestFocus();", "if (spot != null) spot.requestFocus();"),
 ("else hit = norm(txt).contains(nq);", "else hit = norm(txt).contains(nq) || (plain != null && i <= plain.length && norm(plain[i - 1]).contains(nq));"),
 ("            int n = Integer.parseInt(nq);\n", "            int n = nq.length() > 4 ? 0 : Integer.parseInt(nq);\n"),
 ("        card.addView(psearch, plp);\n",
  "        psearch.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);\n"
  "        psearch.setOnEditorActionListener(new TextView.OnEditorActionListener() { @Override public boolean onEditorAction(TextView v, int id, android.view.KeyEvent e) {\n"
  "            if (e != null && e.getAction() != android.view.KeyEvent.ACTION_DOWN) return true;\n"
  "            String q = norm(psearch.getText().toString());\n            if (q.matches(\"[0-9]+\")) searchOrJump(q);\n            return true;\n        } });\n        card.addView(psearch, plp);\n"),
])
edit("LearnActivity.java", [("        body.setLineSpacing(best * 0.2f, 1f);\n", "        body.setLineSpacing(best * 0.2f, 1f);\n        sv.setFocusable(best <= minPx * 1.02f);   // the remote stops on the text only when it is long enough to scroll\n")])
edit("Licenses.java", [("            + \"• التلاوات الصوتية:", "            + \"• خط الآيات في «تعلم المصحف»: Amiri Quran — مشروع الخط الأميري، رخصة SIL OFL 1.1\\n\"\n            + \"https://github.com/aliftype/amiri\\n\\n\"\n            + \"• التلاوات الصوتية:")])
print("new screens applied")

# ---- prayer times worked out on the device (before the online table arrives) ----
# They used to be rounded up, with one more minute on noon, so they ran a minute after the published table. Now they are the same minutes as the online table.
edit("PrayerTimes.java", [
 ("        double decl = sun(jd + t)[0];\n        double angle = -Math.toDegrees(Math.atan(1.0 / (factor",
  "        double decl = sun(jd + t + 1)[0];   // the published tables take the shadow from the next day's sun\n        double angle = -Math.toDegrees(Math.atan(1.0 / (factor"),
 ("            if (i == 2) t += 1.0 / 60; // Dhuhr + 1 minute\n            // round up to the next minute, like printed timetables\n            long ms = b + (long) (Math.ceil(t * 60.0 - 1e-6) * 60000.0);\n",
  "            // to the nearest minute, like the published tables\n            long ms = b + (long) (Math.floor(t * 60.0 + 0.5) * 60000.0);\n"),
 ("        Calendar base = Calendar.getInstance(TZ);\n        base.clear();\n        base.set(year, month - 1, day, 0, 0, 0);\n        long b = base.getTimeInMillis();\n",
  "        long b = c.getTimeInMillis() - 12 * 3600000L;   // from noon: the day summer time starts has no midnight, and counting from it put every prayer an hour late\n"),
])
print("prayer times applied")

# ---- the phone widget: the dates beside the countdown ----
for f, d in (("CountdownWidget.java", J), ("widget_countdown.xml", SRC + "res/layout/")):
    if not os.path.exists(d + f): sys.exit("widget: %s is not where it was" % f)
    shutil.copy(os.path.join(HERE, f), d + f)
print("widget applied")

# ---- another place, another table: the saved table is used only for the place it was fetched for (it used to serve 30 km around, so picking a city changed nothing for up to a week) ----
edit("Timetable.java", [
 ("        if (Math.abs(lat - LAT) > 0.3 || Math.abs(lng - LNG) > 0.3) return null;\n", "        if (!near(lat, lng)) return null;   // worked out on the device meanwhile, to the same minutes\n"),
 ("    /** Minutes-of-day for the 6 prayers", "    static boolean near(double lat, double lng) { return Math.abs(lat - LAT) <= 0.01 && Math.abs(lng - LNG) <= 0.01; }\n\n    /** Minutes-of-day for the 6 prayers"),
 ("        boolean stale = f == 0 || now - f > WEEK;\n", "        double[] at = Scheduler.loc(app);\n        boolean stale = f == 0 || now - f > WEEK || !near(at[0], at[1]);\n"),
])
print("timetable applied")

# ---- the Quran radio, live: a strip on the phone's home page and a button in the taller widget ----
shutil.copy(os.path.join(HERE, "RadioService.java"), J + "RadioService.java")
wr(SRC + "res/drawable/ic_radio.xml", '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:pathData="M4,9h16v11H4zM7,9L17,4M7.5,14.5a2.5,2.5 0 1,0 5,0a2.5,2.5 0 1,0 -5,0M15.5,12.5h2M15.5,16.5h2" %s /></vector>' % S)
m = rd(SRC + "AndroidManifest.xml"); k = '        <service android:name=".QuranPlayService"'
if m.count(k) != 1: sys.exit("radio: manifest")
wr(SRC + "AndroidManifest.xml", m.replace(k, '        <service android:name=".RadioService" android:exported="false" android:foregroundServiceType="mediaPlayback" />\n' + k))
edit("AdhanService.java", [("        QuranPlayService.interrupt();", "        RadioService.interrupt();\n        QuranPlayService.interrupt();")])
edit("HomePhone.java", [("        // ---- the Quran ----\n", "        add(box, RadioService.bar(m, u), edit, 54, 0.74f, side, 8, m);\n\n        // ---- the Quran ----\n")])
print("radio applied")
