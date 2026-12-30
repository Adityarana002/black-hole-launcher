package op.blackhole;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.service.notification.StatusBarNotification;
import android.util.TypedValue;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The lock screen. It is shown on top of Android's own one and never takes its place: a PIN, pattern, password,
 * finger or face is still asked for and checked by Android, so nothing gets less safe.
 */
public final class Lock extends Activity implements Choreographer.FrameCallback {
    static Lock live;
    private static Runnable after;
    static long leftAt;
    /** While Android asks for the PIN. */
    static boolean asking;
    Sky sky() { return sky; }
    static boolean seen() { return live != null && live.visible; }

    private Geo geo;
    private float U;
    private Sky sky;
    private Root root;
    private Bar bar;
    private Parts.Clock clock;
    private TextView line, hint;
    private final Fx.Swirl swirl = new Fx.Swirl();
    private final java.util.List<float[]> waves = new java.util.ArrayList<>();
    private float peek = .5f;
    private long shownAt;
    private LinearLayout pill;
    private Panel.Icon padlock, torch, camera;
    private Switches sw;
    /** The flight through the hole: 0 to 1, or -1. from: how big the hole was when you let go. */
    private float dive = -1, from;
    private boolean landed;
    private boolean visible, ticking, plugged, leaving, still, dragging;
    private long last, wake, born;
    private float energy = 1, time = 3, z = 60, zv, pull, pullV, charge = .8f, chargeTo = .8f, pulse, lv, len;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Crash.watch(this);
        asking = false;
        live = this;
        born = android.os.SystemClock.uptimeMillis();
        /* The theme calls this screen see-through only so that Android doesn't put an opening page in front of it. It is not: nothing behind it may show. */
        if (Build.VERSION.SDK_INT >= 31) setTranslucent(false);
        if (Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true); else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
        Style.own(getWindow());
        Style.load(this);
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(m);
        U = Math.min(m.widthPixels, m.heightPixels) / 360f;
        geo = new Geo(Math.max(m.widthPixels, m.heightPixels) / U);
        z = geo.homeZ;
        sw = new Switches(this);
        root = new Root(this);
        sky = new Sky(this, geo);
        root.addView(sky, new FrameLayout.LayoutParams(-1, -1));
        clock = put(new Parts.Clock(this, geo, U), 0, 0, 360, geo.ch + 60);
        padlock = put(new Panel.Icon(this, R.drawable.i_lock, 22), 168, 166 + geo.pad, 24, 24);
        pill = new LinearLayout(this);
        pill.setGravity(Gravity.CENTER);
        put(pill, 40, 190 + geo.pad, 280, 48);
        line = text(15, Style.plain);
        float y = geo.real - geo.pad - 84;
        torch = put(new Panel.Icon(this, R.drawable.i_torch, 22), 24, y, 52, 52);
        camera = put(new Panel.Icon(this, R.drawable.i_cam, 22), 284, y, 52, 52);
        torch.setBackground(round());
        camera.setBackground(round());
        torch.setContentDescription("Torch");
        camera.setContentDescription("Camera");
        torch.setOnClickListener(v -> { root.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); sw.tap("torch", null); });
        camera.setOnClickListener(v -> camera());
        if (sw.state("torch") == Switches.NONE) torch.setVisibility(View.INVISIBLE);
        hint = put(text(14, Style.plain), 90, y - 1, 180, 48);
        hint.setText("Swipe up to unlock");
        hint.setOnClickListener(v -> unlock());
        pill.setOnClickListener(v -> { if (Shade.live != null) Shade.live.open(true); });
        bar = put(new Bar(this, U, false), 0, 12 + geo.pad, 360, 28);
        setContentView(root);
        Style.focus(root);
        clock(false);
        notes();
        wake = android.os.SystemClock.uptimeMillis();
    }

    private GradientDrawable round() { GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(Style.high & 0xffffff | 0xe6000000); g.setStroke(Math.max(1, Math.round(.5f * U)), 0x24ffffff); return g; }

    private TextView text(float s, android.graphics.Typeface f) { TextView t = new TextView(this); t.setTypeface(f); t.setFontFeatureSettings("lnum"); t.setPaintFlags(t.getPaintFlags() | Style.TEXT); t.setTextSize(TypedValue.COMPLEX_UNIT_PX, s * (f == Style.wide ? Style.type.size : 1) * U * Math.min(1.2f, getResources().getConfiguration().fontScale)); t.setTextColor(-1); t.setGravity(Gravity.CENTER); t.setIncludeFontPadding(false); return t; }

    private <V extends View> V put(V v, float x, float y, float w, float h) { FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(Math.round(w * U), Math.round(h * U)); p.leftMargin = Math.round(x * U); p.topMargin = Math.round(y * U); root.addView(v, p); return v; }

    private final BroadcastReceiver news = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (!Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())) { clock(true); return; }
            chargeTo = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 80) / (float) Math.max(1, i.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
            boolean p = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            if (p && !plugged && android.os.SystemClock.uptimeMillis() - shownAt > 600) { pulse = 1; wave(1.2f); Tones.note(Lock.this); }
            plugged = p;
            poke(false);
        }
    };

    private void wave(float a) { if (still) return; waves.add(new float[]{180, geo.cy, 0, a}); if (waves.size() > 3) waves.remove(0); }

    private void clock(boolean fall) {
        boolean full = android.text.format.DateFormat.is24HourFormat(this);
        java.util.Calendar c = java.util.Calendar.getInstance();
        int h = c.get(java.util.Calendar.HOUR_OF_DAY);
        if (!full) h = h % 12 == 0 ? 12 : h % 12;
        if (clock.set(String.format(Locale.US, full ? "%02d:%02d" : "%d:%02d", h, c.get(java.util.Calendar.MINUTE)), android.text.format.DateFormat.format(Home.day(true), new Date()).toString(), fall && visible && !still && !leaving && pull < .02f)) poke(true);
    }

    /** One quiet line: whose they are and how many. The words themselves are a swipe down away. */
    void notes() {
        List<StatusBarNotification> l = Notes.list();
        l.removeIf(s -> !s.isClearable());
        pill.removeAllViews();
        pill.setVisibility(l.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        if (l.isEmpty()) return;
        java.util.Set<String> apps = new java.util.LinkedHashSet<>();
        for (StatusBarNotification s : l) apps.add(s.getPackageName());
        int n = 0;
        for (String a : apps) {
            if (n++ == 3) break;
            android.graphics.drawable.Drawable d = null;
            for (StatusBarNotification s : l) if (s.getPackageName().equals(a)) { d = Notes.face(this, s); break; }
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Math.round(24 * U), Math.round(24 * U));
            if (n > 1) p.leftMargin = -Math.round(6 * U);
            pill.addView(new Panel.Icon(this, d, 24), p);
        }
        line.setText(l.size() == 1 ? "1 notification" : l.size() + " notifications");
        line.setPadding(Math.round(8 * U), 0, Math.round(8 * U), 0);
        pill.addView(line);
        pill.addView(new Panel.Icon(this, R.drawable.i_down, 16), new LinearLayout.LayoutParams(Math.round(16 * U), Math.round(20 * U)));
    }

    @Override protected void onStart() {
        super.onStart();
        still = android.provider.Settings.Global.getFloat(getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1) == 0;
        sky.onResume();
        /* Right after locking, Android's own lock screen is still fading. The dark cover stays until that is over. */
        final long hold = android.os.SystemClock.uptimeMillis() - born < 1800 ? 330 : 150;
        sky.whenShown(() -> root.postDelayed(Shade::dawn, hold));
        visible = true;
        Shade.ownTop();
        shownAt = android.os.SystemClock.uptimeMillis();
        clock.dress();
        IntentFilter f = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        f.addAction(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(news, f);
        sw.watch(() -> runOnUiThread(() -> { boolean on = sw.state("torch") == Switches.ON; torch.tint(on ? Style.onAccent : -1); ((GradientDrawable) torch.getBackground()).setColor(on ? Style.accent : Style.high & 0xffffff | 0xe6000000); }));
        clock(false);
        notes();
        poke(true);
    }

    /** Woken again right after it was locked, Android would slide this screen in from the side like an app that opens. */
    @Override protected void onResume() { super.onResume(); if (!leaving) overridePendingTransition(R.anim.still, R.anim.still); }

    @Override protected void onStop() {
        super.onStop();
        unregisterReceiver(news);
        sw.rest();
        if (leaving && !isFinishing() && !getSystemService(android.os.PowerManager.class).isInteractive()) { leaving = landed = false; dive = -1; after = null; }
        pull = pullV = 0;
        /* It wakes up finished: nothing grows, runs or fades in, or it feels as if it still had to load. */
        z = geo.homeZ;
        zv = 0;
        ticking = false;
        step(0);
        visible = false;
        Shade.bareTop();
        sky.onPause();
        if (!leaving && !isFinishing()) Shade.uncovered();
    }

    @Override protected void onDestroy() { super.onDestroy(); if (live == this) live = null; Choreographer.getInstance().removeFrameCallback(this); }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); asking = false; leaving = landed = false; dive = -1; pull = pullV = 0; clock(false); notes(); }

    /** Nothing: Back must not open a locked phone. */
    @Override public void onBackPressed() { }

    /** Android says it is unlocked, by a finger or a face for example. */
    void gone() { if (!leaving) leave(); }


    private void leave() {
        if (leaving) return;
        leaving = true;
        landed = false;
        dragging = false;
        from = z;
        dive = 0;
        poke(true);
        if (still || !visible) { land(); return; }
        Tones.whoosh(this, .5f);
        /* Should the drawing stop for any reason, the phone still opens. */
        root.postDelayed(this::land, 1400);
    }

    /** All you see now is the cloud inside the hole. Its picture stays while the screens change behind it. */
    private void land() {
        if (landed || dive < 0) return;
        landed = true;
        leftAt = android.os.SystemClock.uptimeMillis();
        if (still || !visible || Shade.live == null) { open(); return; }
        final android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(Math.max(1, sky.getWidth() / 2), Math.max(1, sky.getHeight() / 2), android.graphics.Bitmap.Config.ARGB_8888);
        try { android.view.PixelCopy.request(sky, b, ok -> { leftAt = android.os.SystemClock.uptimeMillis(); if (ok != android.view.PixelCopy.SUCCESS || !Shade.through(b, this::open, Style.at(R.style.Cloud, R.style.Cloudn, R.style.Cloudc))) open(); }, root.getHandler()); } catch (RuntimeException e) { open(); }
    }

    private void open() {
        /* The power button was pressed on the way through: then it stays locked. */
        if (!leaving) return;
        KeyguardManager k = getSystemService(KeyguardManager.class);
        if (Build.VERSION.SDK_INT >= 26 && k != null && k.isKeyguardLocked() && !k.isDeviceLocked()) k.requestDismissKeyguard(this, null);
        /* After a PIN Android slides this window away whatever we ask, so there must be nothing left on it to see. The cloud in front of it stays. */
        if (Shade.covered()) { android.view.WindowManager.LayoutParams q = getWindow().getAttributes(); q.alpha = 0; getWindow().setAttributes(q); }
        finish();
        overridePendingTransition(0, 0);
        Runnable r = after;
        after = null;
        if (r != null) r.run();
    }

    static void ask(Runnable then) { after = then; if (live != null) live.unlock(); else { after = null; then.run(); } }

    private void unlock() {
        KeyguardManager k = getSystemService(KeyguardManager.class);
        if (Build.VERSION.SDK_INT < 26 || k == null || !k.isKeyguardLocked() || !k.isDeviceLocked()) { leave(); return; }
        asking = true;
        k.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
            @Override public void onDismissSucceeded() { asking = false; if (!leaving) leave(); }
            @Override public void onDismissCancelled() { asking = false; after = null; pullTo(); }
            @Override public void onDismissError() { asking = false; after = null; if (!getSystemService(KeyguardManager.class).isKeyguardLocked()) leave(); else pullTo(); }
        });
    }

    private void pullTo() { dragging = false; poke(true); }

    private void camera() {
        if (leaving) return;
        /* The camera opens over this lock screen, which stays where it is. Closing the camera leads back here, with or without a PIN. */
        try { startActivity(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; } catch (RuntimeException e) { /* a camera that can't open over a lock */ }
        KeyguardManager k = getSystemService(KeyguardManager.class);
        if (k == null || !k.isDeviceSecure()) ask(() -> { try { startActivity(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { /* no camera app */ } });
    }

    private void poke(boolean busy) { if (busy) wake = android.os.SystemClock.uptimeMillis(); if (!ticking && visible) { ticking = true; last = 0; Choreographer.getInstance().postFrameCallback(this); } }

    @Override public void doFrame(long now) {
        if (!visible) { ticking = false; return; }
        float dt = last == 0 ? .016f : Geo.clamp((now - last) / 1e9f, 0, .05f) * Style.pace;
        if (plugged && !dragging && !leaving && last != 0 && now - last < 25000000L && android.os.SystemClock.uptimeMillis() - wake > 6000) { Choreographer.getInstance().postFrameCallback(this); return; }
        last = now;
        if (step(dt)) Choreographer.getInstance().postFrameCallback(this); else { ticking = false; root.removeCallbacks(slow); root.postDelayed(slow, 50); }
    }

    /** Left alone, the hole keeps swirling slowly in 15 steps a second. */
    private final Runnable slow = new Runnable() { @Override public void run() { if (!visible || ticking || still) return; if (!Shade.covering() && step(.066f)) { poke(false); return; } root.postDelayed(this, 66); } };

    private boolean step(float dt) {
        float off = 0;
        int hit = clock.step(dt);
        if (hit > 0) { pulse = 1.1f; lv = 5; wave(1.1f); }
        if (clock.moving() || clock.lit()) off = 9;
        boolean busy = dragging || plugged || off > 0 || android.os.SystemClock.uptimeMillis() - wake < 2500;
        energy += ((busy && !still ? 1 : 0) - energy) * Math.min(1, dt * (busy ? 6 : 1.3f));
        if (!dragging) for (int i = 0; i < 4; i++) { float d = dt / 4; pullV += ((leaving ? 1 : 0) - pull) * 190 * d - pullV * 24 * d; pull += pullV * d; }
        if (still && !dragging) pull = leaving ? 1 : 0;
        float want = leaving ? 4590 : (float) (geo.homeZ * Math.pow(4590 / geo.homeZ, .42f * Math.max(0, pull)));
        if (still) z = want;
        else if (leaving) { dive = Math.min(1, dive + dt / .56f); z = (float) (from * Math.pow(4590 / from, dive * (.45f + .55f * dive))); off = 9; if (dive >= .84f) root.post(this::land); }
        else if (dragging) { z += (want - z) * (1 - (float) Math.exp(-dt * 26)); zv = 0; }
        else for (int i = 0; i < 4; i++) { float d = dt / 4; zv += ((want - z) * 150 - zv * 20) * d; z += zv * d; }
        for (int i = 0; i < 6; i++) { float d = dt / 6; lv += (((clock.pulls() ? -.12f : 0) - len) * 150 - lv * 9) * d; len += lv * d; }
        pulse *= Math.exp(-dt * 3.2);
        charge += (chargeTo - charge) * Math.min(1, dt * 8);
        off += Math.abs(want - z) + Math.abs(zv) * .05f + Math.abs(pull - (leaving ? 1 : 0)) * 40 + pulse * 9 + Math.abs(chargeTo - charge) * 300 + Math.abs(lv) + Math.abs(len) * 30;
        time = (time + dt / Style.pace * Math.max(energy, still ? 0 : .3f) * (.55f + pulse * 2.2f + (plugged ? .5f : 0))) % (10 * (float) Math.PI);
        Scene s = sky.next();
        s.time = time; s.charge = charge;
        s.glow = (1 + pulse * .7f + (plugged ? .2f : 0)) * (.45f + .55f * Math.min(1, charge * 2));
        s.x = 180; s.z = z * (1 + .07f * pulse); s.y = geo.ch + z * .055f; s.len = len; s.ring = 0; s.angle = 0; s.sky = Geo.clamp(1.4f - z / 1000, 0, 1); 
        float pk = leaving ? 1.15f : .5f + .5f * Math.max(0, pull);
        peek += (pk - peek) * (still ? 1 : Math.min(1, dt * (leaving || dragging ? 10 : 4)));
        off += Math.abs(pk - peek) * 50;
        s.peek = peek;
        s.thru = leaving ? Geo.smooth((dive - .42f) / .4f) : 0;
        s.veil = Style.uni;
        java.util.Arrays.fill(s.waves, 0);
        for (int i = waves.size() - 1; i >= 0; i--) { float[] w = waves.get(i); w[2] += dt; if (w[2] > 1.6f) { waves.remove(i); continue; } System.arraycopy(w, 0, s.waves, i * 4, 4); off = 9; }
        float a = Geo.clamp(1 - Math.max(0, pull) * 2.4f, 0, 1);
        if (swirl.step(dt, plugged, a, s, still)) off = 9;
        sky.send();
        for (View v : new View[]{clock, padlock, pill, torch, camera, hint}) v.setAlpha(a);
        hint.setTranslationY(-40 * U * Math.max(0, pull));
        return !(leaving && landed) && (energy > .01f || off > .3f);
    }

    private final class Root extends FrameLayout {
        private float x0, y0;
        private boolean up, downward;
        private VelocityTracker v;

        Root(Context c) { super(c); }

        @Override public boolean gatherTransparentRegion(android.graphics.Region r) { if (r != null) r.setEmpty(); return false; }

        @Override public boolean onInterceptTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { start(e); return false; }
            return e.getActionMasked() == MotionEvent.ACTION_MOVE && Math.hypot(e.getX() - x0, e.getY() - y0) > 10 * U;
        }

        private void start(MotionEvent e) { x0 = e.getX(); y0 = e.getY(); up = downward = false; if (v != null) v.recycle(); v = VelocityTracker.obtain(); v.addMovement(e); poke(true); }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (leaving) return true;
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) return true;
            if (v == null) return true;
            v.addMovement(e);
            float dx = (e.getX() - x0) / U, dy = (e.getY() - y0) / U;
            if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                if (!up && !downward && Math.abs(dy) > 10 && Math.abs(dy) > Math.abs(dx)) { if (dy < 0) up = dragging = true; else if (Shade.live != null && Shade.live.begin(x0 < getWidth() / 2f)) downward = true; }
                if (up) { float was = pull; pull = Geo.clamp(-dy / 260, 0, 1); pullV = 0; if (was < .4f != pull < .4f) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); poke(true); }
                if (downward && Shade.live != null) Shade.live.drag(dy);
                return true;
            }
            v.computeCurrentVelocity(1000);
            float vy = v.getYVelocity() / U;
            boolean cancel = e.getActionMasked() == MotionEvent.ACTION_CANCEL;
            if (downward && Shade.live != null) Shade.live.end(vy, cancel);
            if (up) { dragging = false; if (!cancel && (vy < -400 || pull > .4f && vy < 200)) unlock(); poke(true); }
            up = downward = false;
            return true;
        }
    }
}
