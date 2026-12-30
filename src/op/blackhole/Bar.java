package op.blackhole;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.service.notification.StatusBarNotification;
import android.telephony.TelephonyManager;
import android.text.format.DateFormat;
import android.view.View;
import android.os.PowerManager;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The status bar on Black Hole's own screens: time and apps with news on the left, signal and battery on the right. */
final class Bar extends View {
    private static final List<Bar> all = new ArrayList<>();
    private final float U;
    private final Paint t = new Paint(Style.TEXT), q = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Drawable> news = new ArrayList<>(), signs = new ArrayList<>();
    private final Drawable wifi, bolt;
    private String time = "";
    private float shown;
    private int level = 100, waves = -1, bars = -1;
    private boolean plugged, saver;

    Bar(Context c, float U, boolean clock) {
        super(c);
        this.U = U;
        shown = clock ? 1 : 0;
        wifi = icon(R.drawable.i_wifi);
        bolt = icon(R.drawable.i_bolt);
        t.setTypeface(Style.firm);
        t.setTextSize(14 * U);
        t.setColor(-1);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    private Drawable icon(int id) { Drawable d = getResources().getDrawable(id, null).mutate(); d.setTint(ink); return d; }

    private int ink = -1;
    void ink(int c) { if (c == ink) return; ink = c; t.setColor(c); wifi.setTint(c); bolt.setTint(c); for (Drawable d : signs) d.setTint(c); invalidate(); }

    /** How much of the time shows. On Home the big clock already tells it. */
    void clock(float a) { if (Math.abs(a - shown) > .004f || a != shown && (a == 0 || a == 1)) { shown = a; invalidate(); } }

    private final BroadcastReceiver heard = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())) { level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / Math.max(1, i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)); plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0; }
            read();
        }
    };

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        all.add(this);
        IntentFilter f = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        for (String a : new String[]{Intent.ACTION_TIME_TICK, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, PowerManager.ACTION_POWER_SAVE_MODE_CHANGED, Intent.ACTION_AIRPLANE_MODE_CHANGED, WifiManager.RSSI_CHANGED_ACTION, WifiManager.NETWORK_STATE_CHANGED_ACTION, WifiManager.WIFI_STATE_CHANGED_ACTION, AudioManager.RINGER_MODE_CHANGED_ACTION, "android.app.action.INTERRUPTION_FILTER_CHANGED", "android.bluetooth.adapter.action.STATE_CHANGED", "android.net.conn.CONNECTIVITY_CHANGE"}) f.addAction(a);
        getContext().registerReceiver(heard, f);
        read();
        news();
    }

    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); all.remove(this); try { getContext().unregisterReceiver(heard); } catch (RuntimeException e) { /* was never on */ } }

    /** While a notification pops up, Android shows its own icons up there as well. Ours make room until it is gone. */
    private static String pop;
    private static final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    private static final Runnable back = () -> { pop = null; for (Bar b : new ArrayList<>(all)) b.room(1); };
    private android.animation.ValueAnimator room;

    static void aside(String key, boolean stays) { pop = key; for (Bar b : new ArrayList<>(all)) b.room(0); ui.removeCallbacks(back); ui.postDelayed(back, stays ? 60000 : 5700); }

    static void gone(String key) { if (key.equals(pop)) { ui.removeCallbacks(back); ui.postDelayed(back, 350); } }

    private void room(float to) {
        if (room != null) room.cancel();
        room = android.animation.ValueAnimator.ofFloat(getTransitionAlpha(), to).setDuration(160);
        room.addUpdateListener(a -> setTransitionAlpha((float) a.getAnimatedValue()));
        room.start();
    }

    static void tell() { for (Bar b : new ArrayList<>(all)) b.news(); }

    private void news() {
        news.clear();
        Set<String> apps = new LinkedHashSet<>();
        for (StatusBarNotification s : Notes.list()) {
            if (!s.isClearable() || !apps.add(s.getPackageName()) || news.size() == 4) continue;
            Drawable d = Notes.small(getContext(), s);
            if (d != null) news.add(d);
        }
        invalidate();
    }

    private void read() {
        Context c = getContext().getApplicationContext();
        time = DateFormat.format(DateFormat.is24HourFormat(c) ? "HH:mm" : "h:mm", new java.util.Date()).toString();
        PowerManager pw = c.getSystemService(PowerManager.class);
        saver = pw != null && pw.isPowerSaveMode();
        waves = bars = -1;
        signs.clear();
        try {
            WifiManager w = c.getSystemService(WifiManager.class);
            android.net.ConnectivityManager m = c.getSystemService(android.net.ConnectivityManager.class);
            android.net.NetworkCapabilities n = m.getNetworkCapabilities(m.getActiveNetwork());
            if (n != null && n.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) && w.getConnectionInfo() != null) waves = WifiManager.calculateSignalLevel(w.getConnectionInfo().getRssi(), 4);
        } catch (RuntimeException e) { /* not allowed here */ }
        boolean flight = android.provider.Settings.Global.getInt(c.getContentResolver(), "airplane_mode_on", 0) != 0;
        try { TelephonyManager p = c.getSystemService(TelephonyManager.class); if (!flight && p.getSimState() == TelephonyManager.SIM_STATE_READY) bars = Build.VERSION.SDK_INT >= 28 && p.getSignalStrength() != null ? p.getSignalStrength().getLevel() : 0; } catch (RuntimeException e) { /* no phone part */ }
        if (flight) signs.add(icon(R.drawable.i_flight));
        try {
            if (c.getSystemService(android.app.NotificationManager.class).getCurrentInterruptionFilter() > 1) signs.add(icon(R.drawable.i_quiet));
            else if (c.getSystemService(AudioManager.class).getRingerMode() != AudioManager.RINGER_MODE_NORMAL) signs.add(icon(R.drawable.i_vibrate));
            android.bluetooth.BluetoothAdapter b = android.bluetooth.BluetoothAdapter.getDefaultAdapter();
            if (b != null && b.isEnabled()) signs.add(icon(R.drawable.i_bt));
        } catch (RuntimeException e) { /* leave them out */ }
        setContentDescription(time + ", battery " + level + " percent" + (plugged ? ", charging" : saver ? ", battery saver on" : "") + (waves >= 0 ? ", Wi-Fi connected" : ""));
        invalidate();
    }

    private void put(Canvas c, Drawable d, float x, float s, float a) { float y = getHeight() / 2f / U; d.setAlpha(Math.round(255 * a)); d.setBounds(Math.round(x * U), Math.round((y - s / 2) * U), Math.round((x + s) * U), Math.round((y + s / 2) * U)); d.draw(c); }

    @Override protected void onDraw(Canvas c) {
        float y = getHeight() / 2f, base = y - (t.ascent() + t.descent()) / 2, x = 28;
        if (shown > 0) { t.setAlpha(Math.round(255 * shown)); c.drawText(time, x * U, base, t); x += (t.measureText(time) / U + 7) * shown; }
        /* The middle stays free for the camera. */
        for (Drawable d : news) { if (x + 15 > 146) break; d.setTint(ink); put(c, d, x, 15, .92f); x += 20; }
        x = 332;
        RectF o = new RectF((x - 23.25f) * U, y - 5.25f * U, (x - .75f) * U, y + 5.25f * U);
        q.setColor(ink);
        q.setStyle(Paint.Style.STROKE);
        q.setStrokeWidth(1.5f * U);
        c.drawRoundRect(o, 3.25f * U, 3.25f * U, q);
        q.setStyle(Paint.Style.FILL);
        /* Green while charging, yellow while saving, red when nearly empty. On a pale wallpaper the same colours, darker. */
        boolean pale = (ink & 255) < 128;
        int green = pale ? 0xff15803d : 0xff5ee08a;
        q.setColor(plugged ? green : saver ? pale ? 0xffa16207 : 0xffffd23f : level <= 15 ? pale ? 0xffb91c1c : 0xffff6b5e : ink);
        o.inset(2.2f * U, 2.2f * U);
        o.right = o.left + o.width() * Math.max(.08f, level / 100f);
        c.drawRoundRect(o, 1.8f * U, 1.8f * U, q);
        String s = level + "%";
        t.setAlpha(255);
        x -= 31 + t.measureText(s) / U;
        c.drawText(s, x * U, base, t);
        x -= 7;
        if (plugged) { bolt.setTint(green); put(c, bolt, x - 17, 17, 1); x -= 24; }
        if (bars >= 0) { q.setColor(ink); for (int i = 0; i < 4; i++) { q.setAlpha(i < bars ? 255 : 80); float l = (x - 15 + i * 4) * U; c.drawRoundRect(new RectF(l, y + (5 - 2.6f * (i + 1)) * U, l + 2.4f * U, y + 5 * U), U, U, q); } x -= 21; }
        if (waves >= 0) { put(c, wifi, x - 16, 16, waves == 0 ? .5f : 1); x -= 21; }
        for (Drawable d : signs) { if (x - 15 < 216) break; put(c, d, x - 14, 14, .9f); x -= 19; }
    }
}
