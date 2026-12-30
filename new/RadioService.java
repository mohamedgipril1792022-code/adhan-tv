package com.gipril.adhan;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.MediaPlayer;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

/** إذاعة القرآن الكريم من القاهرة, live. The station's own stream first, a second address if it does not answer. The adhan stops it. */
public class RadioService extends Service {
    static final String NAME = "إذاعة القرآن الكريم";
    static final String[] URLS = {
        "https://service.webvideocore.net/CL1olYogIrDWvwqiIKK7eCxOS4PStqG9DuEjAr2ZjZQtvS3d4y9r0cvRhvS17SGN/a_7a4vuubc6mo8.m3u8",   // the one misrquran.gov.eg plays
        "https://stream.radiojar.com/8s5u5tpdtwzuv"};
    static final int OFF = 0, WAIT = 1, ON = 2;
    static volatile int state = OFF;
    static volatile RadioService inst;

    final Handler h = new Handler(Looper.getMainLooper());
    MediaPlayer mp;
    MediaSession ms;
    AudioManager am;
    WifiManager.WifiLock wifi;
    int url = 0, bad = 0;
    boolean held = false;   // another sound has the speaker for a moment

    final AudioManager.OnAudioFocusChangeListener focus = new AudioManager.OnAudioFocusChangeListener() {
        @Override public void onAudioFocusChange(int c) {
            if (c == AudioManager.AUDIOFOCUS_LOSS) finish();
            else if (c == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) { held = true; vol(0f); }
            else if (c == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) vol(0.25f);
            else if (c == AudioManager.AUDIOFOCUS_GAIN) { held = false; vol(1f); }
        }
    };
    final BroadcastReceiver unplugged = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { finish(); } };
    final Runnable slow = new Runnable() { @Override public void run() { again("no sound for too long"); } };
    final Runnable open = new Runnable() { @Override public void run() { open(); } };

    static Intent toggle(Context c) { return new Intent(c, RadioService.class).setAction("toggle"); }
    static void press(Context c) {
        try { if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(toggle(c)); else c.startService(toggle(c)); }
        catch (Throwable t) { android.util.Log.e("adhan-radio", "press", t); }
    }
    static PendingIntent pressLater(Context c) {
        int f = PendingIntent.FLAG_UPDATE_CURRENT | Scheduler.immutable();
        return Build.VERSION.SDK_INT >= 26 ? PendingIntent.getForegroundService(c, 41, toggle(c), f) : PendingIntent.getService(c, 41, toggle(c), f);
    }
    /** The adhan is about to play. */
    static void interrupt() { RadioService r = inst; if (r != null) r.finish(); }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        inst = this;
        am = (AudioManager) getSystemService(AUDIO_SERVICE);
        ms = new MediaSession(this, "radio");
        ms.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { }
            @Override public void onPause() { finish(); }
            @Override public void onStop() { finish(); }
        });
        ms.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, NAME).putString(MediaMetadata.METADATA_KEY_ARTIST, "بث مباشر من القاهرة")
                .putLong(MediaMetadata.METADATA_KEY_DURATION, -1).build());
        registerReceiver(unplugged, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        try {
            wifi = ((WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE)).createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "adhan:radio");
            wifi.acquire();
        } catch (Throwable t) { }
    }

    @Override public int onStartCommand(Intent in, int flags, int id) {
        Notification n = note();
        if (Build.VERSION.SDK_INT >= 29) startForeground(83, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK); else startForeground(83, n);
        if (in == null || state != OFF || AdhanService.running) { finish(); return START_NOT_STICKY; }
        if (!QUi.online(this)) { say("الإذاعة محتاجة نت. اتأكد من الإنترنت"); finish(); return START_NOT_STICKY; }
        QuranPlayService.interrupt();
        am.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        ms.setActive(true);
        url = 0; bad = 0;
        set(WAIT);
        open();
        return START_NOT_STICKY;
    }

    void say(String s) { android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_LONG).show(); }
    void vol(float v) { try { if (mp != null) mp.setVolume(v, v); } catch (Throwable t) { } }

    void open() {
        h.removeCallbacks(open); h.removeCallbacks(slow);
        drop();
        if (inst != this) return;
        try {
            final MediaPlayer p = mp = new MediaPlayer();
            p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            p.setWakeMode(this, android.os.PowerManager.PARTIAL_WAKE_LOCK);
            p.setDataSource(URLS[url]);
            p.setOnPreparedListener(new MediaPlayer.OnPreparedListener() { @Override public void onPrepared(MediaPlayer m) {
                if (p != mp) return;
                h.removeCallbacks(slow);
                if (held) vol(0f);
                m.start();
                android.util.Log.i("adhan-radio", "playing address " + url);
                set(ON);
                h.postDelayed(new Runnable() { @Override public void run() { if (p == mp) bad = 0; } }, 20000);
            } });
            p.setOnInfoListener(new MediaPlayer.OnInfoListener() { @Override public boolean onInfo(MediaPlayer m, int w, int e) {
                if (p != mp) return true;
                if (w == MediaPlayer.MEDIA_INFO_BUFFERING_START) { set(WAIT); h.removeCallbacks(slow); h.postDelayed(slow, 15000); }
                else if (w == MediaPlayer.MEDIA_INFO_BUFFERING_END) { h.removeCallbacks(slow); set(ON); }
                return true;
            } });
            p.setOnErrorListener(new MediaPlayer.OnErrorListener() { @Override public boolean onError(MediaPlayer m, int w, int e) { if (p == mp) again("error " + w + "/" + e); return true; } });
            p.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { @Override public void onCompletion(MediaPlayer m) { if (p == mp) again("the stream ended"); } });
            p.prepareAsync();
            h.postDelayed(slow, url == 0 ? 15000 : 40000);   // the second address starts slowly
        } catch (Throwable t) { again(String.valueOf(t)); }
    }

    /** The line dropped: the other address, then the first again, waiting a little longer each time, for about two minutes. */
    void again(String why) {
        android.util.Log.w("adhan-radio", "address " + url + ": " + why);
        h.removeCallbacks(slow);
        drop();
        if (++bad > 10) { say("الإذاعة مش بترد دلوقتي. جرّب كمان شوية"); finish(); return; }
        url = (url + 1) % URLS.length;
        set(WAIT);
        h.removeCallbacks(open);
        h.postDelayed(open, bad < 3 ? 500 : Math.min(15000, bad * 2000));
    }

    void drop() {
        MediaPlayer p = mp; mp = null;
        try { if (p != null) { p.reset(); p.release(); } } catch (Throwable t) { }
    }

    void set(int s) {
        boolean same = s == state;
        state = s;
        if (same) return;
        try {
            ms.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_STOP)
                    .setState(s == ON ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_BUFFERING, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f).build());
            if (s != OFF) ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(83, note());
        } catch (Throwable t) { }
        CountdownWidget.updateAll(this);
    }

    Notification note() {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel("radio", NAME, NotificationManager.IMPORTANCE_LOW);
            ch.setSound(null, null);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
            b = new Notification.Builder(this, "radio");
        } else b = new Notification.Builder(this);
        PendingIntent home = PendingIntent.getActivity(this, 42, new Intent(this, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | Scheduler.immutable());
        return b.setSmallIcon(R.drawable.ic_radio).setContentTitle(NAME).setContentText(words(state)).setContentIntent(home).setOngoing(true).setShowWhen(false)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .addAction(R.drawable.ic_pause, "إيقاف", pressLater(this))
                .setStyle(new Notification.MediaStyle().setMediaSession(ms.getSessionToken()).setShowActionsInCompactView(0)).build();
    }
    static String words(int s) { return s == ON ? "شغّالة دلوقتي" : s == WAIT ? "بتتوصّل…" : "بث مباشر من القاهرة"; }

    void finish() {
        h.removeCallbacksAndMessages(null);
        drop();
        try { am.abandonAudioFocus(focus); } catch (Throwable t) { }
        try { ms.setActive(false); } catch (Throwable t) { }
        if (state != OFF) android.util.Log.i("adhan-radio", "stopped");
        set(OFF);
        stopForeground(true);
        stopSelf();
    }

    @Override public void onDestroy() {
        if (inst == this) inst = null;
        h.removeCallbacksAndMessages(null);
        drop();
        try { unregisterReceiver(unplugged); } catch (Throwable t) { }
        try { if (wifi != null && wifi.isHeld()) wifi.release(); } catch (Throwable t) { }
        try { ms.release(); } catch (Throwable t) { }
        if (state != OFF) { state = OFF; CountdownWidget.updateAll(this); }
        super.onDestroy();
    }

    /** The strip on the phone's home page. */
    static View bar(MainActivity m, float u) {
        return bar(m, u * 0.046f, u * 0.036f, Math.round(u * 0.07f), Math.round(Math.min(m.dp(38), u * 0.1f)), m.dp(14), m.dp(4),
                HomePhone.tap(HomePhone.shape(HomePhone.ROW, 0, 0, m.dp(18)), m.dp(18)));
    }
    /** The same on the TV's home page: the remote's OK plays and stops. */
    static View barTv(MainActivity m, float u, float r) {
        return bar(m, u * 0.04f, u * 0.031f, Math.round(u * 0.06f), Math.round(u * 0.078f), Math.round(u * 0.03f), Math.round(u * 0.007f),
                QUi.bg(m, HomePhone.ROW, 0, 0, r));
    }

    static View bar(final MainActivity m, float big, float small, int k, int d, int pad, int padV, android.graphics.drawable.Drawable back) {
        final LinearLayout c = HomePhone.line(m, LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(pad, 0, pad * 5 / 7, 0);
        c.setPaddingRelative(pad, 0, pad * 5 / 7, 0);
        c.setBackground(back);
        c.addView(HomePhone.icon(m, R.drawable.ic_radio, HomePhone.GOLD), new LinearLayout.LayoutParams(k, k));
        LinearLayout two = HomePhone.line(m, LinearLayout.VERTICAL);
        two.setPadding(0, padV, 0, padV);
        two.addView(new HomePhone.Fit(m, NAME, big, Color.WHITE, true, Gravity.START), new LinearLayout.LayoutParams(-1, 0, 1.2f));
        final HomePhone.Fit sub = new HomePhone.Fit(m, words(state), small, HomePhone.SOFT, false, Gravity.START);
        two.addView(sub, new LinearLayout.LayoutParams(-1, 0, 1f));
        c.addView(two, HomePhone.weight(1f, pad * 11 / 14, pad * 4 / 7));
        final ImageView b = HomePhone.icon(m, R.drawable.ic_play, MainActivity.BG);
        int in = Math.round(d * 0.27f);
        b.setPadding(in, in, in, in);
        b.setBackground(HomePhone.shape(HomePhone.GOLD, 0, 0, d));
        c.addView(b, new LinearLayout.LayoutParams(d, d));
        c.setClickable(true); c.setFocusable(true);
        final int[] seen = {-1};
        final Runnable show = new Runnable() { @Override public void run() {
            int s = state;
            if (s == seen[0]) return;
            seen[0] = s;
            sub.setText(words(s)); sub.setTextColor(s == OFF ? HomePhone.SOFT : HomePhone.GOLD);
            b.setImageResource(s == OFF ? R.drawable.ic_play : R.drawable.ic_pause);
            c.setContentDescription((s == OFF ? "تشغيل " : "إيقاف ") + NAME);
        } };
        show.run();
        c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { press(m); } });
        c.postDelayed(new Runnable() { @Override public void run() {
            if (c.getWindowToken() == null) return;   // another page is on the screen
            show.run();
            c.postDelayed(this, 300);
        } }, 300);
        return c;
    }
}
