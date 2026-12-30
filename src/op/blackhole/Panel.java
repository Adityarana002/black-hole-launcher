package op.blackhole;

import android.animation.ValueAnimator;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** The two panels from the top edge: notifications (left) and quick settings (right). Every number here is the design's own. */
final class Panel extends FrameLayout {
    /** Eighteen places in three groups of six: below the hole, its second page, and above the hole. In each, the first two are wide. */
    static final String FIRST = "wifi,data,bt,torch,quiet,flight,shot,gear,lock,power,open,buzz,place,hotspot,rotate,saver,night,cast";

    private final float U, by0, mid, rad, small;
    private float topY;
    private final Geo geo;
    private final Shade shade;
    private final Switches sw;
    final FrameLayout notes, quick;
    private final FrameLayout head, cards, tiles, clip, edit;
    private final ScrollView scroll;
    private final TextView none, clear, words, nt, qt, done, reset;
    private TextView spare;
    private final Ring ring;
    private final Slide slide;
    private final Bar bar;
    private final View pencil, filter;
    private final Parts.Dots dots;
    private final Net net;
    private final String[] slots = new String[18];
    private final List<TileView> shown = new ArrayList<>();
    /** ring, top or bottom: where the brightness is. */
    private String mode;
    boolean isQuick;
    /** 0 closed, 1 open. */
    float p;
    private ValueAnimator glide;
    private float page, x0, y0, base;
    private boolean closing, paging, editing, hinted;
    private VelocityTracker speed;
    private final Paint pic = new Paint(Paint.FILTER_BITMAP_FLAG), dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] stars = new float[300];

    Panel(Shade s, float U, Geo geo) {
        super(s);
        this.U = U;
        this.geo = geo;
        shade = s;
        sw = new Switches(s);
        setWillNotDraw(false);
        setClipChildren(false);
        float sf = (geo.vh - 780) / 2;
        boolean low = geo.small;
        by0 = geo.vh - (low ? 208 : 220) + geo.pad;
        mid = 405 + sf + geo.pad;
        rad = Math.min(104, by0 - geo.pad - 28 - 405 - sf);
        small = low ? 56 : 64;
        mode = Style.prefs(s).getString("bar", "ring");
        topY = (low ? 100 : 108) + geo.pad + (mode.equals("top") ? 58 : 0);
        java.util.Random z = new java.util.Random(7);
        for (int i = 0; i < stars.length; i += 3) { stars[i] = z.nextFloat() * 360; stars[i + 1] = z.nextFloat() * geo.real; stars[i + 2] = z.nextFloat(); }
        notes = new FrameLayout(s);
        quick = new FrameLayout(s);
        notes.setClipChildren(false);
        quick.setClipChildren(false);
        addView(notes, new LayoutParams(-1, -1));
        addView(quick, new LayoutParams(-1, -1));
        float ty = 44 + geo.pad;
        /* notifications */
        cards = new FrameLayout(s);
        cards.setClipChildren(false);
        scroll = new ScrollView(s);
        scroll.setDefaultFocusHighlightEnabled(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(OVER_SCROLL_NEVER);
        scroll.setClipChildren(false);
        scroll.addView(cards);
        /* How much of a card shows depends on where it is, so scrolling has to work it out again. */
        scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> { if (!isQuick) { cards(); invalidate(); } });
        put(notes, scroll, 0, 108 + geo.pad, 360, geo.vh - 108 - 52);
        head = put(notes, new FrameLayout(s), 0, 0, 360, 108 + geo.pad);
        nt = put(head, text(19, Style.num, -1), 28, ty, 200, 48);
        nt.setText("Notifications");
        nt.setGravity(Gravity.CENTER_VERTICAL);
        clear = put(head, text(14, Style.plain, Style.accent), 196, ty, 100, 48);
        clear.setText("Clear all");
        clear.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        clear.setPadding(0, 0, px(10), 0);
        clear.setOnClickListener(v -> clearAll());
        filter = put(head, new Icon(s, R.drawable.i_sliders, 22), 296, ty, 48, 48);
        filter.setContentDescription("Quick settings");
        filter.setOnClickListener(v -> { buzz(); show(true); enter(); });
        none = put(notes, text(16, Style.plain, Style.muted), 30, geo.cy + 185 * geo.hs + 18, 300, 60);
        none.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        /* quick settings */
        qt = put(quick, text(19, Style.num, -1), 28, ty, 240, 48);
        qt.setGravity(Gravity.CENTER_VERTICAL);
        pencil = put(quick, new Icon(s, R.drawable.i_pencil, 22), 296, ty, 48, 48);
        pencil.setContentDescription("Edit tiles");
        pencil.setOnClickListener(v -> edit(true));
        ring = put(quick, new Ring(s), 0, mid - 170, 360, 340);
        slide = put(quick, new Slide(s), 16, 0, 328, 48);
        words = put(quick, text(15, Style.plain, Style.muted), 40, 0, 280, 24);
        clip = put(quick, new FrameLayout(s), 0, by0 - 8, 360, 160);
        tiles = new FrameLayout(s);
        tiles.setClipChildren(false);
        clip.addView(tiles, new LayoutParams(px(720), -1));
        dots = put(quick, new Parts.Dots(s, U), 80, geo.vh - (low ? 80 : 70) + geo.pad - 7, 200, 20);
        dots.size = 3;
        net = new Net(s);
        quick.addView(net, new LayoutParams(-1, -1));
        edit = new FrameLayout(s);
        edit.setBackgroundColor(0xff060404);
        edit.setClickable(true);
        edit.setClipChildren(false);
        addView(edit, new LayoutParams(-1, -1));
        TextView et = put(edit, text(19, Style.num, -1), 28, ty, 200, 48);
        et.setText("Edit tiles");
        et.setGravity(Gravity.CENTER_VERTICAL);
        reset = put(edit, text(15, Style.plain, Style.muted), 224, ty, 60, 48);
        reset.setText("Reset");
        reset.setOnClickListener(v -> { fill(FIRST); mode("ring"); save(); buildEdit(); });
        done = put(edit, text(15, Style.firm, Style.accent), 288, ty, 56, 48);
        done.setText("Done");
        done.setOnClickListener(v -> edit(false));
        spare = text(13, Style.plain, Style.muted);
        edit.setVisibility(INVISIBLE);
        bar = put(this, new Bar(s, U, true), 0, 12 + geo.pad, 360, 28);
        fill(saved());
        setFocusable(true);
        setFocusableInTouchMode(true);
        show(false);
        place();
    }

    /** The layout from before had the group above the ring first, and two whole pages. */
    private String saved() {
        String s = Style.prefs(getContext()).getString("tiles18", null);
        /* Nobody moved a tile in version 0.3, so the design's own order may take over. */
        if (s != null) return s.equals("place,hotspot,rotate,saver,night,cast,buzz,shot,lock,power,open,gear,wifi,data,bt,torch,quiet,flight") ? FIRST : s;
        String old = Style.prefs(getContext()).getString("tiles", null);
        if (old == null || old.startsWith("wifi,data,bt,torch,quiet,flight,place,hotspot,rotate,saver,night,cast,buzz,shot,lock,power,open,gear,panel")) return FIRST;
        String[] a = java.util.Arrays.copyOf(old.split(",", -1), 24), o = new String[18];
        for (int i = 0; i < 6; i++) { o[i] = a[6 + i]; o[6 + i] = a[12 + i]; o[12 + i] = a[i]; }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 18; i++) b.append(i > 0 ? "," : "").append(o[i] == null ? "" : o[i]);
        return b.toString();
    }

    private void fill(String s) {
        String[] a = s.split(",", -1);
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < 18; i++) slots[i] = i < a.length && Switches.find(a[i]) != null && seen.add(a[i]) ? a[i] : null;
    }

    private int used() { int n = 0; for (String s : slots) if (s != null) n++; return n; }

    private void save() { StringBuilder o = new StringBuilder(); for (int i = 0; i < 18; i++) o.append(i > 0 ? "," : "").append(slots[i] == null ? "" : slots[i]); Style.prefs(getContext()).edit().putString("tiles18", o.toString()).apply(); }

    private int px(float v) { return Math.round(v * U); }

    private TextView text(float size, android.graphics.Typeface f, int color) {
        TextView t = new TextView(getContext());
        t.setTypeface(f);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * (f == Style.wide || f == Style.num ? Style.type.size : 1) * U * Math.min(1.2f, getResources().getConfiguration().fontScale));
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setPaintFlags(t.getPaintFlags() | Style.TEXT);
        return t;
    }

    private <V extends View> V put(FrameLayout in, V v, float x, float y, float w, float h) {
        LayoutParams l = new LayoutParams(px(w), px(h));
        l.leftMargin = px(x);
        l.topMargin = px(y);
        in.addView(v, l);
        return v;
    }

    private boolean locked() { KeyguardManager m = getContext().getSystemService(KeyguardManager.class); return m != null && m.isKeyguardLocked(); }

    /* ===== Opening and closing ===== */

    void show(boolean q) {
        isQuick = q;
        notes.setVisibility(q ? INVISIBLE : VISIBLE);
        quick.setVisibility(q ? VISIBLE : INVISIBLE);
        net.shut(false);
        if (editing) edit(false);
        if (q) { page = 0; build(); ring.set(sw.bright()); } else { scroll.scrollTo(0, 0); for (Card c : live) c.big = false; list(); }
        invalidate();
    }

    /** Quick settings settle in from a little above, when they take the place of the notifications. */
    private void enter() { quick.setAlpha(0); quick.setTranslationY(-16 * U); quick.animate().alpha(1).translationY(0).setDuration(Style.ms(600)).setInterpolator(Ease.SPRING).start(); }

    void watch(boolean on) {
        if (on) { Notes.changed = () -> post(() -> { if (!isQuick && !typing) list(); }); sw.watch(() -> post(this::refresh)); }
        else { Notes.changed = null; sw.rest(); falls.clear(); }
    }

    void drag(float v) { if (glide != null) glide.cancel(); p = Geo.clamp(v, 0, 1); s = p; sv = 0; place(); }

    void settle(boolean open, float v) {
        if (!open) shade.hush();
        if (glide != null) glide.cancel();
        float to = open ? 1 : 0;
        glide = ValueAnimator.ofFloat(p, to);
        glide.setDuration(Style.ms((long) Geo.clamp(Math.abs(to - p) * 280 / (1 + Math.abs(v)), 60, 280)));
        glide.setInterpolator(new DecelerateInterpolator(1.6f));
        glide.addUpdateListener(a -> { p = (float) a.getAnimatedValue(); if (!open) s = p; place(); if (p <= 0 && !open) shade.closed(); });
        glide.start();
        wake();
    }

    private void place() {
        bar.setAlpha(Geo.clamp(p * 1.5f - .5f, 0, 1));
        if (isQuick) { quick.setAlpha(p); quick.setTranslationY(-(1 - s) * 16 * U); }
        else cards();
        invalidate();
    }

    /* ===== What moves: the list opens on a spring, cards slide into place, and cleared ones fall into the hole. ===== */

    private float s, sv, cover, empty = 1, pulse;
    private long was;
    private boolean ticking;
    private final Runnable tick = () -> { ticking = false; if (isAttachedToWindow()) step(); };

    private void wake() { if (!ticking) { ticking = true; if (SystemClock.uptimeMillis() - was > 60) was = SystemClock.uptimeMillis() - 16; postOnAnimation(tick); } }

    private void step() {
        long now = SystemClock.uptimeMillis();
        float dt = Geo.clamp((now - was) / 1000f, 0, .05f) * Style.pace;
        was = now;
        boolean more = false;
        if (glide != null && glide.isRunning() && p > 0) {
            for (int i = 0; i < 4; i++) { float z = dt / 4; sv += ((1 - s) * 240 - sv * 28) * z; s += sv * z; }
            more = true;
        } else if (p >= 1 && (Math.abs(1 - s) > .002f || Math.abs(sv) > .02f)) { for (int i = 0; i < 4; i++) { float z = dt / 4; sv += ((1 - s) * 240 - sv * 28) * z; s += sv * z; } more = true; }
        else if (p >= 1) { s = 1; sv = 0; }
        float low = 0;
        for (Card c : live) if (!c.gone) low += c.high + 8;
        if (run != null) low += run.getHeight() / U;
        float wantC = low == 0 ? 0 : Geo.clamp((108 + low - 8 - (geo.cy - geo.pad) + 100) / 70, 0, 1), wantE = low == 0 ? 0 : 1;
        if (Math.abs(wantC - cover) > .01f) { cover += (wantC - cover) * Math.min(1, dt * 6); more = true; } else cover = wantC;
        if (Math.abs(wantE - empty) > .01f) { empty += (wantE - empty) * Math.min(1, dt * 5); more = true; } else empty = wantE;
        for (Card c : live) more |= c.step(dt);
        for (int i = falls.size(); i-- > 0; ) { Fall f = falls.get(i); f.t += dt / .5f; more = true; if (f.t >= 1) { falls.remove(i); pulse = .8f; f.end.run(); } }
        if (pulse > .01f) { pulse *= Math.exp(-dt * 3.2); more = true; } else pulse = 0;
        if (!isQuick) cards();
        place();
        if (more) wake();
    }

    /** Where every card is right now, and how much of it shows. */
    private void cards() {
        head.setTranslationY((s - 1) * 14 * U);
        head.setAlpha(Geo.clamp(p * 1.5f - .5f, 0, 1));
        none.setAlpha((1 - empty) * p);
        float k = Math.min(1.03f, .25f + .75f * s), room = geo.vh - 160, sy = scroll.getScrollY() / U, y = 0, last = 0;
        int i = 0;
        for (Card c : live) {
            float Y = c.y - sy, a = Geo.clamp((p - .1f - Math.min(i, 8) * .05f) / .45f, 0, 1), f = Geo.clamp(Math.min((Y + c.high) / c.high * 1.4f, (room - Y) / Math.min(c.high, tall())), 0, 1);
            c.setTranslationX(c.x * U);
            c.setTranslationY((c.y * k + (s - 1) * 14) * U);
            c.setRotation(c.x * .022f);
            c.setAlpha(a * f * (1 - Math.min(.8f, Math.abs(c.x) / 380)));
            last = c.y + c.high + 8;
            i++;
        }
        if (run != null) { run.setTranslationY((last * k + (s - 1) * 14) * U); float rh = Math.max(1, run.getHeight() / U); run.setAlpha(Geo.clamp((p - .1f - Math.min(i, 8) * .05f) / .45f, 0, 1) * Geo.clamp((last - sy + rh) / Math.min(rh, 76) * 1.4f, 0, 1)); }
        y = last + (run == null ? 0 : run.getHeight() / U);
        int h = px(Math.max(0, y - 8));
        if (cards.getMinimumHeight() != h) cards.setMinimumHeight(h);
    }

    private static final class Fall { Bitmap b; float x, y, t; Runnable end; }
    private final List<Fall> falls = new ArrayList<>();
    private final float[] way = new float[4], back = new float[4];

    @Override protected void dispatchDraw(Canvas c) {
        super.dispatchDraw(c);
        /* The panels lie over Android's bar at the bottom, so they draw the same one. */
        if (Shade.lined()) { boolean w = Shade.wide(); float x = w ? 54 : 18, y = w ? 14 : 24, h = w ? 4 : 3; dot.setStyle(Paint.Style.FILL); dot.setColor(Style.alpha(-1, (w ? .95f : .733f) * Math.min(1, p * 1.5f))); c.drawRoundRect((180 - x) * U, (geo.real - y) * U, (180 + x) * U, (geo.real - y + h) * U, 2 * U, 2 * U, dot); }
        for (Fall f : falls) {
            float m = Geo.clamp(f.t, 0, 1);
            if (m > .05f) {
                dot.setStyle(Paint.Style.STROKE);
                dot.setStrokeCap(Paint.Cap.ROUND);
                geo.spiral(f.x, f.y, m, way);
                float e = way[3];
                for (int j = 0; j < 22; j++) {
                    geo.spiral(f.x, f.y, Math.max(0, m - j * .014f), way);
                    geo.spiral(f.x, f.y, Math.max(0, m - (j + 1) * .014f), back);
                    dot.setColor(Style.alpha(Style.accent, .75f * (1 - j / 22f) * Math.min(1, e * 3)));
                    dot.setStrokeWidth(((1 - j / 22f) * (1 - e) * 4 + .6f) * U);
                    c.drawLine(way[0] * U, way[1] * U, back[0] * U, back[1] * U, dot);
                }
            }
            geo.spiral(f.x, f.y, m, way);
            float e = way[3], st = 1 + 1.7f * e * (1 - e * .35f), w = (float) Math.pow(1 - e, .6), a = (float) Math.toDegrees(way[2]);
            c.save();
            c.translate(way[0] * U, way[1] * U);
            c.rotate(a);
            c.scale(st * w, w / st);
            c.rotate(-a + (float) Math.toDegrees(e * 1.2f));
            pic.setAlpha(Math.round(255 * (m > .93f ? Math.min(1, (1 - m) * 14) : 1)));
            c.drawBitmap(f.b, -f.b.getWidth() / 2f, -f.b.getHeight() / 2f, pic);
            c.restore();
        }
    }

    @Override protected void onDraw(Canvas c) {
        c.drawColor(Style.alpha(0xff030202, Math.min(1, p * 1.25f)));
        dot.setStyle(Paint.Style.FILL);
        for (int i = 0; i < stars.length; i += 3) { dot.setColor(Style.alpha(-1, p * (.05f + .2f * stars[i + 2] * stars[i + 2]))); c.drawCircle(stars[i] * U, stars[i + 1] * U, (.35f + .5f * stars[i + 2]) * U, dot); }
        Bitmap b = Sky.still;
        if (b != null) {
            float r = (isQuick ? 146 * 205f / 225 * Math.min(1, rad / 104) : 146 * geo.hs) * (1 + .07f * pulse) * U, x = 180 * U, y = geo.ch * U, dim = isQuick ? 0 : .12f + .2f * empty + .63f * cover;
            pic.setAlpha(Math.round(255 * p * (1 - dim)));
            c.drawBitmap(b, null, new RectF(x - r, y - r, x + r, y + r), pic);
        }
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) { if (e.getAction() == KeyEvent.ACTION_UP) { if (editing) edit(false); else if (net.open() && net.form) net.typed(true); else if (net.open()) net.shut(true); else settle(false, 0); } return true; }
        return super.dispatchKeyEvent(e);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        float x = e.getRawX(), y = e.getRawY();
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { x0 = x; y0 = y; closing = paging = false; base = page; if (speed == null) speed = VelocityTracker.obtain(); speed.clear(); speed.addMovement(e); return false; }
        if (editing || net.open()) return false;
        speed.addMovement(e);
        float dx = (x - x0) / U, dy = (y - y0) / U;
        if (e.getActionMasked() != MotionEvent.ACTION_MOVE || Math.hypot(dx, dy) < 9) return false;
        if (Math.abs(dy) > Math.abs(dx) && dy < 0 && (isQuick || !scroll.canScrollVertically(1))) { closing = true; return true; }
        if (!isQuick && dy > Math.abs(dx) && !scroll.canScrollVertically(-1)) { buzz(); show(true); enter(); x0 = x; y0 = y; return true; }
        if (isQuick && Math.abs(dx) > Math.abs(dy) && y0 / U > by0 - 10 && dots.count > 1) { paging = true; return true; }
        return false;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (speed == null) speed = VelocityTracker.obtain();
        speed.addMovement(e);
        float dx = (e.getRawX() - x0) / U, dy = (e.getRawY() - y0) / U;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: x0 = e.getRawX(); y0 = e.getRawY(); return true;
            case MotionEvent.ACTION_MOVE:
                if (!closing && !paging && !editing && !net.open()) { if (dy < -9 && Math.abs(dy) > Math.abs(dx)) closing = true; else if (isQuick && Math.abs(dx) > 9 && y0 / U > by0 - 10 && dots.count > 1) paging = true; }
                if (closing) drag(1 + Math.min(0, dy) / 300);
                if (paging) turn(base - dx / 360);
                return true;
            default:
                speed.computeCurrentVelocity(1000);
                float vx = speed.getXVelocity() / U, vy = speed.getYVelocity() / U;
                if (closing) settle(Math.abs(vy) > 400 ? vy > 0 : p > .68f, vy / 1500);
                else if (paging) flip(Math.round(Geo.clamp(page - Geo.clamp(vx / 1000 * .5f, -.6f, .6f), 0, dots.count - 1)));
                else if (e.getActionMasked() == MotionEvent.ACTION_UP && Math.hypot(dx, dy) < 9 && !editing && !net.open()) settle(false, 0);
                closing = paging = false;
                return true;
        }
    }

    private void buzz() { performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); }

    private void turn(float v) { float m = Math.max(0, dots.count - 1); page = v < 0 ? v * .3f : v > m ? m + (v - m) * .3f : v; tiles.setTranslationX(-page * 360 * U); dots.at = page; dots.invalidate(); }

    private void flip(int to) { ValueAnimator a = ValueAnimator.ofFloat(page, to); a.setDuration(Style.ms(550)); a.setInterpolator(Ease.SNAP); a.addUpdateListener(v -> { float x = (float) v.getAnimatedValue(); page = x; tiles.setTranslationX(-x * 360 * U); dots.at = Geo.clamp(x, 0, dots.count - 1); dots.invalidate(); }); a.start(); if (to != Math.round(base)) buzz(); }

    /* ===== Notifications ===== */

    private boolean typing;
    private final List<Card> live = new ArrayList<>();
    private LinearLayout run;

    private float tall() { return getResources().getConfiguration().fontScale > 1.15f ? 88 : 76; }

    private void list() {
        typing = false;
        /* One card per app and sender. What is just running (charging, a player, USB) comes last and small, and stays off the lock screen, so the list matches the count there. */
        boolean shut = locked();
        java.util.LinkedHashMap<String, List<StatusBarNotification>> all = new java.util.LinkedHashMap<>();
        List<StatusBarNotification> on = new ArrayList<>();
        for (StatusBarNotification n : Notes.list()) {
            if (!n.isClearable()) { if (!shut) on.add(n); continue; }
            String k = n.getPackageName() + "|" + (Notes.hush(getContext(), n) ? "" : Notes.title(n));
            if (!all.containsKey(k)) all.put(k, new ArrayList<>());
            all.get(k).add(n);
        }
        List<Card> was = new ArrayList<>(live);
        live.clear();
        for (java.util.Map.Entry<String, List<StatusBarNotification>> m : all.entrySet()) {
            Card c = null;
            for (Card o : was) if (o.key.equals(m.getKey()) && !o.gone) c = o;
            if (c == null) { c = new Card(m.getKey()); cards.addView(c, new LayoutParams(px(328), -2)); }
            c.dress(m.getValue());
            live.add(c);
        }
        for (Card o : was) if (!live.contains(o)) cards.removeView(o);
        float y = 0;
        for (Card c : live) { if (c.y < -80 || p < .2f) c.y = y; y += c.high + 8; }
        if (run != null) cards.removeView(run);
        run = null;
        if (!on.isEmpty()) {
            run = new LinearLayout(getContext());
            run.setOrientation(LinearLayout.VERTICAL);
            TextView h = text(13, Style.plain, Style.muted);
            h.setText("Running now");
            h.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
            h.setPadding(px(14), 0, 0, 0);
            run.addView(h, new LinearLayout.LayoutParams(-1, px(34)));
            for (StatusBarNotification n : on) { LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, px(52)); l.bottomMargin = px(8); run.addView(slim(n), l); }
            LayoutParams l = new LayoutParams(px(328), -2);
            l.leftMargin = px(16);
            cards.addView(run, l);
            run.addOnLayoutChangeListener((v, a, b, c, d, e, f, g, i) -> { if (i - f != d - b) post(this::wake); });
        }
        none.setText(!live.isEmpty() || run != null ? "" : Notes.live == null ? "Turn on notification access in Customize, under More" : "All quiet out here");
        clear.setVisibility(live.isEmpty() ? INVISIBLE : VISIBLE);
        cards();
        wake();
    }

    /** The small kind, for things that are just running. */
    private View slim(StatusBarNotification n) {
        LinearLayout r = new LinearLayout(getContext());
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(px(14), 0, px(14), 0);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xff141110, 0xff100e0d});
        g.setCornerRadius(22 * U);
        g.setStroke(Math.max(1, Math.round(.7f * U)), 0x14ffffff);
        r.setBackground(g);
        r.addView(new Icon(getContext(), Notes.face(getContext(), n), 28), new LinearLayout.LayoutParams(px(28), px(28)));
        LinearLayout t = new LinearLayout(getContext());
        t.setOrientation(LinearLayout.VERTICAL);
        String head = Notes.title(n), body = Notes.text(n, false);
        t.addView(firm(line(head.isEmpty() ? Notes.app(getContext(), n) : head, 14, -1)), new LinearLayout.LayoutParams(-1, px(18.9f)));
        if (!body.isEmpty()) t.addView(line(body, 13, Style.muted), new LinearLayout.LayoutParams(-1, px(17.6f)));
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, -2, 1);
        l.leftMargin = px(10);
        r.addView(t, l);
        r.setContentDescription(Notes.app(getContext(), n) + ", " + head + ", " + body);
        r.setOnClickListener(v -> open(n));
        return r;
    }

    private TextView firm(TextView t) { t.setTypeface(Style.firm); return t; }

    private TextView line(String s, float size, int color) {
        TextView t = text(size, Style.plain, color);
        t.setText(s);
        t.setSingleLine();
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        return t;
    }

    private void clearAll() {
        int i = 0;
        buzz();
        for (Card c : new ArrayList<>(live)) { long d = 60L * i++; postDelayed(() -> c.fall(false), d); }
        postDelayed(() -> { Notes n = Notes.live; if (n != null) try { n.cancelAllNotifications(); } catch (RuntimeException e) { /* the list just closed */ } }, 520 + 60L * i);
    }

    private void open(StatusBarNotification s) {
        Notification n = s.getNotification();
        if (n.contentIntent == null) return;
        send(n.contentIntent, null, true);
        if ((n.flags & Notification.FLAG_AUTO_CANCEL) != 0 && Notes.live != null) Notes.live.cancelNotification(s.getKey());
    }

    private void send(PendingIntent i, Intent fill, boolean page) {
        Runnable go = () -> { try { i.send(getContext(), 0, fill); } catch (PendingIntent.CanceledException e) { /* the app took it back */ } if (page) settle(false, 0); };
        if (page && locked()) { settle(false, 0); Lock.ask(go); } else go.run();
    }

    private static String ago(long at) { long a = System.currentTimeMillis() - at; return a < 60000 ? "now" : a < 3600000 ? a / 60000 + " min" : a < 86400000 ? a / 3600000 + " h" : a / 86400000 + " d"; }

    private final class Card extends LinearLayout {
        final String key;
        List<StatusBarNotification> l;
        private final Lit lit = new Lit(U, 28, 0, 0);
        private View face;
        private float dx0, dy0;
        private boolean side;
        /** y and x on their springs, and how tall it is, in units. */
        float y = -90, vy, x, vx, high = 76;
        boolean big, gone;
        private VelocityTracker v;

        Card(String key) { super(Panel.this.getContext()); this.key = key; setOrientation(VERTICAL); setBackground(lit); high = tall(); }

        void dress(List<StatusBarNotification> l) {
            this.l = l;
            StatusBarNotification s = l.get(0);
            boolean hush = Notes.hush(getContext(), s);
            if (hush) big = false;
            lit.fill = Style.mix(Style.high, -1, .03f);
            lit.tone = Notes.tone(s);
            removeAllViews();
            float ch = tall(), fs = Math.min(1.2f, getResources().getConfiguration().fontScale), cp = Math.round((ch - (15 + 14) * 1.45f * fs) / 2);
            FrameLayout row = new FrameLayout(getContext());
            face = put(row, new Icon(getContext(), Notes.face(getContext(), s), 44), 12, (ch - 44) / 2, 44, 44);
            LinearLayout t = new LinearLayout(getContext()), top = new LinearLayout(getContext());
            t.setOrientation(VERTICAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            String app = Notes.app(getContext(), s), head = hush ? app : Notes.title(s);
            if (head.isEmpty()) head = app;
            TextView a = firm(line(head, 16, -1)), w = line(ago(s.getPostTime()), 14, Style.muted);
            w.measure(0, 0);
            a.setMaxWidth(px(204 - 8) - w.getMeasuredWidth());
            top.addView(a, new LayoutParams(-2, px(21.8f * fs)));
            LayoutParams wl = new LayoutParams(-2, px(21.8f * fs));
            wl.leftMargin = px(8);
            top.addView(w, wl);
            t.addView(top);
            StringBuilder say = new StringBuilder(app).append(", ").append(head);
            List<String> body = new ArrayList<>();
            if (hush) body.add(l.size() > 1 ? l.size() + " new, unlock to read" : "Unlock to read");
            else for (StatusBarNotification n : l) if (body.size() < 4) body.add(Notes.text(n, big));
            for (int i = 0; i < body.size(); i++) {
                say.append(", ").append(body.get(i));
                if (i > 0 && !big || body.get(i).isEmpty()) continue;
                TextView b = line(body.get(i), 14, Style.muted);
                if (big) { b.setSingleLine(false); b.setMaxLines(14); b.setLineSpacing(Math.max(0, 20.3f * U * fs - b.getPaint().getFontMetricsInt(null)), 1); }
                t.addView(b, new LayoutParams(-1, big ? -2 : px(20.3f * fs)));
            }
            FrameLayout.LayoutParams tl = new FrameLayout.LayoutParams(px(204), -2);
            tl.leftMargin = px(68);
            tl.topMargin = px(cp);
            tl.bottomMargin = px(cp);
            row.addView(t, tl);
            row.setMinimumHeight(px(ch));
            setContentDescription(say);
            if (!hush) {
                LinearLayout m = new LinearLayout(getContext());
                m.setGravity(Gravity.CENTER);
                if (l.size() > 1) { TextView n = text(13, Style.plain, Style.muted); n.setText(String.valueOf(l.size())); m.addView(n); }
                Icon d = new Icon(getContext(), R.drawable.i_down, 20);
                d.tint(Style.muted);
                d.setRotation(big ? 180 : 0);
                m.addView(d, new LayoutParams(px(l.size() > 1 ? 22 : 24), px(24)));
                m.setContentDescription((big ? "Show less from " : "Show more from ") + head);
                m.setOnClickListener(v -> { boolean to = !big; for (Card c : live) if (c.big && c != this) { c.big = false; c.dress(c.l); } big = to; dress(this.l); measureNow(); ((Icon) ((LinearLayout) v).getChildAt(((LinearLayout) v).getChildCount() - 1)).setRotation(to ? 180 : 0); wake(); });
                put(row, m, 276, (ch - 48) / 2, 48, 48);
            }
            addView(row, new LayoutParams(-1, -2));
            if (big) {
                LinearLayout acts = new LinearLayout(getContext());
                Notification.Action[] x = s.getNotification().actions;
                for (int i = 0; x != null && i < Math.min(2, x.length); i++) { final Notification.Action q = x[i]; acts.addView(key(String.valueOf(q.title), v -> act(q)), keyAt(i == 0)); }
                acts.addView(key("Clear", v -> fall(true)), keyAt(acts.getChildCount() == 0));
                acts.setPadding(px(10), 0, px(10), px(10));
                addView(acts, new LayoutParams(-1, px(58)));
            }
            measureNow();
        }

        private LayoutParams keyAt(boolean first) { LayoutParams p = new LayoutParams(0, px(48), 1); p.leftMargin = first ? 0 : px(8); return p; }

        private TextView key(String s, OnClickListener r) {
            TextView v = text(14, Style.plain, -1);
            v.setText(s);
            v.setSingleLine();
            v.setEllipsize(TextUtils.TruncateAt.END);
            v.setPadding(px(6), 0, px(6), 0);
            GradientDrawable g = new GradientDrawable();
            g.setColor(0x1fffffff);
            g.setCornerRadius(18 * U);
            v.setBackground(g);
            v.setOnClickListener(r);
            v.setOnTouchListener((q, e) -> { if (e.getActionMasked() == MotionEvent.ACTION_DOWN) Ease.press(q, true, .95f); else if (e.getActionMasked() != MotionEvent.ACTION_MOVE) Ease.press(q, false, .95f); return false; });
            return v;
        }

        private void measureNow() { measure(MeasureSpec.makeMeasureSpec(px(328), MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED); high = getMeasuredHeight() / U; setPivotX(164 * U); setPivotY(high / 2 * U); ((FrameLayout.LayoutParams) (getLayoutParams() == null ? new FrameLayout.LayoutParams(px(328), -2) : getLayoutParams())).leftMargin = px(16); }

        boolean step(float dt) {
            float to = 0;
            for (Card c : live) { if (c == this) break; if (!c.gone) to += c.high + 8; }
            boolean more = false;
            lit.hx = 164;
            lit.hy = geo.cy - geo.pad - 108 - y;
            if (Math.abs(to - y) > .2f || Math.abs(vy) > 3) { for (int i = 0; i < 4; i++) { float z = dt / 4; vy += ((to - y) * 300 - vy * 27) * z; y += vy * z; } more = true; } else { y = to; vy = 0; }
            if (!side && (x != 0 || vx != 0) && !gone) { for (int i = 0; i < 4; i++) { float z = dt / 4; vx += (-x * 300 - vx * 26) * z; x += vx * z; } if (Math.abs(x) < .3f && Math.abs(vx) < 3) x = vx = 0; more = true; }
            return more;
        }

        private void ready(boolean on) {
            if ((lit.arm > 0) == on) return;
            lit.arm = on ? 1 : 0;
            lit.invalidateSelf();
            face.animate().scaleX(on ? 1.16f : 1).scaleY(on ? 1.16f : 1).setDuration(Style.ms(500)).setInterpolator(Ease.SNAP).start();
            if (on) { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); pulse = Math.max(pulse, .7f); wake(); }
        }

        /** A cleared card falls into the hole and the rest close up. */
        void fall(boolean cancel) {
            if (gone || getWidth() == 0) return;
            gone = true;
            float a = getAlpha();
            Fall f = new Fall();
            f.b = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
            draw(new Canvas(f.b));
            f.x = 16 + 164 + x;
            f.y = 108 + geo.pad + y + high / 2 - scroll.getScrollY() / U;
            f.end = () -> { live.remove(this); cards.removeView(this); if (cancel) { Notes n = Notes.live; if (n != null) for (StatusBarNotification s : l) n.cancelNotification(s.getKey()); } };
            setVisibility(INVISIBLE);
            if (a > .05f) { falls.add(f); Tones.whoosh(getContext(), .42f); } else f.end.run();
            wake();
        }

        private void act(Notification.Action x) {
            RemoteInput free = null;
            if (x.getRemoteInputs() != null) for (RemoteInput r : x.getRemoteInputs()) if (r.getAllowFreeFormInput()) free = r;
            if (x.actionIntent == null) return;
            if (free == null) { send(x.actionIntent, null, false); return; }
            if (locked()) { settle(false, 0); Lock.ask(() -> { }); return; }
            typing = true;
            EditText e = new EditText(getContext());
            e.setTextColor(-1);
            e.setHintTextColor(Style.muted);
            e.setHint(free.getLabel() == null ? "Reply" : free.getLabel());
            e.setTypeface(Style.plain);
            e.setTextSize(TypedValue.COMPLEX_UNIT_PX, 15 * U);
            e.setSingleLine();
            e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
            final RemoteInput r = free;
            e.setOnEditorActionListener((v, id, k) -> {
                if (v.getText().length() == 0) return true;
                Intent f = new Intent();
                Bundle b = new Bundle();
                b.putCharSequence(r.getResultKey(), v.getText().toString());
                RemoteInput.addResultsToIntent(x.getRemoteInputs(), f, b);
                getContext().getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(v.getWindowToken(), 0);
                send(x.actionIntent, f, false);
                typing = false;
                removeView(v);
                measureNow();
                wake();
                return true;
            });
            removeViewAt(getChildCount() - 1);
            LayoutParams el = new LayoutParams(-1, px(48));
            el.leftMargin = el.rightMargin = el.bottomMargin = px(10);
            addView(e, el);
            measureNow();
            wake();
            e.requestFocus();
            e.postDelayed(() -> getContext().getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(e, 0), 120);
        }

        @Override public boolean dispatchTouchEvent(MotionEvent e) { lit.touch(e); return super.dispatchTouchEvent(e); }

        @Override public boolean onInterceptTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { dx0 = e.getRawX(); dy0 = e.getRawY(); side = false; if (v != null) v.recycle(); v = VelocityTracker.obtain(); }
            else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) track(e);
            return side;
        }

        private void track(MotionEvent e) { float a = Math.abs(e.getRawX() - dx0), b = Math.abs(e.getRawY() - dy0); if (!side && a > 9 * U && a > b) { side = true; dx0 = e.getRawX(); getParent().requestDisallowInterceptTouchEvent(true); } }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (v == null) v = VelocityTracker.obtain();
            MotionEvent r = MotionEvent.obtain(e);
            r.setLocation(e.getRawX(), e.getRawY());
            v.addMovement(r);
            r.recycle();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: return true;
                case MotionEvent.ACTION_MOVE:
                    track(e);
                    if (side) { x = (e.getRawX() - dx0) / U; ready(Math.abs(x) > 120); cards(); wake(); }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!side) { performClick(); return true; }
                    v.computeCurrentVelocity(1000);
                    float f = v.getXVelocity() / U;
                    side = false;
                    if (Math.abs(x) > 120 || Math.abs(f) > 550 && f * x > 0) { buzz(); fall(true); return true; }
                    vx = f;
                default: side = false; ready(false); wake(); return true;
            }
        }

        @Override public boolean performClick() { super.performClick(); open(l.get(0)); return true; }
    }

    static int mix(int c, float t) { float r = ((c >> 16) & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = (c & 255) / 255f; return Style.rgb(.055f + r * t, .05f + g * t, .05f + b * t); }

    /* ===== Tiles ===== */

    /** Where a tile sits: x (in the pages of its group), y, how wide, how high. */
    private void spot(int i, float[] o) {
        int g = i / 6, n = i % 6;
        boolean w = n < 2;
        o[0] = (w ? 16 + n * 168 : 16 + (n - 2) * 84) + (g == 1 ? 360 : 0);
        o[1] = (g == 2 ? topY : by0) + (w ? 0 : geo.small ? 62 : 72);
        o[2] = w ? 160 : 76;
        o[3] = small;
    }

    private void build() {
        tiles.removeAllViews();
        for (TileView t : shown) if (t.getParent() == quick) quick.removeView(t);
        shown.clear();
        float[] o = new float[4];
        boolean two = false;
        for (int i = 0; i < 18; i++) if (slots[i] != null) {
            spot(i, o);
            boolean up = i >= 12;
            two |= i / 6 == 1;
            TileView t = new TileView(getContext(), Switches.find(slots[i]), i % 6 < 2);
            t.x = o[0]; t.y = o[1];
            t.lit = new Lit(U, 28, 180 - o[0] % 360, geo.cy - o[1]);
            if (up) { put(quick, t, o[0], o[1], o[2], o[3]); quick.bringChildToFront(net); } else put(tiles, t, o[0], o[1] - by0 + 8, o[2], o[3]);
            shown.add(t);
            t.setOnClickListener(v -> tap((TileView) v));
            t.setOnLongClickListener(v -> hold((TileView) v));
        }
        dots.count = two ? 2 : 1;
        turn(Math.min(page, two ? 1 : 0));
        boolean r = mode.equals("ring");
        ring.setVisibility(r ? VISIBLE : INVISIBLE);
        slide.setVisibility(r ? INVISIBLE : VISIBLE);
        slide.setTranslationY(((mode.equals("top") ? (geo.small ? 96 : 104) + geo.pad : by0 - 56)) * U);
        words.setTranslationY((r ? mid + rad + (geo.small ? -2 : 6) : mid + (geo.small ? 46 : 84)) * U);
        qt.setText("Quick settings");
        for (TileView t : shown) t.set(sw.state(t.t.id), false);
        say();
    }

    private void guard(String id, Runnable r) { if (Switches.GUARDED.contains(id) && getContext().getSystemService(KeyguardManager.class).isDeviceLocked()) { settle(false, 0); Lock.ask(r); } else r.run(); }

    /** A short word where the brightness usually stands. */
    private void hint(String t) { hinted = true; words.setText(t); removeCallbacks(unhint); postDelayed(unhint, 2200); }

    private final Runnable unhint = () -> { hinted = false; say(); };

    private void say() { if (!hinted) words.setText(mode.equals("ring") ? "Brightness " + Math.round(5 + 95 * ring.v) + "%" : ""); }

    private boolean hold(TileView v) {
        if (v.state == Switches.NONE) { tap(v); return true; }
        if (more(v.t.id)) { performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); guard(v.t.id, () -> net.show(v)); return true; }
        if (v.t.page == null) return false;
        guard(v.t.id, () -> { sw.page(v.t.page); settle(false, 0); });
        return true;
    }

    /** These open a card of their own: what you are on, and what else is near. */
    private boolean more(String id) { return id.equals("wifi") || id.equals("bt") || id.equals("data") || id.equals("hotspot") && Hand.here(getContext()); }

    private void tap(TileView v) {
        if (v.arrow && v.state != Switches.NONE) { hold(v); return; }
        if (v.state == Switches.NONE) { buzz(); hint(v.t.id.equals("data") && sw.state("flight") == Switches.ON ? "Turn off Flight first" : v.t.id.equals("data") ? "There's no SIM in the phone" : "This phone doesn't have it"); return; }
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        guard(v.t.id, () -> {
            boolean here = sw.tap(v.t.id, shade);
            if (!here) settle(false, 0);
            else { Tones.tick(getContext()); v.set(v.state == Switches.ON ? Switches.OFF : Switches.ON, true); for (int ms : new int[]{350, 1200, 2600, 4500, 8000}) postDelayed(this::refresh, ms); }
        });
    }

    private void refresh() { for (TileView t : shown) t.set(sw.state(t.t.id), true); if (net.open()) net.fill(); }

    /** The size and shape of a tile, whichever place it is in. */
    private final class TileView extends View {
        final Switches.Tile t;
        boolean big, arrow;
        int state, badge;
        float x, y;
        Lit lit;
        private float on;
        private ValueAnimator glow;
        private final Drawable icon, plus, minus, next;
        private final Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.text.TextPaint w = new android.text.TextPaint(Style.TEXT);

        TileView(Context c, Switches.Tile t, boolean big) {
            super(c);
            this.t = t;
            this.big = big;
            icon = c.getResources().getDrawable(t.icon, null).mutate();
            plus = c.getResources().getDrawable(R.drawable.i_plus, null).mutate();
            next = c.getResources().getDrawable(R.drawable.i_right, null).mutate();
            minus = c.getResources().getDrawable(R.drawable.i_minus, null).mutate();
            setContentDescription(t.name);
            setFocusable(true);
        }

        void set(int s, boolean slow) {
            boolean was = state == Switches.ON;
            state = s;
            if (android.os.Build.VERSION.SDK_INT >= 30) setStateDescription(sw.words(t.id, s));
            float to = s == Switches.ON ? 1 : 0;
            if (glow != null) glow.cancel();
            if (!slow || was == (to == 1) && Math.abs(on - to) < .01f) on = to;
            else { glow = ValueAnimator.ofFloat(on, to); glow.setDuration(Style.ms(200)); glow.addUpdateListener(a -> { on = (float) a.getAnimatedValue(); invalidate(); }); glow.start(); }
            invalidate();
        }

        @Override public void setPressed(boolean on) { if (on != isPressed() && badge == 0) Ease.press(this, on, .95f); super.setPressed(on); }

        @Override public boolean dispatchTouchEvent(MotionEvent e) { if (e.getActionMasked() == MotionEvent.ACTION_DOWN) arrow = big && badge == 0 && more(t.id) && e.getX() > getWidth() - 46 * U; if (lit != null && state != Switches.NONE) { lit.touch(e); invalidate(); } return super.dispatchTouchEvent(e); }

        private float mid(float y) { return y - (w.ascent() + w.descent()) / 2; }

        @Override protected void onDraw(Canvas c) {
            float W = getWidth(), H = getHeight(), fs = Math.min(1.12f, getResources().getConfiguration().fontScale);
            boolean none = state == Switches.NONE;
            int ink = none ? 0xffa9a19b : -1;
            if (badge != 0) {
                /* in the editor */
                q.setStyle(Paint.Style.FILL);
                q.setColor(badge > 0 ? Style.mix(Style.ember, 0xff0a0706, .5f) : 0xff1b1512);
                c.drawRoundRect(new RectF(0, 0, W, H), Math.min(H / 2, 28 * U), Math.min(H / 2, 28 * U), q);
            } else { lit.setBounds(0, 0, (int) W, (int) H); lit.on = on; lit.dashed = none; lit.draw(c); }
            w.setTypeface(Style.plain);
            w.setColor(ink);
            if (big && badge == 0) {
                float s = 44 * U, l = 10 * U, y = (H - s) / 2, r = 18 * U;
                if (!none) {
                    q.setStyle(Paint.Style.FILL);
                    q.setShader(null);
                    q.setColor(0x1fffffff);
                    c.drawRoundRect(new RectF(l, y, l + s, y + s), r, r, q);
                    if (on > .01f) { q.setColor(-1); q.setShader(new LinearGradient(l, y, l + s, y + s, new int[]{Style.mix(Style.accent, -1, .55f), Style.accent}, new float[]{0, .7f}, Shader.TileMode.CLAMP)); q.setAlpha(Math.round(255 * on)); c.drawRoundRect(new RectF(l, y, l + s, y + s), r, r, q); q.setShader(null); }
                }
                pic(c, icon, l + s / 2, H / 2, 22 * U, on > .5f ? Style.onAccent : ink);
                boolean go = !none && more(t.id);
                if (go) pic(c, next, W - 17 * U, H / 2 + 9 * U, 16 * U, Style.muted);
                float tx = l + s + 8 * U, max = W - tx - 3 * U, a = 19.5f * U * fs, b = 16.9f * U * fs;
                w.setTextAlign(Paint.Align.LEFT);
                w.setTextSize(15 * U * fs);
                c.drawText(TextUtils.ellipsize(t.name, w, max, TextUtils.TruncateAt.END).toString(), tx, mid(H / 2 - (a + b) / 2 + a / 2), w);
                w.setTextSize(13 * U * fs);
                w.setColor(none ? ink : Style.muted);
                c.drawText(TextUtils.ellipsize(sw.words(t.id, state), w, max - (go ? 20 * U : 0), TextUtils.TruncateAt.END).toString(), tx, mid(H / 2 + (a + b) / 2 - b / 2), w);
            } else if (big) {
                w.setTextSize(13 * U * fs);
                w.setTextAlign(Paint.Align.LEFT);
                float tw = w.measureText(t.small), l = (W - 22 * U - 10 * U - tw) / 2;
                pic(c, icon, l + 11 * U, H / 2, 22 * U, ink);
                c.drawText(t.small, l + 32 * U, mid(H / 2), w);
            } else {
                w.setTextAlign(Paint.Align.CENTER);
                w.setTextSize(13 * U * fs);
                float gap = badge == 0 ? 3 * U : U, line = 13 * U * fs * (badge == 0 ? 1.22f : 1.25f), all = 22 * U + gap + line, y = (H - all) / 2;
                pic(c, icon, W / 2, y + 11 * U, 22 * U, badge == 0 && on > .5f ? Style.accent : ink);
                c.drawText(TextUtils.ellipsize(t.small, w, W - 2 * U, TextUtils.TruncateAt.END).toString(), W / 2, mid(y + 22 * U + gap + line / 2), w);
            }
            if (badge != 0) {
                float x = W - 7 * U, y = 5 * U;
                q.setStyle(Paint.Style.FILL);
                q.setColor(0xfff4ece6);
                c.drawCircle(x, y, 10 * U, q);
                pic(c, badge > 0 ? minus : plus, x, y, 14 * U, 0xff17110e);
            }
        }

        private void pic(Canvas c, Drawable d, float x, float y, float s, int color) { d.setTint(color); d.setBounds(Math.round(x - s / 2), Math.round(y - s / 2), Math.round(x + s / 2), Math.round(y + s / 2)); d.draw(c); }
    }

    /** One icon in the middle of its own touch area. */
    static final class Icon extends View {
        private final Drawable d;
        private final float size;
        Icon(Context c, int id, float size) { this(c, c.getResources().getDrawable(id, null).mutate(), size); d.setTint(-1); }
        Icon(Context c, Drawable d, float size) { super(c); this.d = d; this.size = size; u = Geo.screen(c)[0]; }
        private float u;
        /** For a page that has its own scale. */
        Icon unit(float u) { this.u = u; return this; }
        void tint(int c) { d.setTint(c); invalidate(); }
        @Override protected void onDraw(Canvas c) { float s = Math.min(size * u, Math.min(getWidth(), getHeight())) / 2, x = getWidth() / 2f, y = getHeight() / 2f; d.setBounds(Math.round(x - s), Math.round(y - s), Math.round(x + s), Math.round(y + s)); d.draw(c); }
    }

    /* ===== Brightness: a ring round the hole, or a slim bar above or below it ===== */

    private boolean light(float to) {
        if (!sw.bright(to)) { sw.page(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS); settle(false, 0); return false; }
        if ((int) (to * 10) != (int) (ring.v * 10)) buzz();
        ring.set(to);
        return true;
    }

    /** What both kinds share, so a screen reader can turn the light up and down. */
    private abstract class Lamp extends View {
        final Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        Lamp(Context c) { super(c); setContentDescription("Brightness"); setFocusable(true); }

        @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo n) { super.onInitializeAccessibilityNodeInfo(n); n.setClassName("android.widget.SeekBar"); n.addAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD); n.addAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD); n.setRangeInfo(android.view.accessibility.AccessibilityNodeInfo.RangeInfo.obtain(2, 0, 100, ring.v * 100)); }

        @Override public boolean performAccessibilityAction(int a, Bundle b) { boolean f = a == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD; if (f || a == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) { light(Geo.clamp(ring.v + (f ? .1f : -.1f), 0, 1)); return true; } return super.performAccessibilityAction(a, b); }
    }

    private final class Ring extends Lamp {
        float v = .5f;
        private float bubble;
        private boolean down;

        Ring(Context c) { super(c); }

        void set(float x) { v = x; say(); invalidate(); slide.invalidate(); }

        @Override protected void onDraw(Canvas c) {
            float cx = 180 * U, cy = 170 * U, r = rad * U, b = .05f + .95f * v;
            RectF o = new RectF(cx - r, cy - r, cx + r, cy + r);
            LinearGradient g = new LinearGradient(cx - r, 0, cx + r, 0, new int[]{Style.ember, Style.accent, -1}, new float[]{0, .55f, 1}, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            m.setRotate(-135, cx, cy);
            g.setLocalMatrix(m);
            q.setStyle(Paint.Style.STROKE);
            q.setStrokeCap(Paint.Cap.ROUND);
            q.setColor(-1);
            q.setShader(g);
            float[] wide = {34, 22, 13}, a = {.09f, .14f, .2f};
            for (int i = 0; i < 3; i++) { q.setStrokeWidth(wide[i] * U); q.setAlpha(Math.round(255 * v * a[i])); c.drawArc(o, 135, 270 * b, false, q); }
            q.setShader(null);
            q.setStrokeWidth(6 * U);
            q.setColor(0x2bffffff);
            c.drawArc(o, 135, 270, false, q);
            q.setColor(-1);
            q.setShader(g);
            q.setStrokeWidth(8 * U);
            c.drawArc(o, 135, 270 * b, false, q);
            q.setShader(null);
            q.setStrokeWidth(1.5f * U);
            if (rad >= 90) for (int i = 0; i < 28; i++) {
                double t = Math.toRadians(135 + i * 10);
                float x = (float) Math.cos(t), y = (float) Math.sin(t), in = r - 19 * U, out = r - (i % 9 != 0 ? 14 : 12) * U;
                q.setColor(i * 10 <= 270 * b + .1f ? Style.accent : 0x3dffffff);
                c.drawLine(cx + x * in, cy + y * in, cx + x * out, cy + y * out, q);
            }
            double t = Math.toRadians(135 + 270 * b);
            float x = (float) Math.cos(t), y = (float) Math.sin(t), kx = cx + r * x, ky = cy + r * y;
            q.setStyle(Paint.Style.FILL);
            q.setColor(-1);
            c.drawCircle(kx, ky, 15 * U, q);
            /* The knob is a small sun: its middle and its rays grow as the screen gets brighter. */
            q.setColor(0xff1c0f08);
            c.drawCircle(kx, ky, (2.6f + 1.8f * v) * U, q);
            q.setStyle(Paint.Style.STROKE);
            q.setStrokeCap(Paint.Cap.BUTT);
            q.setStrokeWidth((1.2f + 3 * v) * U);
            for (int i = 0; i < 8; i++) c.drawArc(new RectF(kx - 8 * U, ky - 8 * U, kx + 8 * U, ky + 8 * U), i * 45, 22.5f, false, q);
            if (bubble > .01f) {
                float bx = cx + (rad + 46) * x * U, by = cy + (rad + 38) * y * U;
                q.setStyle(Paint.Style.FILL);
                q.setColor(Style.alpha(0xff140c08, bubble));
                c.drawRoundRect(new RectF(bx - 24 * U, by - 14 * U, bx + 24 * U, by + 14 * U), 14 * U, 14 * U, q);
                q.setColor(Style.alpha(-1, bubble));
                q.setTypeface(Style.firm);
                q.setTextAlign(Paint.Align.CENTER);
                q.setTextSize(14 * U);
                c.drawText(Math.round(100 * b) + "%", bx, by - (q.ascent() + q.descent()) / 2, q);
            }
        }

        private void bubble(boolean on) { ValueAnimator a = ValueAnimator.ofFloat(bubble, on ? 1 : 0); a.setDuration(Style.ms(180)); a.addUpdateListener(x -> { bubble = (float) x.getAnimatedValue(); invalidate(); }); a.start(); }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float dx = e.getX() - 180 * U, dy = e.getY() - 170 * U, d = (float) Math.hypot(dx, dy) / U;
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { if (d < rad - 34 || d > rad + 30) return false; down = true; bubble(true); getParent().requestDisallowInterceptTouchEvent(true); }
            if (!down) return false;
            if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) { down = false; bubble(false); return true; }
            double a = (Math.toDegrees(Math.atan2(dy, dx)) - 135 + 720) % 360;
            float to = a > 315 ? 0 : Geo.clamp(((float) a / 270 - .05f) / .95f, 0, 1);
            /* It can't jump across the gap at the bottom from full to dark. */
            if (e.getActionMasked() == MotionEvent.ACTION_MOVE && Math.abs(to - v) > .5f) to = v > .5f ? 1 : 0;
            if (!light(to)) { down = false; return false; }
            return true;
        }
    }

    private final class Slide extends Lamp {
        private final Drawable sun;
        private float x0, v0;
        Slide(Context c) { super(c); sun = c.getResources().getDrawable(R.drawable.i_sun, null).mutate(); }

        @Override protected void onDraw(Canvas c) {
            float W = getWidth(), H = getHeight(), v = ring.v, x = W * (.16f + .84f * v);
            android.graphics.Path k = new android.graphics.Path();
            k.addRoundRect(new RectF(0, 0, W, H), H / 2, H / 2, android.graphics.Path.Direction.CW);
            c.save();
            c.clipPath(k);
            c.drawColor(0x1fffffff);
            q.setStyle(Paint.Style.FILL);
            q.setColor(-1);
            q.setShader(new LinearGradient(0, 0, x, 0, new int[]{Style.mix(Style.ember, 0xff0a0706, .78f), Style.ember, Style.accent, Style.mix(Style.accent, -1, .78f)}, new float[]{0, .48f, .82f, 1}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, x, H, q);
            q.setShader(null);
            c.restore();
            sun.setTint(-1);
            sun.setBounds(px(16), px(13), px(38), px(35));
            sun.draw(c);
            q.setColor(v > .85f ? Style.onAccent : -1);
            q.setTypeface(Style.plain);
            q.setTextSize(14 * U);
            q.setTextAlign(Paint.Align.RIGHT);
            c.drawText(Math.round(5 + 95 * v) + "%", W - 18 * U, H / 2 - (q.ascent() + q.descent()) / 2, q);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); v0 = ring.v; getParent().requestDisallowInterceptTouchEvent(true); }
            else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) light(Geo.clamp(v0 + (e.getRawX() - x0) / U / 276, 0, 1));
            return true;
        }
    }

    /* ===== Hold a tile to open it. The card grows out of the tile and shrinks back into it. ===== */

    private final class Net extends FrameLayout {
        private final View dim;
        private final LinearLayout card, facts, list;
        private final Icon turn;
        private final FrameLayout key;
        private final TextView name, sub, words;
        private TileView from;
        private String id;
        /** What the helper told last, what is being joined, and whether something is being typed. */
        private Bundle got;
        private String trying, drawn = "";
        private long tryAt, looked;
        private boolean form, fresh, looking;

        Net(Context c) {
            super(c);
            setVisibility(GONE);
            dim = new View(c);
            dim.setBackgroundColor(0xbb000000);
            dim.setOnClickListener(v -> shut(true));
            addView(dim, new LayoutParams(-1, -1));
            card = new LinearLayout(c);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(px(12), px(12), px(12), px(12));
            card.setClickable(true);
            LinearLayout h = new LinearLayout(c);
            h.setGravity(Gravity.CENTER_VERTICAL);
            key = new FrameLayout(c);
            turn = new Icon(c, R.drawable.i_wifi, 22);
            h.addView(key, new LinearLayout.LayoutParams(px(48), px(48)));
            LinearLayout t = new LinearLayout(c);
            t.setOrientation(LinearLayout.VERTICAL);
            name = line("", 17, -1);
            sub = line("", 13, Style.muted);
            t.addView(name);
            t.addView(sub);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1);
            tl.leftMargin = tl.rightMargin = px(12);
            h.addView(t, tl);
            FrameLayout x = new FrameLayout(c);
            x.addView(new Icon(c, R.drawable.i_down, 22), new LayoutParams(-1, -1));
            x.setBackground(flat(0x1fffffff, 18));
            x.setContentDescription("Close");
            x.setOnClickListener(v -> shut(true));
            h.addView(x, new LinearLayout.LayoutParams(px(48), px(48)));
            card.addView(h);
            facts = new LinearLayout(c);
            facts.setOrientation(LinearLayout.VERTICAL);
            facts.setPadding(px(14), px(10), px(14), px(10));
            facts.setBackground(flat(0x10ffffff, 18));
            card.addView(facts, under(8));
            words = text(14, Style.plain, Style.muted);
            words.setGravity(Gravity.LEFT);
            words.setPadding(px(6), 0, px(6), 0);
            card.addView(words, under(8));
            ScrollView s = new ScrollView(c);
            s.setDefaultFocusHighlightEnabled(false);
            s.setVerticalScrollBarEnabled(false);
            list = new LinearLayout(c);
            list.setOrientation(LinearLayout.VERTICAL);
            s.addView(list);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, 0, 1);
            sl.topMargin = px(8);
            card.addView(s, sl);
            LinearLayout f = new LinearLayout(c);
            TextView a = text(14, Style.plain, -1), b = text(14, Style.plain, Style.onAccent);
            a.setText("More settings");
            a.setBackground(flat(0x10ffffff, 24));
            a.setOnClickListener(v -> { sw.page(Switches.find(id).page); settle(false, 0); });
            b.setText("Done");
            b.setBackground(flat(Style.accent, 24));
            b.setOnClickListener(v -> shut(true));
            f.addView(a, new LinearLayout.LayoutParams(0, px(48), 1));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, px(48), 1);
            bl.leftMargin = px(8);
            f.addView(b, bl);
            card.addView(f, under(8));
            addView(card, new LayoutParams(px(328), px(324)));
        }

        private LinearLayout.LayoutParams under(float gap) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = px(gap); return p; }

        private GradientDrawable flat(int c, float r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(r * U); return g; }

        boolean open() { return getVisibility() == VISIBLE; }

        void show(TileView t) {
            from = t;
            id = t.t.id;
            got = null; trying = null; drawn = ""; form = fresh = looking = false; looked = 0;
            fill();
            int n = live() && (id.equals("hotspot") || sw.state(id) == Switches.ON) ? id.equals("wifi") ? 4 : 3 : Math.min(3, Math.max(1, list.getChildCount()));
            float h = Math.min(geo.vh - 150, (facts.getVisibility() == VISIBLE ? 280 : 192) + 56 * n), y = geo.real - geo.pad - 40 - h;
            LayoutParams l = (LayoutParams) card.getLayoutParams();
            l.leftMargin = px(16); l.topMargin = px(y); l.height = px(h);
            card.setLayoutParams(l);
            Lit b = new Lit(U, 28, 164, geo.cy - y);
            b.fill = Style.high;
            card.setBackground(b);
            setVisibility(VISIBLE);
            bringToFront();
            dim.setAlpha(0);
            dim.animate().alpha(1).setDuration(Style.ms(250)).start();
            float tx = t.x % 360 - 16;
            card.setPivotX(0);
            card.setPivotY(0);
            lift = 0;
            card.animate().cancel();
            card.setTranslationX(tx * U); card.setTranslationY((t.y - y) * U); card.setScaleX(t.getWidth() / (328 * U)); card.setScaleY(t.getHeight() / (h * U)); card.setAlpha(.3f);
            card.animate().translationX(0).translationY(0).scaleX(1).scaleY(1).alpha(1).setDuration(Style.ms(560)).setInterpolator(Ease.SPRING).withEndAction(null).start();
            from.setAlpha(0);
        }

        void shut(boolean slow) {
            if (!open()) return;
            Panel.this.removeCallbacks(again);
            if (id.equals("bt") && looking) Hand.ask(getContext(), "btscan", "stop", null, null);
            if (form) typed(false);
            if (from != null) from.setAlpha(1);
            if (!slow) { card.animate().cancel(); setVisibility(GONE); return; }
            LayoutParams l = (LayoutParams) card.getLayoutParams();
            dim.animate().alpha(0).setDuration(Style.ms(200)).start();
            card.animate().translationX(from.x % 360 * U - l.leftMargin).translationY(from.y * U - l.topMargin).scaleX(from.getWidth() / (328 * U)).scaleY((float) from.getHeight() / l.height).alpha(0).setDuration(Style.ms(200)).setInterpolator(new android.view.animation.PathInterpolator(.3f, 0, .6f, 1)).withEndAction(() -> setVisibility(GONE)).start();
        }

        void fill() {
            if (form) return;
            Switches.Tile t = Switches.find(id);
            boolean on = sw.state(id) == Switches.ON;
            key.removeAllViews();
            Icon i = new Icon(getContext(), t.icon, 22);
            i.tint(on ? Style.onAccent : -1);
            key.addView(i, new LayoutParams(-1, -1));
            key.setBackground(flat(on ? Style.accent : 0x1fffffff, 18));
            key.setContentDescription(t.name + (on ? ", on" : ", off"));
            key.setOnClickListener(v -> { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); if (!sw.tap(id, shade)) { settle(false, 0); return; } for (int ms : new int[]{120, 900, 2400, 4500, 8000}) Panel.this.postDelayed(Panel.this::refresh, ms); });
            name.setText(t.name);
            sub.setText(on ? sw.words(id, Switches.ON) : "Off");
            String[] f = on ? sw.facts(id) : new String[0];
            facts.setVisibility(f.length == 0 ? GONE : VISIBLE);
            facts.removeAllViews();
            for (int r = 0; r + 3 < f.length; r += 4) {
                LinearLayout row = new LinearLayout(getContext());
                for (int k = 0; k < 4; k += 2) {
                    LinearLayout one = new LinearLayout(getContext());
                    one.setOrientation(LinearLayout.VERTICAL);
                    one.addView(line(f[r + k], 12, Style.muted), new LinearLayout.LayoutParams(-1, px(15.6f)));
                    one.addView(line(f[r + k + 1], 14, -1), new LinearLayout.LayoutParams(-1, px(18.2f)));
                    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
                    p.rightMargin = k == 0 ? px(12) : 0;
                    row.addView(one, p);
                }
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
                p.topMargin = r == 0 ? 0 : px(6);
                facts.addView(row, p);
            }
            if (live() && (on || id.equals("hotspot"))) { words.setText(id.equals("wifi") ? "Networks near you" : id.equals("bt") ? "Your devices" : on ? "Others can join with this name and password." : "Turn it on to share your internet with other devices."); if (list.getChildCount() == 0 || drawn.isEmpty()) { list.removeAllViews(); drawn = " "; rows(); } poll(); return; }
            drawn = "";
            got = null;
            list.removeAllViews();
            boolean bt = id.equals("bt");
            words.setText(on ? bt ? "Your devices" : id.equals("wifi") ? "Other networks" : "Your SIM" : bt ? "Turn Bluetooth on to find your devices." : id.equals("wifi") ? "Turn Wi-Fi on to see the networks near you." : "Turn mobile data on to use the internet without Wi-Fi.");
            if (!on) return;
            for (String[] d : bt ? sw.devices() : new String[0][]) row(t, d[0], d[1]);
            if (bt) row(t, "Pair a new device", "Android shows what is near"); else if (id.equals("wifi")) row(t, "See networks near you", "Android shows the list"); else row(t, "SIM and data plan", "In Android's settings");
        }

        private boolean live() { return !id.equals("data") && Hand.here(getContext()); }

        private final Runnable again = this::poll;

        /** Asks what is near, again and again for as long as the card is open. */
        private void poll() {
            Panel.this.removeCallbacks(again);
            if (!open() && got != null || form || !Panel.this.isAttachedToWindow()) return;
            final String asked = id;
            long t = android.os.SystemClock.uptimeMillis();
            if (id.equals("wifi") && t - looked > 9000) { looked = t; Hand.ask(getContext(), "scan", null, null, null); }
            Hand.ask(getContext(), id.equals("wifi") ? "wifi" : id.equals("bt") ? "bt" : "hot", null, null, b -> {
                if (!open() || !asked.equals(id) || form) return;
                if (Hand.ok(b)) { got = b; rows(); }
                Panel.this.removeCallbacks(again);
                Panel.this.postDelayed(again, trying != null || got == null || got.getStringArray("names") == null ? 700 : 2200);
            });
        }

        private void rows() {
            if (got == null) { if (list.getChildCount() == 0) item(id.equals("hotspot") ? "One moment" : "Looking around", "", 0, false, null); return; }
            String[] n = got.getStringArray("names");
            if (n == null) n = new String[0];
            if (trying != null) {
                boolean in = trying.equals(got.getString("on"));
                if (in) { trying = null; Tones.tick(getContext()); performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); refresh(); return; }
                if (android.os.SystemClock.uptimeMillis() - tryAt > 16000) { words.setText("Couldn't join " + trying + (fresh ? ". Is the password right?" : ". Try again closer to it.")); if (fresh) Hand.ask(getContext(), "forget", trying, null, null); trying = null; }
            }
            StringBuilder k = new StringBuilder(id).append(trying);
            for (String x : got.keySet()) { Object o = got.get(x); k.append(x).append(o instanceof int[] ? java.util.Arrays.toString((int[]) o) : o instanceof boolean[] ? java.util.Arrays.toString((boolean[]) o) : o instanceof String[] ? java.util.Arrays.toString((String[]) o) : String.valueOf(o)); }
            if (k.toString().equals(drawn)) return;
            boolean first = drawn.length() < 2;
            drawn = k.toString();
            list.removeAllViews();
            if (id.equals("wifi")) {
                int[] bars = got.getIntArray("bars"), locks = got.getIntArray("locks");
                boolean[] known = got.getBooleanArray("known");
                String on = got.getString("on"), at = got.getString("joining");
                if (n.length == 0) item("Looking around", "", 0, false, null);
                for (int i = 0; i < n.length; i++) {
                    final String name = n[i];
                    final int lock = locks[i];
                    final boolean mine = known[i], here = name.equals(on);
                    item(name, here ? "Connected" : name.equals(trying) || trying == null && name.equals(at) ? "Connecting" : mine ? "Saved" : lock == 0 ? "No password" : lock == 3 ? "Company login" : "Password needed", bars[i] + 1, here, () -> {
                        if (trying != null) return;
                        if (here) forget(name);
                        else if (lock == 3 && !mine) { sw.page(android.provider.Settings.ACTION_WIFI_SETTINGS); settle(false, 0); }
                        else if (mine || lock == 0) join(name, null, lock);
                        else type("Password for " + name, "", 8, "Join", p -> join(name, p, lock));
                    });
                }
            } else if (id.equals("bt")) {
                String[] at = got.getStringArray("at");
                int[] st = got.getIntArray("state"), ch = got.getIntArray("charge");
                looking = got.getBoolean("looking");
                /* Yours first, then the way to find more, then what it found. */
                boolean asks = false;
                for (int i = 0; i <= n.length; i++) {
                    if (!asks && (i == n.length || st[i] < 2)) { asks = true; item(looking ? "Looking for devices" : "Find a new device", looking ? "Put yours in pairing mode" : "Pair headphones, a watch or a speaker", 4, false, () -> { if (!looking) Hand.ask(getContext(), "btscan", null, null, b -> poll()); }); }
                    if (i == n.length) break;
                    final int s = st[i];
                    final String where = at[i], name = n[i];
                    item(name, s == 3 ? ch[i] >= 0 ? "Connected, " + ch[i] + "% battery" : "Connected" : s == 1 ? "Pairing" : s == 2 ? where.equals(busy) ? "Connecting" : "Paired" : "New", 4, s == 3, () -> {
                        busy = s == 2 ? where : null;
                        Hand.ask(getContext(), s == 3 ? "btleave" : "btjoin", where, null, null);
                        /* Android asks for the pairing code itself, and would do that behind this panel. */
                        if (s == 0) settle(false, 0); else { drawn = " "; rows(); }
                    });
                }
            } else {
                final String name = got.getString("name", ""), pass = got.getString("pass");
                item(name, "Name", 0, false, () -> type("Name of your hotspot", name, 1, "Save", x -> hot(x, pass)));
                item(pass == null ? "None" : pass, "Password", 0, false, () -> type("Password for your hotspot", pass == null ? "" : pass, 8, "Save", x -> hot(name, x)));
            }
            if (first) for (int i = 0; i < list.getChildCount(); i++) { View v = list.getChildAt(i); v.setAlpha(0); v.setTranslationY(14 * U); v.animate().alpha(1).translationY(0).setStartDelay(Math.min(i, 6) * 28).setDuration(Style.ms(260)).setInterpolator(new DecelerateInterpolator()).start(); }
        }

        private String busy;

        private void hot(String name, String pass) { Bundle b = new Bundle(); b.putString("pass", pass); Hand.ask(getContext(), "hotname", name, b, x -> { if (!Hand.ok(x)) words.setText("Android didn't accept that name or password."); poll(); }); }

        private void join(String name, String pass, int lock) {
            trying = name;
            fresh = pass != null;
            tryAt = android.os.SystemClock.uptimeMillis();
            Bundle b = new Bundle();
            b.putString("pass", pass);
            b.putInt("lock", lock);
            words.setText("Joining " + name);
            Hand.ask(getContext(), "join", name, b, x -> { if (!Hand.ok(x)) { trying = null; words.setText("Couldn't join " + name + "."); } drawn = " "; poll(); });
        }

        private void forget(String name) {
            form = true;
            list.removeAllViews();
            words.setText("You're on " + name + ". If you forget it, the phone needs the password next time.");
            keys("Forget it", () -> { typed(false); Hand.ask(getContext(), "forget", name, null, x -> { looked = 0; poll(); }); });
        }

        private void keys(String go, Runnable r) {
            LinearLayout f = new LinearLayout(getContext());
            TextView a = text(14, Style.plain, -1), b = text(14, Style.plain, Style.onAccent);
            a.setText("Back");
            a.setBackground(flat(0x1fffffff, 24));
            a.setOnClickListener(v -> typed(true));
            b.setText(go);
            b.setBackground(flat(Style.accent, 24));
            b.setOnClickListener(v -> r.run());
            f.addView(a, new LinearLayout.LayoutParams(0, px(48), 1));
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, px(48), 1);
            l.leftMargin = px(8);
            f.addView(b, l);
            list.addView(f, under(8));
        }

        /** Back from typing to the list. */
        private void typed(boolean show) {
            form = false;
            getContext().getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(getWindowToken(), 0);
            if (lift != 0) { lift = 0; card.animate().translationY(0).setDuration(Style.ms(260)).setInterpolator(new DecelerateInterpolator()).start(); }
            list.removeAllViews();
            drawn = "";
            if (show || open()) fill();
        }

        private float lift;

        private void type(String what, String start, int least, String go, java.util.function.Consumer<String> done) {
            form = true;
            list.removeAllViews();
            words.setText(what);
            EditText e = new EditText(getContext());
            e.setTextColor(-1);
            e.setTypeface(Style.plain);
            e.setTextSize(TypedValue.COMPLEX_UNIT_PX, 16 * U);
            e.setSingleLine();
            /* You see what you type: it's your own network, and a hidden one is easy to get wrong. The keyboard is told not to learn it. */
            e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE | android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
            e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(least == 1 ? 32 : 63)});
            e.setPadding(px(16), 0, px(16), 0);
            e.setBackground(flat(0x1fffffff, 18));
            e.setContentDescription(what);
            e.setText(start);
            e.setSelection(e.length());
            Runnable ok = () -> { String s = e.getText().toString(); if (s.trim().isEmpty() || s.length() < least) { words.setText(least == 1 ? "It needs a name." : "A password has at least 8 characters."); buzz(); return; } typed(false); done.accept(s); };
            e.setOnEditorActionListener((v, i, k) -> { ok.run(); return true; });
            list.addView(e, new LinearLayout.LayoutParams(-1, px(52)));
            keys(go, ok);
            /* The keyboard takes the lower half, so the card moves up out of its way. */
            lift = geo.pad + 44 - ((LayoutParams) card.getLayoutParams()).topMargin / U;
            card.animate().translationY(lift * U).setDuration(Style.ms(300)).setInterpolator(new DecelerateInterpolator()).start();
            e.requestFocus();
            e.postDelayed(() -> getContext().getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(e, 0), 120);
        }

        /** One line of the list. bars: how strong it is, 1 to 4, or 0 for no icon. */
        private void item(String head, String body, int bars, boolean on, Runnable r) {
            LinearLayout v = new LinearLayout(getContext());
            v.setGravity(Gravity.CENTER_VERTICAL);
            v.setPadding(px(14), 0, px(14), 0);
            if (bars > 0) {
                Icon i = new Icon(getContext(), Switches.find(id).icon, 22);
                i.tint(on ? Style.accent : -1);
                i.setAlpha(on ? 1 : .3f + .175f * bars);
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(px(22), px(22));
                l.rightMargin = px(14);
                v.addView(i, l);
            }
            LinearLayout w = new LinearLayout(getContext());
            w.setOrientation(LinearLayout.VERTICAL);
            w.addView(line(head, 15, -1));
            if (!body.isEmpty()) w.addView(line(body, 13, on ? Style.accent : Style.muted));
            v.addView(w, new LinearLayout.LayoutParams(0, -2, 1));
            if (body.equals("Password needed")) { Icon k = new Icon(getContext(), R.drawable.i_lock, 16); k.tint(Style.muted); v.addView(k, new LinearLayout.LayoutParams(px(20), px(20))); }
            if (body.equals("Name") || body.equals("Password")) { Icon k = new Icon(getContext(), R.drawable.i_pencil, 16); k.tint(Style.muted); v.addView(k, new LinearLayout.LayoutParams(px(20), px(20))); }
            v.setBackground(on ? flat(0x14ffffff, 18) : null);
            if (r != null) {
                v.setOnClickListener(x -> { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); r.run(); });
                v.setOnTouchListener((q, e) -> { if (e.getActionMasked() == MotionEvent.ACTION_DOWN) Ease.press(q, true, .97f); else if (e.getActionMasked() != MotionEvent.ACTION_MOVE) Ease.press(q, false, .97f); return false; });
            }
            list.addView(v, new LinearLayout.LayoutParams(-1, px(56)));
        }

        private void row(Switches.Tile t, String head, String body) {
            LinearLayout r = new LinearLayout(getContext());
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(px(14), 0, px(14), 0);
            Icon i = new Icon(getContext(), t.icon, 22);
            i.tint(Style.muted);
            r.addView(i, new LinearLayout.LayoutParams(px(22), px(22)));
            LinearLayout w = new LinearLayout(getContext());
            w.setOrientation(LinearLayout.VERTICAL);
            w.addView(line(head, 15, -1));
            w.addView(line(body, 13, Style.muted));
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, -2, 1);
            l.leftMargin = px(14);
            r.addView(w, l);
            r.setOnClickListener(v -> { sw.page(t.page); settle(false, 0); });
            list.addView(r, new LinearLayout.LayoutParams(-1, px(56)));
        }
    }

    /* ===== Edit tiles: drag to move, tap to add or take away. Dropping on a full place swaps the two. ===== */

    private void mode(String m) { mode = m; topY = (geo.small ? 100 : 108) + geo.pad + (m.equals("top") ? 58 : 0); Style.prefs(getContext()).edit().putString("bar", m).apply(); }

    void change() { edit(true); }

    private void edit(boolean on) {
        if (on && getContext().getSystemService(KeyguardManager.class).isDeviceLocked()) { settle(false, 0); Lock.ask(() -> { }); return; }
        editing = on;
        edit.animate().cancel();
        if (on) {
            net.shut(false);
            buildEdit();
            edit.setVisibility(VISIBLE);
            edit.setAlpha(0);
            edit.setTranslationY(20 * U);
            edit.animate().alpha(1).translationY(0).setDuration(Style.ms(550)).setInterpolator(Ease.SPRING).withEndAction(null).start();
        } else { if (p > 0 && isQuick) build(); edit.animate().alpha(0).translationY(20 * U).setDuration(Style.ms(220)).setInterpolator(new DecelerateInterpolator()).withEndAction(() -> edit.setVisibility(INVISIBLE)).start(); }
    }

    private final float[][] place = new float[18][];
    private final View[] seats = new View[18];
    private final List<View> made = new ArrayList<>();
    private float spareY;

    private void buildEdit() {
        for (View v : made) edit.removeView(v);
        made.clear();
        edit.removeView(spare);
        boolean low = geo.small;
        float eh = low ? 48 : 52;
        float[] er = low ? new float[]{162, 278, 394, 510} : new float[]{176, 316, 456, 596};
        int[] order = {1, 2, 0};
        /* where the brightness goes */
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        Icon sun = new Icon(getContext(), R.drawable.i_sun, 22);
        sun.tint(Style.muted);
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(px(22), px(22));
        il.leftMargin = px(12);
        il.rightMargin = px(4);
        row.addView(sun, il);
        String[] ids = {"ring", "top", "bottom"}, names = {"Ring", "Bar on top", "Bar below"};
        for (int i = 0; i < 3; i++) {
            final String m = ids[i];
            boolean on = m.equals(mode);
            TextView b = text(13, Style.plain, on ? Style.onAccent : -1);
            b.setText(names[i]);
            b.setSelected(on);
            GradientDrawable g = new GradientDrawable();
            g.setColor(on ? Style.accent : 0xff1b1512);
            g.setCornerRadius(24 * U);
            b.setBackground(g);
            b.setOnClickListener(v -> { buzz(); mode(m); buildEdit(); });
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, px(48), 1);
            l.leftMargin = px(8);
            row.addView(b, l);
        }
        made.add(put(edit, row, 16, (low ? 94 : 98) + geo.pad, 328, 48));
        String[] words = {"Above the hole", "Below the hole", "Second page, swipe left for it"};
        for (int i = 0; i < 4; i++) {
            TextView t = i == 3 ? spare : text(13, Style.plain, Style.muted);
            t.setText(i == 3 ? "Not used, drag one up" : words[i]);
            t.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
            put(edit, t, 28, er[i] - 18 + geo.pad, 304, 16);
            if (i < 3) made.add(t);
        }
        for (int i = 0; i < 18; i++) {
            int j = i % 6;
            boolean w = j < 2;
            place[i] = new float[]{w ? 16 + j * 168 : 16 + (j - 2) * 84, er[order[i / 6]] + (w ? 0 : eh + 6) + geo.pad, w ? 160 : 76, eh};
            View seat = new View(getContext());
            seat.setBackground(seat(false));
            put(edit, seat, place[i][0], place[i][1], place[i][2], eh);
            seats[i] = seat;
            made.add(seat);
        }
        spareY = er[3] + geo.pad;
        int n = 0;
        for (Switches.Tile t : Switches.ALL) {
            int at = -1;
            for (int i = 0; i < 18; i++) if (t.id.equals(slots[i])) at = i;
            float[] o = at >= 0 ? place[at] : new float[]{16 + n % 4 * 84, spareY + n / 4 * (eh + 6), 76, eh};
            if (at < 0) n++;
            TileView v = new TileView(getContext(), t, o[2] > 100);
            v.badge = at >= 0 ? 1 : -1;
            v.setContentDescription((at < 0 ? "Add " : "Remove ") + t.name);
            /* The plus and minus stick out of the corner. */
            put(edit, v, o[0], o[1], o[2], eh);
            made.add(v);
            mover(v, at, t.id, o);
        }
    }

    private GradientDrawable seat(boolean on) { GradientDrawable g = new GradientDrawable(); g.setCornerRadius(28 * U); if (on) g.setStroke(Math.max(1, Math.round(1.5f * U)), Style.accent); else g.setStroke(Math.max(1, Math.round(U)), 0x33ffffff, 3 * U, 3 * U); return g; }

    /** Building anew inside a touch would cancel that touch, which would build anew. So it waits for the touch to end. */
    private void again() { post(() -> { if (editing) buildEdit(); }); }

    private void few() { spare.setText("Keep at least eight tiles"); removeCallbacks(back1); postDelayed(back1, 2600); }

    private final Runnable back1 = () -> { if (editing) spare.setText("Not used, drag one up"); };

    private int over(float x, float y) { for (int i = 0; i < 18; i++) if (x > place[i][0] - 4 && x < place[i][0] + place[i][2] + 4 && Math.abs(y - place[i][1] - place[i][3] / 2) < place[i][3] / 2 + 3) return i; return y > spareY - 12 ? -1 : -2; }

    private void mover(TileView v, int from, String id, float[] o) {
        float[] d = new float[3];
        v.setOnClickListener(q -> {
            buzz();
            if (from >= 0) { if (used() < 9) { few(); return; } slots[from] = null; } else { int i = 0; while (i < 18 && slots[i] != null) i++; if (i == 18) return; slots[i] = id; }
            save();
            again();
        });
        v.setOnTouchListener((q, e) -> {
            float dx = (e.getRawX() - d[0]) / U, dy = (e.getRawY() - d[1]) / U;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: d[0] = e.getRawX(); d[1] = e.getRawY(); d[2] = 0; return true;
                case MotionEvent.ACTION_MOVE:
                    if (d[2] == 0 && Math.hypot(dx, dy) > 7) { d[2] = 1; v.bringToFront(); v.setScaleX(1.06f); v.setScaleY(1.06f); v.setElevation(14 * U); performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); }
                    if (d[2] == 1) { v.setTranslationX(dx * U); v.setTranslationY(dy * U); int to = over(o[0] + o[2] / 2 + dx, o[1] + o[3] / 2 + dy); for (int i = 0; i < 18; i++) seats[i].setBackground(seat(i == to)); }
                    return true;
                case MotionEvent.ACTION_UP: {
                    if (d[2] == 0) { v.performClick(); return true; }
                    int to = over(o[0] + o[2] / 2 + dx, o[1] + o[3] / 2 + dy);
                    if (to >= 0 && to != from) { String was = slots[to]; slots[to] = id; if (from >= 0) slots[from] = was; performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); save(); }
                    else if (to == -1 && from >= 0) { if (used() < 9) few(); else { slots[from] = null; save(); } }
                    again();
                    return true;
                }
                default: again(); return true;
            }
        });
    }
}
