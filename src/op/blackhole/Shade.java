package op.blackhole;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The part that works outside Home: the panels from the top edge, the lock screen, and the pictures of open apps.
 * It is only in the version for phones like the C11. It can't read what is on the screen (see res/xml/shade.xml);
 * the pictures of apps stay in memory and are gone when the phone restarts.
 */
public final class Shade extends AccessibilityService {
    static Shade live;

    static final class Seen { String pkg, name; Bitmap shot; long at; }
    static final List<Seen> seen = new ArrayList<>();
    private static final int KEEP = 8;

    private WindowManager wm;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private View strip;
    private Panel panel, fresh;
    private boolean panelOn;
    private int look = -1;
    private float U;
    private Geo geo;
    private String now;
    private long shotAt;
    private boolean shooting;
    /** Goes up each time something else comes to the front, which calls off a list that was about to open. */
    private int asked;

    private final Map<String, Boolean> opens = new HashMap<>();

    private final BroadcastReceiver news = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(a)) { ui.postDelayed(tidy, 1800); closed(); lock(); foot(); }
            else if (Intent.ACTION_SCREEN_ON.equals(a)) ui.postDelayed(dawnNow, 650);
            else if (Intent.ACTION_PACKAGE_CHANGED.equals(a)) ui.postDelayed(() -> { if (live != null) foot(); }, 500);
            else if (Intent.ACTION_USER_PRESENT.equals(a)) { if (Lock.live != null) Lock.live.gone(); }
            else if (Intent.ACTION_CLOSE_SYSTEM_DIALOGS.equals(a) && panelOn) panel.settle(false, 0);
        }
    };

    /** The service itself, even while Black Hole is switched off. */
    private static Shade self;

    @Override protected void onServiceConnected() { self = this; Crash.watch(this); if (Style.prefs(this).getBoolean("skin", true)) start();
        /* The phone has just been switched on: Android's own lock screen is already there. */
        check(); }

    /** Everything on or off at once, without Android having to ask for the service again. */
    static void skin(boolean on) { if (self == null || on == (live != null)) return; if (on) self.start(); else self.stop(); }

    /** Nobody else handles the swipes from the bottom, so ours do. */
    static boolean free(Context c) { return c.getPackageManager().queryIntentServices(new Intent("android.intent.action.QUICKSTEP_SERVICE"), android.content.pm.PackageManager.MATCH_SYSTEM_ONLY).isEmpty(); }

    private void start() {
        live = this;
        Style.load(this);
        wm = getSystemService(WindowManager.class);
        DisplayMetrics m = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(m);
        U = Math.min(m.widthPixels, m.heightPixels) / 360f;
        geo = new Geo(Math.max(m.widthPixels, m.heightPixels) / U);
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_USER_PRESENT);
        f.addAction(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
        registerReceiver(news, f);
        IntentFilter g = new IntentFilter(Intent.ACTION_PACKAGE_CHANGED);
        g.addDataScheme("package");
        registerReceiver(news, g);
        /* Our own screens hide Android's bar, and Android would explain full screen on top of them. */
        try { android.provider.Settings.Secure.putString(getContentResolver(), "immersive_mode_confirmations", "confirmed"); } catch (RuntimeException e) { /* then it explains it once */ }
        strip();
        foot();
        loud = new Loud(this, wm, geo, U);
        warm(700);
        if (Home.front() != null) ownTop();
    }

    private Loud loud;

    @Override protected boolean onKeyEvent(android.view.KeyEvent e) {
        android.os.PowerManager p = getSystemService(android.os.PowerManager.class);
        try { return loud != null && loud.key(e, p == null || p.isInteractive()); } catch (RuntimeException x) { return false; }
    }

    @Override public boolean onUnbind(Intent i) { self = null; stop(); return super.onUnbind(i); }

    @Override public void onDestroy() { stop(); super.onDestroy(); }

    private void stop() {
        if (live != this) return;
        live = null;
        if (loud != null) loud.stop();
        loud = null;
        rail(false);
        closed();
        try { unregisterReceiver(news); } catch (RuntimeException e) { /* was never on */ }
        if (strip != null) try { wm.removeView(strip); } catch (RuntimeException e) { /* already gone */ }
        strip = null;
        if (foot != null) try { wm.removeView(foot); } catch (RuntimeException e) { /* already gone */ }
        foot = null;
        key(false);
        ui.removeCallbacks(dawnNow);
        dawnNow.run();
    }

    @Override public void onInterrupt() { }

    @Override public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); if (panelOn) closed(); ui.postDelayed(() -> { if (live != null) foot(); }, 800); }

    WindowManager.LayoutParams window(int h, int flags) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, h, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED | flags, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP;
        if (Build.VERSION.SDK_INT >= 28) p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        return p;
    }

    /** An empty strip over the status bar. It feels the pull, and it hears that a finger went down elsewhere (not where), which is the moment to picture the app. */
    private void strip() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android"), h = id > 0 ? getResources().getDimensionPixelSize(id) : Math.round(24 * U);
        strip = new View(this) {
            private float x0, y0;
            private boolean on;
            private VelocityTracker v;

            @Override public boolean onTouchEvent(MotionEvent e) {
                float y = e.getRawY();
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_OUTSIDE: if (foot == null) shoot(2500); return false;
                    case MotionEvent.ACTION_DOWN: cover(true); x0 = e.getRawX(); y0 = y; on = false; if (v != null) v.recycle(); v = VelocityTracker.obtain(); v.addMovement(e); return true;
                    case MotionEvent.ACTION_MOVE:
                        if (v != null) { MotionEvent r = MotionEvent.obtain(e); r.setLocation(e.getRawX(), y); v.addMovement(r); r.recycle(); }
                        if (!on && y - y0 > 8 * U) { on = true; shoot(600); begin(x0 < getResources().getDisplayMetrics().widthPixels / 2f); }
                        if (on) drag((y - y0) / U);
                        return true;
                    default:
                        /* A quick flick on a busy phone can arrive as down and up alone. It is still a pull. */
                        if (y - y0 > (e.getActionMasked() == MotionEvent.ACTION_CANCEL ? 8 : on ? 1e9f : 24) * U) taken(x0 < getResources().getDisplayMetrics().widthPixels / 2f, on);
                        else if (on) { /* A touch can end twice, or without its start. */ float vy = 0; if (v != null) { v.computeCurrentVelocity(1000); vy = v.getYVelocity() / U; } end(vy, e.getActionMasked() == MotionEvent.ACTION_CANCEL); }
                        if (v != null) v.recycle();
                        v = null;
                        on = false;
                        return true;
                }
            }
        };
        strip.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        /* In games and films the bar is hidden, and then the strip must not get in the way either. */
        high = h;
        strip.setOnSystemUiVisibilityChangeListener(f -> { wholeScreen = (f & View.SYSTEM_UI_FLAG_FULLSCREEN) != 0; tall(); });
        wm.addView(strip, window(h, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH));
    }

    private boolean wholeScreen;
    private int high;

    /** Our own screens hide Android's bar as well, but there the strip keeps its full height. */
    private void tall() {
        if (strip == null) return;
        WindowManager.LayoutParams q = (WindowManager.LayoutParams) strip.getLayoutParams();
        int to = wholeScreen && Home.front() == null && !Lock.seen() ? Math.round(4 * U) : high;
        if (q == null || q.height == to) return;
        q.height = to;
        try { wm.updateViewLayout(strip, q); } catch (RuntimeException e) { /* it just closed */ }
    }

    static void ownTop() { if (live != null) { live.tall(); live.ui.removeCallbacks(live.keep); live.ui.postDelayed(live.keep, 900); } }

    private final Runnable bare = this::uncover;
    private int topNo;

    /** A swipe from the top makes Android slide its hidden status bar in, right over ours. For that moment the strip shows a picture of what is under it. */
    private void cover(boolean show) {
        boolean l = Lock.seen();
        android.app.Activity a = l ? Lock.live : Home.front();
        Sky sky = l ? Lock.live.sky() : Home.sky_();
        if (a == null || sky == null || strip == null || strip.getHeight() < 8 * U || Build.VERSION.SDK_INT < 26) return;
        int w = strip.getWidth(), h = strip.getHeight(), n = ++topNo;
        /* The one from before is up at once. A fresh one takes its place a moment later. */
        if (show && kept != null && keptOf == a) top(kept);
        android.graphics.Rect r = new android.graphics.Rect(0, 0, w, h);
        Bitmap back = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888), top = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        try {
            android.view.PixelCopy.request(sky, r, back, q -> {
                if (q != android.view.PixelCopy.SUCCESS || n != topNo) return;
                try {
                    android.view.PixelCopy.request(a.getWindow(), r, top, z -> {
                        if (z != android.view.PixelCopy.SUCCESS || n != topNo || strip == null) return;
                        new android.graphics.Canvas(back).drawBitmap(top, 0, 0, null);
                        kept = back;
                        keptOf = a;
                        if (show) top(back);
                    }, ui);
                } catch (IllegalArgumentException e) { /* it just closed */ }
            }, ui);
        } catch (IllegalArgumentException e) { /* it just closed */ }
    }

    /** Just after the screen went off, while the phone is still awake for the lock screen. */
    private final Runnable tidy = () -> { android.os.PowerManager p = getSystemService(android.os.PowerManager.class); if (live != this || p == null || p.isInteractive()) return; kept = null; keptOf = null; full = null; Style.tidy(); };

    private Bitmap kept;
    private android.app.Activity keptOf;
    private final Runnable keep = () -> { if (!panelOn && strip != null && strip.getBackground() == null) cover(false); };

    private void top(Bitmap b) { strip.setBackground(new android.graphics.drawable.BitmapDrawable(getResources(), b)); ui.removeCallbacks(bare); ui.postDelayed(bare, 3800); }

    private void uncover() { topNo++; ui.removeCallbacks(bare); if (strip != null && strip.getBackground() != null) strip.setBackground(null); }

    static void bareTop() { if (live != null) { live.ui.removeCallbacks(live.keep); live.kept = null; live.keptOf = null; live.uncover(); live.tall(); } }

    /* ===== Swipes from the bottom ===== */

    private View foot;
    private final List<String> line = new ArrayList<>();
    private int lineAt;
    private long lined;

    private boolean gestures() { return android.provider.Settings.Secure.getInt(getContentResolver(), "navigation_mode", 0) == 2; }

    /** Our open apps can only stand in for Android's when Android has its own and a button opens it. With swipes Android's comes, and without Android's ours always does: a switch would do nothing there. */
    static boolean either(android.content.Context c) {
        return android.provider.Settings.Secure.getInt(c.getContentResolver(), "navigation_mode", 0) != 2 && !c.getPackageManager().queryIntentServices(new Intent("android.intent.action.QUICKSTEP_SERVICE"), android.content.pm.PackageManager.MATCH_SYSTEM_ONLY).isEmpty();
    }

    /** When Android's own launcher no longer handles the swipes, this strip does. Otherwise it stays away, so nothing happens twice. */
    private void foot() {
        boolean free = getPackageManager().queryIntentServices(new Intent("android.intent.action.QUICKSTEP_SERVICE"), android.content.pm.PackageManager.MATCH_SYSTEM_ONLY).isEmpty(), ours = free && android.provider.Settings.Secure.getInt(getContentResolver(), "navigation_mode", 0) > 0;
        key(free && !ours);
        rail(gestures() && hidden());
        if (ours == (foot != null)) return;
        if (!ours) { try { wm.removeView(foot); } catch (RuntimeException e) { /* already gone */ } foot = null; return; }
        foot = new View(this) {
            private float x0, y0, lx, ly;
            private boolean on, done, resting;
            private VelocityTracker v;
            private final Runnable rest = () -> { if (on && !done && y0 - ly > 44 * U) { done = true; performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); recent(); } };

            @Override public boolean onTouchEvent(MotionEvent e) {
                float x = e.getRawX(), y = e.getRawY();
                MotionEvent r = MotionEvent.obtain(e);
                r.setLocation(x, y);
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: x0 = lx = x; y0 = ly = y; on = done = resting = false; if (v != null) v.recycle(); v = VelocityTracker.obtain(); v.addMovement(r); shoot(400); break;
                    case MotionEvent.ACTION_MOVE:
                        if (v != null) v.addMovement(r);
                        if (!on && Math.hypot(x - x0, y - y0) > 10 * U) on = true;
                        /* Holding still for a moment, away from the edge, asks for the open apps. */
                        if (on && !done && v != null) {
                            /* No hand is perfectly still, so a finger that has slowed right down counts as holding too. */
                            v.computeCurrentVelocity(1000);
                            boolean slow = Math.hypot(v.getXVelocity(), v.getYVelocity()) < 70 * U;
                            if (!slow || !resting) { removeCallbacks(rest); postDelayed(rest, slow ? 90 : 170); }
                            resting = slow;
                            lx = x; ly = y;
                        }
                        break;
                    case MotionEvent.ACTION_UP: {
                        removeCallbacks(rest);
                        if (v != null) v.addMovement(r);
                        if (done || v == null) break;
                        if (!on) { pass(x, y); break; }
                        v.computeCurrentVelocity(1000);
                        float dx = (x - x0) / U, dy = (y0 - y) / U, vx = v.getXVelocity() / U, vy = -v.getYVelocity() / U;
                        if (Math.abs(dx) > Math.max(36, dy * 1.2f)) next(dx > 0);
                        else if (dy > 34 || vy > 250 && dy > 8) home();
                        break;
                    }
                    case MotionEvent.ACTION_CANCEL: removeCallbacks(rest); break;
                    default:
                }
                r.recycle();
                return true;
            }
        };
        foot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        try { wm.addView(foot, footing(0)); } catch (RuntimeException e) { foot = null; }
    }

    /** True when Android's own wide line at the bottom is switched off. */
    private boolean hidden() { int id = getResources().getIdentifier("navigation_bar_height", "dimen", "android"); return id > 0 && getResources().getDimensionPixelSize(id) == 0; }

    private View rail;
    private int railInk = 0xbbffffff;

    /** The design's short line in place of Android's wide one. It only shows the way: the strip under it feels the finger. */
    private void rail(boolean on) {
        if (on == (rail != null)) return;
        if (!on) { try { wm.removeView(rail); } catch (RuntimeException e) { /* already gone */ } rail = null; return; }
        rail = new View(this) {
            private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(android.graphics.Canvas c) {
                c.scale(U, U);
                /* A thin shadow, or it would be lost on a white page. */
                p.setColor(railInk == 0xbbffffff ? 0x40000000 : 0);
                c.drawRoundRect(new android.graphics.RectF(1.5f, 1.5f, 38.5f, 5.5f), 2.5f, 2.5f, p);
                p.setColor(railInk);
                c.drawRoundRect(new android.graphics.RectF(2, 2, 38, 5), 2, 2, p);
            }
        };
        rail.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        WindowManager.LayoutParams p = window(Math.round(7 * U), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        p.width = Math.round(40 * U);
        p.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        p.y = Math.round(19 * U);
        rail.setOnSystemUiVisibilityChangeListener(f -> { if (rail != null) rail.setVisibility((f & View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) != 0 ? View.INVISIBLE : View.VISIBLE); });
        try { wm.addView(rail, p); } catch (RuntimeException e) { rail = null; }
    }

    static boolean lined() { return live != null && live.gestures(); }
    static boolean wide() { return live != null && !live.hidden(); }

    /** Dark on a pale wallpaper, white everywhere else. */
    static void ink(boolean dark) { if (live == null) return; int c = dark && !live.panelOn ? 0xcc17120e : 0xbbffffff; if (live.railInk != c) { live.railInk = c; if (live.rail != null) live.rail.invalidate(); } }

    private View key;

    /** With three buttons, the one for open apps asked Android's launcher. This lies over it and opens ours. */
    private void key(boolean on) {
        if (on == (key != null)) return;
        if (!on) { try { wm.removeView(key); } catch (RuntimeException e) { /* already gone */ } key = null; return; }
        key = new View(this);
        key.setContentDescription("Open apps");
        key.setOnClickListener(v -> { v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP); recent(); });
        WindowManager.LayoutParams p = window(Math.round(46 * U), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
        p.width = Math.round(100 * U);
        p.gravity = Gravity.BOTTOM | Gravity.RIGHT;
        key.setOnSystemUiVisibilityChangeListener(f -> { int to = (f & View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) != 0 ? 1 : Math.round(46 * U); if (p.height != to && key != null) { p.height = to; try { wm.updateViewLayout(key, p); } catch (RuntimeException e) { /* it just closed */ } } });
        try { wm.addView(key, p); } catch (RuntimeException e) { key = null; }
    }

    private WindowManager.LayoutParams footing(int more) { WindowManager.LayoutParams p = window(Math.round(18 * U), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | more); p.gravity = Gravity.BOTTOM; return p; }

    /** A plain tap down there was meant for the app underneath, so it gets it. */
    private void pass(float x, float y) {
        try {
            wm.updateViewLayout(foot, footing(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE));
            android.graphics.Path p = new android.graphics.Path();
            p.moveTo(x, y);
            ui.postDelayed(() -> { if (live != null) dispatchGesture(new android.accessibilityservice.GestureDescription.Builder().addStroke(new android.accessibilityservice.GestureDescription.StrokeDescription(p, 0, 40)).build(), null, null); }, 40);
            ui.postDelayed(() -> { if (foot != null) try { wm.updateViewLayout(foot, footing(0)); } catch (RuntimeException e) { /* it just closed */ } }, 260);
        } catch (RuntimeException e) { /* it just closed */ }
    }

    private boolean shut() { android.app.KeyguardManager k = getSystemService(android.app.KeyguardManager.class); return k != null && k.isKeyguardLocked(); }

    private void home() {
        if (panelOn) { panel.settle(false, 0); return; }
        /* Away from something that was opened over the lock screen, like the camera: back to our lock screen, not to Android's. */
        if (shut() && Style.prefs(this).getBoolean("lock", true)) { if (Lock.seen() || Lock.asking) Lock.ask(() -> { }); else cover(); return; }
        /* Opening Home ourselves lets the app shrink into the hole. If another launcher is the default one, Android decides. */
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        android.content.pm.ResolveInfo r = getPackageManager().resolveActivity(i, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
        if (r != null && getPackageName().equals(r.activityInfo.packageName)) { if (leave(new Intent(i).setClass(this, Home.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION))) return; plain(i); return; }
        performGlobalAction(GLOBAL_ACTION_HOME);
    }

    private void plain(Intent i) {
        try { startActivity(new Intent(i).setClass(this, Home.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), now == null ? null : android.app.ActivityOptions.makeCustomAnimation(this, R.anim.none, Style.at(R.anim.back_out, R.anim.back_out_n, R.anim.back_out_c)).toBundle()); return; } catch (RuntimeException e) { /* then the ordinary way */ }
        performGlobalAction(GLOBAL_ACTION_HOME);
    }

    /* ===== Leaving an app =====
     * Android only slides an app down, starts late, and doesn't let a launcher choose. So a picture of the app goes on top, Home gets ready underneath without anyone seeing it,
     * and then the picture shrinks and fades round the hole while the hole pulls back, all at our own pace. */

    private android.widget.FrameLayout cover;
    private Bitmap full;
    private String fullOf;
    private long fullAt, wentAt;
    private Intent waiting;

    static boolean covered() { return live != null && live.cover != null; }

    /** Home has drawn itself: let it be seen. */
    /** The panels are built again the next time, with whatever was chosen since. */
    static void fresh() { if (live != null) live.look = -1; }

    static void arrived() { if (live != null) live.reveal(); }

    private boolean leave(Intent go) {
        if (cover != null || waiting != null) return true;
        if (now == null || Build.VERSION.SDK_INT < 30 || android.provider.Settings.Global.getFloat(getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1) == 0) return false;
        if (full != null && now.equals(fullOf) && SystemClock.uptimeMillis() - fullAt < 1200) return cover(go);
        if (!shooting) return false;
        waiting = go;
        ui.postDelayed(late, 220);
        return true;
    }

    /** The picture didn't come in time, so Android's own way it is. */
    private final Runnable late = () -> { Intent i = waiting; waiting = null; if (i != null && !cover(i)) plain(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)); };

    private boolean cover(Intent go) {
        Bitmap b = full;
        full = null;
        if (b == null || b.getHeight() < b.getWidth() || b.getWidth() != getResources().getDisplayMetrics().widthPixels) return false;
        wentAt = SystemClock.uptimeMillis();
        cover = new android.widget.FrameLayout(this);
        cover.setBackgroundColor(0xff030202);
        android.widget.ImageView pane = new android.widget.ImageView(this) { @Override protected void onDraw(android.graphics.Canvas c) { if (c.isHardwareAccelerated()) super.onDraw(c); } };
        pane.setImageBitmap(b);
        cover.addView(pane, new android.widget.FrameLayout.LayoutParams(b.getWidth(), b.getHeight()));
        cover.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        /* Android itself plays the way out (cover_out.xml), so it stays smooth while Home is busy waking up. */
        WindowManager.LayoutParams q = window(Math.round(geo.real * U), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        q.windowAnimations = Style.at(R.style.Cover, R.style.Covern, R.style.Coverc);
        try { wm.addView(cover, q); } catch (RuntimeException e) { cover = null; return false; }
        final boolean[] went = {false};
        Runnable home = () -> {
            if (went[0]) return;
            went[0] = true;
            try { startActivity(go); } catch (RuntimeException e) { reveal(); return; }
        };
        /* Only once the picture is really on the screen may the app go. */
        cover.getViewTreeObserver().registerFrameCommitCallback(() -> ui.post(home));
        ui.postDelayed(home, 120);
        android.widget.FrameLayout mine = cover;
        ui.postDelayed(() -> { if (cover == mine) reveal(); }, 900);
        return true;
    }

    /** The lock screen flew into the hole. This picture of the cloud stays in front while Android swaps the screens, whose own effect is a sheet sliding down. */
    static boolean through(Bitmap b, Runnable then, int style) {
        final Shade s = live;
        if (s == null || b == null || s.cover != null) return false;
        android.widget.FrameLayout c = new android.widget.FrameLayout(s);
        c.setBackground(new android.graphics.drawable.BitmapDrawable(s.getResources(), b));
        c.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        WindowManager.LayoutParams q = s.window(Math.round(s.geo.real * s.U), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        q.windowAnimations = style;
        try { s.wm.addView(c, q); } catch (RuntimeException e) { return false; }
        s.cover = c;
        long t = SystemClock.uptimeMillis();
        final boolean[] went = {false};
        Runnable go = () -> { if (went[0]) return; went[0] = true; then.run(); };
        c.getViewTreeObserver().registerFrameCommitCallback(() -> s.ui.post(go));
        s.ui.postDelayed(go, 120);
        /* An app was open under the lock screen, so Home will not come and take the cloud away. */
        s.ui.postDelayed(() -> { if (s.cover == c && Home.homeAt < t) s.reveal(); }, 480);
        s.ui.postDelayed(() -> { if (s.cover == c) s.reveal(); }, 1500);
        return true;
    }

    private void reveal() {
        android.widget.FrameLayout c = cover;
        if (c == null) return;
        cover = null;
        try { wm.removeView(c); } catch (RuntimeException e) { /* already gone */ }
    }

    void recent() {
        if (shut()) return;
        if (panelOn) closed();
        boolean from = now != null && !seen.isEmpty() && seen.get(0).pkg.equals(now);
        try { startActivity(new Intent(this, Recent.class).putExtra("from", from).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION)); } catch (RuntimeException e) { /* Android didn't let us */ }
    }

    /** Sideways goes through the apps you had open, like cards on a table. */
    private void next(boolean older) {
        if (shut()) return;
        long t = SystemClock.uptimeMillis();
        if (t - lined > 4000 || line.isEmpty()) { line.clear(); for (Seen s : seen) line.add(s.pkg); lineAt = now == null ? -1 : 0; }
        lined = t;
        int to = lineAt + (older ? 1 : -1);
        if (to < 0 || to >= line.size()) return;
        Intent go = getPackageManager().getLaunchIntentForPackage(line.get(to));
        if (go == null) return;
        lineAt = to;
        try { startActivity(go, android.app.ActivityOptions.makeCustomAnimation(this, older ? Style.at(R.anim.right_in, R.anim.right_in_n, R.anim.right_in_c) : Style.at(R.anim.left_in, R.anim.left_in_n, R.anim.left_in_c), older ? Style.at(R.anim.right_out, R.anim.right_out_n, R.anim.right_out_c) : Style.at(R.anim.left_out, R.anim.left_out_n, R.anim.left_out_c)).toBundle()); } catch (RuntimeException e) { /* it was removed */ }
    }

    /* ===== The panels ===== */

    /** Quick settings, open at the page where the tiles are arranged. */
    void tiles() { if (!begin(false)) return; panel.settle(true, 1); final Panel p = panel; ui.postDelayed(() -> { if (panelOn && panel == p) p.change(); }, 420); }

    /** Building the panels takes a moment. Doing that ahead of the first pull keeps the pull itself smooth. */
    private final Runnable warm = () -> {
        if (live == null || panelOn || panel != null && look == Style.version) return;
        made();
        int w = android.view.View.MeasureSpec.makeMeasureSpec(Math.round(360 * U), android.view.View.MeasureSpec.EXACTLY), h = android.view.View.MeasureSpec.makeMeasureSpec(Math.round(geo.real * U), android.view.View.MeasureSpec.EXACTLY);
        for (int i = 0; i < 2; i++) { panel.show(i == 0); panel.measure(w, h); panel.layout(0, 0, panel.getMeasuredWidth(), panel.getMeasuredHeight()); }
    };

    static void warm(long in) { if (live != null) { live.ui.removeCallbacks(live.warm); live.ui.postDelayed(live.warm, in); } }

    private void made() { if (look == Style.version && panel != null) return; closed(); Style.load(this); look = Style.version; panel = new Panel(this, U, geo); }

    boolean begin(boolean notes) {
        made();
        if (!panelOn) { try { wm.addView(panel, window(Math.round(geo.real * U), 0)); panelOn = true; if (fresh != panel) { fresh = panel; Style.focus(panel); } panel.watch(true); panel.requestFocus(); } catch (RuntimeException e) { return false; } }
        panel.show(!notes);
        return true;
    }

    /** True while a panel hides everything behind it, so nothing there needs to move. */
    static boolean covering() { return live != null && live.panelOn && live.panel.p >= 1; }

    void drag(float dy) { if (panelOn) panel.drag(dy / 300); }

    void end(float v, boolean cancel) { if (panelOn) panel.settle(!cancel && (Math.abs(v) > 350 ? v > 0 : panel.p > .3f), v / 1500); }

    /**
     * Android hands a quick pull that starts on the status bar to its own panel (DisplayPolicy.requestTransientBars), and there is no way to refuse.
     * So ours finishes opening by itself, on top, and Android's is closed underneath it.
     */
    private void taken(boolean notes, boolean on) {
        if (!on && !begin(notes)) return;
        panel.settle(true, 1);
        sweep(12);
    }

    /** The finger may still be down, and Android ignores the order to close while it is, so it is repeated for a while. */
    private void sweep(int n) { ui.removeCallbacks(again); left = n; ui.postDelayed(again, 220); }

    private int left;
    private final Runnable again = new Runnable() { @Override public void run() { if (live == null || left-- <= 0) return; hush(); ui.postDelayed(this, 260); } };

    void hush() { try { Object bar = getSystemService("statusbar"); bar.getClass().getMethod("collapsePanels").invoke(bar); } catch (ReflectiveOperationException | RuntimeException e) { if (Build.VERSION.SDK_INT >= 31) performGlobalAction(15); } }

    void open(boolean notes) { if (begin(notes)) panel.settle(true, 0); }

    void closed() { if (!panelOn) return; panelOn = false; ui.removeCallbacks(bare); ui.postDelayed(bare, 1100); panel.watch(false); panel.p = 0; try { wm.removeViewImmediate(panel); } catch (RuntimeException e) { /* already gone */ } }

    /* ===== The lock screen ===== */

    private long appAt, backAt;

    private final Map<String, Boolean> overs = new HashMap<>();
    private String hid;
    private long hidAt;

    /** One that comes to the front again after ours covered it means to be there: don't fight it. */
    private boolean shows(String p, String cls) {
        long t = SystemClock.uptimeMillis();
        if (!shut()) return true;
        if (inner(p, cls)) return false;
        if (over(p)) return true;
        if (p.equals(hid) && t - hidAt > 1500 && t - hidAt < 30000) return true;
        if (!p.equals(hid) || t - hidAt >= 30000) { hid = p; hidAt = t; }
        return false;
    }


    /** Can this app show itself on a locked phone, like an alarm, a call or the camera? Others that start then stay hidden behind Android's lock screen, and ours has to come back. In doubt it can: an alarm must never be covered. */
    private boolean over(String p) {
        Boolean b = overs.get(p);
        if (b == null) {
            b = true;
            try {
                android.content.pm.PackageInfo i = getPackageManager().getPackageInfo(p, android.content.pm.PackageManager.GET_ACTIVITIES | android.content.pm.PackageManager.GET_PERMISSIONS);
                b = i.applicationInfo.targetSdkVersion < 29 || i.requestedPermissions != null && java.util.Arrays.asList(i.requestedPermissions).contains("android.permission.USE_FULL_SCREEN_INTENT");
                Intent cam = new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE).setPackage(p);
                if (!getPackageManager().queryIntentActivities(cam, 0).isEmpty()) b = true;
                if (i.activities != null) for (android.content.pm.ActivityInfo a : i.activities) if ((a.flags & 0x800000) != 0) b = true;
            } catch (android.content.pm.PackageManager.NameNotFoundException | RuntimeException e) { /* then it may */ }
            overs.put(p, b);
        }
        return b;
    }

    private final Map<String, Boolean> inners = new HashMap<>();

    /** The ordinary page of a camera app. Only its page for a locked phone can lie over the lock screen. Apps that may ring, and pages we can't look up, never count. */
    private boolean inner(String p, String cls) {
        return inners.computeIfAbsent(p + "/" + cls, k -> {
            try {
                android.content.pm.PackageManager m = getPackageManager();
                android.content.pm.PackageInfo i = m.getPackageInfo(p, android.content.pm.PackageManager.GET_PERMISSIONS);
                if (i.applicationInfo.targetSdkVersion < 29 || i.requestedPermissions != null && java.util.Arrays.asList(i.requestedPermissions).contains("android.permission.USE_FULL_SCREEN_INTENT")) return false;
                if ((m.getActivityInfo(new android.content.ComponentName(p, cls), 0).flags & 0x800000) != 0) return false;
                List<android.content.pm.ResolveInfo> l = m.queryIntentActivities(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE).setPackage(p), 0);
                for (android.content.pm.ResolveInfo x : l) if (x.activityInfo.name.equals(cls) || cls.equals(x.activityInfo.targetActivity)) return false;
                return !l.isEmpty();
            } catch (android.content.pm.PackageManager.NameNotFoundException | RuntimeException e) { return false; }
        });
    }

    /** The Home key, or a gesture we didn't catch, can put Android's own lock screen in front. Ours comes back then, unless a PIN is being typed or an alarm, a call or the camera is there. */
    static void uncovered() {
        final Shade s = live;
        if (s == null) return;
        s.ui.postDelayed(() -> {
            android.os.PowerManager p = s.getSystemService(android.os.PowerManager.class);
            long t = SystemClock.uptimeMillis();
            if (live != s || Lock.asking || Lock.seen() || !s.shut() || p != null && !p.isInteractive() || t - s.appAt < 1000) return;
            if (t - s.backAt < 1200) { s.ui.postDelayed(Shade::uncovered, 1200); return; }
            s.backAt = t;
            s.lock();
        }, 260);
    }

    /** While the screen is off a dark cover lies over everything. Without it you'd see Android's wallpaper for a moment before the lock screen has drawn itself. */
    private View dark;

    private void night() {
        ui.removeCallbacks(dawnNow);
        if (dark != null) return;
        dark = new View(this);
        dark.setBackgroundColor(0xff030202);
        dark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        WindowManager.LayoutParams q = window(Math.round(geo.real * U), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        q.windowAnimations = R.style.Sudden;
        try { wm.addView(dark, q); } catch (RuntimeException e) { dark = null; }
    }

    private final Runnable dawnNow = () -> { View d = dark; dark = null; if (d != null) try { wm.removeView(d); } catch (RuntimeException e) { /* already gone */ } };

    /** The lock screen is there. */
    static void dawn() { Shade s = live; if (s == null || s.dark == null) return; android.os.PowerManager p = s.getSystemService(android.os.PowerManager.class); if (p == null || p.isInteractive()) { s.ui.removeCallbacks(s.dawnNow); s.dawnNow.run(); } }

    private void lock() {
        if (!Style.prefs(this).getBoolean("lock", true)) return;
        AudioManager a = getSystemService(AudioManager.class);
        if (a != null && a.getMode() != AudioManager.MODE_NORMAL) return;
        /* On battery the phone dozes off within a moment of the power button, and the lock screen would still be half built when it wakes. */
        try { android.os.PowerManager.WakeLock w = getSystemService(android.os.PowerManager.class).newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "blackhole:lock"); w.setReferenceCounted(false); w.acquire(2500); } catch (RuntimeException e) { /* then without */ }
        night();
        cover();
    }

    /** Home came to the front while the phone is still locked: whatever led there, our lock screen belongs on top. */
    static void check() { Shade s = live; if (s != null) { s.ui.removeCallbacks(s.recheck); s.ui.postDelayed(s.recheck, 450); } }

    private final Runnable recheck = () -> {
        android.os.PowerManager p = getSystemService(android.os.PowerManager.class);
        if (live != this || !shut() || Lock.seen() || Lock.asking || p == null || !p.isInteractive() || !Style.prefs(this).getBoolean("lock", true)) return;
        if (SystemClock.uptimeMillis() - Lock.leftAt < 1500) { check(); return; }
        AudioManager a = getSystemService(AudioManager.class);
        if (a == null || a.getMode() == AudioManager.MODE_NORMAL) cover();
    };

    /** No animation at all: after a longer sleep Android opens Lock like a new app and slides it in from the right, and it ignores our own animations there. */
    private void cover() {
        android.app.ActivityOptions o = android.app.ActivityOptions.makeCustomAnimation(this, R.anim.still, R.anim.still);
        /* We are the home app, and for that one Android shows the logo first whatever our theme says. */
        if (Build.VERSION.SDK_INT >= 33) o.setSplashScreenStyle(android.window.SplashScreen.SPLASH_SCREEN_STYLE_SOLID_COLOR);
        try { startActivity(new Intent(this, Lock.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION | Intent.FLAG_ACTIVITY_NO_ANIMATION), o.toBundle()); } catch (RuntimeException e) { /* Android's own lock screen is still there */ }
    }

    /* ===== Which apps are open, and what they last looked like ===== */

    static boolean isApp(Context c, String p) { return live != null ? live.isApp(p) : !p.equals(c.getPackageName()) && c.getPackageManager().getLaunchIntentForPackage(p) != null; }

    /** An app that was open before we started watching: no picture of it, but it can be opened and closed like the rest. */
    static Seen old(Context c, String p) {
        Seen s = new Seen();
        s.pkg = p;
        try { s.name = c.getPackageManager().getApplicationLabel(c.getPackageManager().getApplicationInfo(p, 0)).toString(); } catch (android.content.pm.PackageManager.NameNotFoundException x) { s.name = p; }
        seen.add(s);
        return s;
    }

    private boolean isApp(String p) {
        Boolean b = opens.get(p);
        if (b == null) { b = !p.equals(getPackageName()) && !p.equals("com.android.systemui") && !p.startsWith("com.android.launcher") && getPackageManager().getLaunchIntentForPackage(p) != null; opens.put(p, b); }
        return b;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (live != this || e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || e.getPackageName() == null) return;
        if (panelOn && "com.android.systemui".contentEquals(e.getPackageName())) sweep(Math.max(left, 4));
        String p = e.getPackageName().toString(), cls = String.valueOf(e.getClassName());
        if (cls.endsWith(".RecentsActivity")) {
            /* While a finger still holds Android's own swipe, anything opened over its list ends up underneath it and takes the taps. Nothing says when the finger lifts, so with Android's swipes its list stays. */
            long t = SystemClock.uptimeMillis();
            int n = ++asked;
            if (!gestures() && Style.prefs(this).getBoolean("recent", true)) ui.postDelayed(() -> { if (n == asked && Home.homeAt < t && live != null) startActivity(new Intent(this, Recent.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION)); }, 60);
            now = null;
            return;
        }
        if (!p.equals("com.android.systemui") && !p.equals(getPackageName()) && shows(p, cls)) appAt = SystemClock.uptimeMillis();
        if (isApp(p) || p.equals(getPackageName())) asked++;
        /* Our own app with the settings is an app like any other. The rest of us is not. */
        boolean hub = cls.equals(Hub.class.getName());
        if (p.equals(getPackageName()) && !hub) { if (cls.startsWith("op.blackhole")) now = null; return; }
        if (!hub && !isApp(p)) return;
        now = p;
        Seen s = null;
        for (Iterator<Seen> i = seen.iterator(); i.hasNext(); ) { Seen x = i.next(); if (x.pkg.equals(p)) { s = x; i.remove(); } }
        if (s == null) { s = new Seen(); s.pkg = p; try { s.name = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(p, 0)).toString(); } catch (android.content.pm.PackageManager.NameNotFoundException x) { s.name = p; } }
        s.at = System.currentTimeMillis();
        seen.add(0, s);
        while (seen.size() > KEEP) seen.remove(seen.size() - 1);
        ui.postDelayed(() -> { if (p.equals(now)) shoot(700); }, 1100);
    }

    /** Pictures the open app, at most once in this many milliseconds. Apps that forbid screenshots, like banks, stay without a picture. */
    void shoot(long gap) {
        String p = now;
        long t = SystemClock.uptimeMillis();
        if (Build.VERSION.SDK_INT < 30 || p == null || shooting || panelOn || t - shotAt < gap) return;
        shotAt = t;
        shooting = true;
        try {
            takeScreenshot(Display.DEFAULT_DISPLAY, work, new TakeScreenshotCallback() {
                @Override public void onSuccess(ScreenshotResult r) {
                    Bitmap big = null, small = null;
                    try { big = Bitmap.wrapHardwareBuffer(r.getHardwareBuffer(), r.getColorSpace()); } catch (RuntimeException e) { /* no picture then */ } finally { r.getHardwareBuffer().close(); }
                    Bitmap f = big;
                    if (f != null) ui.post(() -> { full = f; fullOf = p; fullAt = SystemClock.uptimeMillis(); Intent i = waiting; if (i != null) { ui.removeCallbacks(late); late.run(); } ui.postDelayed(() -> { if (full == f) full = null; }, 1300); });
                    if (f != null && f.getHeight() > f.getWidth()) small = shrink(f);
                    Bitmap b = small;
                    ui.post(() -> { shooting = false; if (b != null) for (Seen s : seen) if (s.pkg.equals(p)) s.shot = b; });
                }

                @Override public void onFailure(int code) { ui.post(() -> shooting = false); }
            });
        } catch (RuntimeException e) { shooting = false; }
    }

    private android.graphics.HardwareRenderer press;
    private android.graphics.RenderNode sheet;

    /** Half the size, made by the graphics chip and left there. Copying the full picture out of it took a tenth of a second and made the app underneath stutter. */
    private Bitmap shrink(Bitmap big) {
        int w = 360, h = Math.round(360f * big.getHeight() / big.getWidth());
        android.media.ImageReader to = android.media.ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 1, android.hardware.HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE | android.hardware.HardwareBuffer.USAGE_GPU_COLOR_OUTPUT);
        try {
            if (press == null) { press = new android.graphics.HardwareRenderer(); sheet = new android.graphics.RenderNode("shot"); press.setContentRoot(sheet); }
            sheet.setPosition(0, 0, w, h);
            android.graphics.Canvas c = sheet.beginRecording();
            c.drawBitmap(big, null, new android.graphics.Rect(0, 0, w, h), new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG));
            sheet.endRecording();
            press.setSurface(to.getSurface());
            press.start();
            press.createRenderRequest().setWaitForPresent(true).syncAndDraw();
            android.media.Image i = to.acquireNextImage();
            if (i == null) return null;
            android.hardware.HardwareBuffer b = i.getHardwareBuffer();
            Bitmap out = Bitmap.wrapHardwareBuffer(b, android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB));
            b.close();
            i.close();
            return out;
        } catch (RuntimeException e) { return null; } finally { if (press != null) { press.stop(); press.setSurface(null); } to.close(); }
    }

    private final java.util.concurrent.ExecutorService work = java.util.concurrent.Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "pictures"); t.setPriority(Thread.NORM_PRIORITY); return t; });
}
