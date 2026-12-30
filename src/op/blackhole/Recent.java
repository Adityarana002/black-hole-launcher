package op.blackhole;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Bundle;
import android.text.TextPaint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

/** The apps you had open, each as it last looked. Swipe one up and the hole pulls it in. */
public final class Recent extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Style.own(getWindow());
        Style.load(this);
        android.widget.FrameLayout f = new android.widget.FrameLayout(this);
        Cards k = new Cards(this);
        f.addView(k);
        if (Flavor.FULL) { android.widget.FrameLayout.LayoutParams p = new android.widget.FrameLayout.LayoutParams(-1, Math.round(28 * k.U)); p.topMargin = Math.round((12 + k.geo.pad) * k.U); f.addView(new Bar(this, k.U, true), p); }
        setContentView(f);
    }

    @Override protected void onPause() { super.onPause(); if (!isFinishing()) { finish(); overridePendingTransition(0, 0); } }

    @Override public void finish() { super.finish(); overridePendingTransition(0, 0); }

    /** The app you came from is gone, so there is nothing to go back to but Home. */
    private boolean homeward;

    private void leave() {
        if (going) return;
        going = true;
        leftAt = android.os.SystemClock.uptimeMillis();
        final View all = getWindow().getDecorView();
        if (!homeward || all.getWidth() == 0) { solid(false); all.animate().alpha(0).setStartDelay(60).setDuration(Style.ms(150)).withEndAction(this::finish).start(); return; }
        final Bitmap b = Bitmap.createBitmap(Math.max(1, all.getWidth() / 2), Math.max(1, all.getHeight() / 2), Bitmap.Config.ARGB_8888);
        try { android.view.PixelCopy.request(getWindow(), b, ok -> { leftAt = android.os.SystemClock.uptimeMillis(); if (ok != android.view.PixelCopy.SUCCESS || !Shade.through(b, this::home, Style.at(R.style.Fade, R.style.Faden, R.style.Fadec))) home(); }, all.getHandler()); } catch (RuntimeException e) { home(); }
    }

    /** While this is see-through, Android thinks the app below is still in use, and puts the next one in front of us when that one closes. */
    private void solid(boolean on) { if (android.os.Build.VERSION.SDK_INT >= 30) setTranslucent(!on); }

    private boolean going;
    static long leftAt;

    private void home() {
        try { startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(getPackageName()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle()); } catch (RuntimeException e) { /* then Android decides */ }
        finish();
    }

    @Override public void onBackPressed() { leave(); }

    /** The Black Hole app with the settings, if it is open. */
    private ActivityManager.AppTask hub() { try { for (ActivityManager.AppTask t : getSystemService(ActivityManager.class).getAppTasks()) { ActivityManager.RecentTaskInfo i = t.getTaskInfo(); if (i.numActivities > 0 && i.baseActivity != null && i.baseActivity.getClassName().equals(Hub.class.getName())) return t; } } catch (RuntimeException e) { /* it just closed */ } return null; }

    private void close(String pkg) {
        /* Only its own screen may go. Closing it like the others would stop the lock screen, the panels and Home too. */
        if (pkg.equals(getPackageName())) { ActivityManager.AppTask t = hub(); if (t != null) t.finishAndRemoveTask(); Shade.seen.removeIf(s -> s.pkg.equals(pkg)); return; }
        Hand.ask(this, "close", pkg, null, null); try { getSystemService(ActivityManager.class).killBackgroundProcesses(pkg); } catch (RuntimeException e) { /* it was not running */ } Shade.seen.removeIf(s -> s.pkg.equals(pkg)); }

    /** One open app: where it stands in the row, how far it is pulled up, and where it was drawn last. */
    private static final class One { Shade.Seen s; Bitmap b; float ix, y, vy, gx, gy, gs = 1; boolean arm; }

    private static final class Gulp { Bitmap b; float x, y, s, t; }

    private final class Cards extends View {
        private static final int NX = 4, NY = 60;
        private static final float SQUASH = .13f, SUCK = .4f;
        private final float U = Math.min(getResources().getDisplayMetrics().widthPixels, 100000) / 360f, W, H, GAP, TOP;
        private final Geo geo;
        private final List<One> list = new ArrayList<>();
        private final List<Gulp> gulps = new ArrayList<>();
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG), q = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint t = new TextPaint(Style.TEXT);
        private final float[] verts = new float[(NX + 1) * (NY + 1) * 2], a3 = new float[3], b3 = new float[3];
        private final boolean from, still = android.provider.Settings.Global.getFloat(getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1) == 0;
        /** in: how far the screen has opened. dim: how far everything steps back for the card that is pulled up. */
        private float in, dim, pos, to, vel, pulse, x0, y0, base, grow = -1;
        private One held, grown;
        private final Shade.Seen came;
        private boolean down, side, moved, clearing;
        private long last;
        private VelocityTracker v;

        Cards(Context c) {
            super(c);
            android.util.DisplayMetrics m = new android.util.DisplayMetrics();
            getWindowManager().getDefaultDisplay().getRealMetrics(m);
            geo = new Geo(Math.max(m.heightPixels, m.widthPixels) / U);
            H = geo.vh - (geo.small ? 284 : 306);
            W = H * 360 / geo.real;
            GAP = W + 18;
            TOP = (geo.small ? 112 : 122) + geo.pad;
            boolean own = false;
            for (Shade.Seen s : Shade.seen) own |= s.pkg.equals(c.getPackageName());
            if (own && hub() == null) Shade.seen.removeIf(s -> s.pkg.equals(c.getPackageName())); else if (!own && hub() != null) Shade.old(c, c.getPackageName());
            for (Shade.Seen s : Shade.seen) { One o = new One(); o.s = s; o.ix = list.size(); o.b = shot(s); list.add(o); }
            /* Opened from inside an app: that app shrinks from the whole screen into its card. */
            from = getIntent().getBooleanExtra("from", false) && !list.isEmpty() && list.get(0).s.shot != null;
            /* After a restart or an update we have not seen these ourselves, but they are still open. */
            Hand.ask(c, "open", null, null, b -> {
                String[] a = Hand.ok(b) ? b.getStringArray("apps") : null;
                if (a == null || going || clearing) return;
                for (String p : a) { if (list.size() >= 8) break; boolean has = shut.contains(p) || !Shade.isApp(c, p); for (One o : list) has |= o.s.pkg.equals(p); if (has) continue; Shade.Seen s = Shade.old(c, p); One o = new One(); o.s = s; o.ix = list.size(); o.b = shot(s); list.add(o); }
                setContentDescription(list.isEmpty() ? "No open apps" : list.size() + " open apps");
                if (last == 0) last = System.nanoTime();
                invalidate();
            });
            came = from ? list.get(0).s : null;
            if (!getIntent().getBooleanExtra("from", false)) homeward = true;
            if (still) in = 1;
            setContentDescription(list.isEmpty() ? "No open apps" : list.size() + " open apps");
        }

        private Bitmap shot(Shade.Seen s) {
            if (s.shot != null) return s.shot;
            Bitmap b = Bitmap.createBitmap(180, Math.round(180 * H / W), Bitmap.Config.RGB_565);
            Canvas c = new Canvas(b);
            c.drawColor(Panel.mix(Style.rim, .12f));
            Bitmap l = Home.planetOf(s.pkg);
            if (l != null) c.drawBitmap(l, null, new RectF(40, b.getHeight() / 2f - 50, 140, b.getHeight() / 2f + 50), p);
            return b;
        }

        private void card(Canvas c, One o, float a) {
            float w = W * o.gs, h = H * o.gs, l = o.gx - w / 2, top = o.gy - h / 2, big = Math.max(0, (o.gs - 1) / (360 / W - 1)), r = 26 * o.gs * (1 - big);
            BitmapShader sh = new BitmapShader(o.b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            float k = Math.max(w / o.b.getWidth(), h / o.b.getHeight());
            m.setScale(k, k);
            m.postTranslate(l, top);
            sh.setLocalMatrix(m);
            p.setShader(sh);
            p.setAlpha(Math.round(255 * a));
            RectF b = new RectF(l, top, l + w, top + h);
            c.drawRoundRect(b, r, r, p);
            p.setShader(null);
            if (o.arm) { q.setStyle(Paint.Style.FILL); q.setColor(Style.alpha(Style.accent, .16f * a)); c.drawRoundRect(b, r, r, q); }
            q.setStyle(Paint.Style.STROKE);
            q.setStrokeWidth(.5f);
            q.setColor(-1);
            q.setAlpha(Math.round(48 * a));
            c.drawRoundRect(b, r, r, q);
        }

        /** The planet and the name, above the card. */
        private void label(Canvas c, One o, float a) {
            if (a < .01f) return;
            t.setTypeface(Style.wide);
            t.setTextSize(15 * Style.type.size);
            t.setTextAlign(Paint.Align.LEFT);
            t.setColor(-1);
            Bitmap l = Home.planetOf(o.s.pkg);
            String n = android.text.TextUtils.ellipsize(o.s.name, t, 170, android.text.TextUtils.TruncateAt.END).toString();
            float w = t.measureText(n), x = -(w + (l == null ? 0 : 41)) / 2, y = -H / 2 - 29;
            c.save();
            c.translate(o.gx, o.gy);
            c.scale(o.gs, o.gs);
            /* The kept picture of a planet has room round it, so it is drawn larger than the 32 it shows. */
            if (l != null) { float r = 16 * 5 / 3f; p.setAlpha(Math.round(255 * a)); c.drawBitmap(l, null, new RectF(x + 16 - r, y - r, x + 16 + r, y + r), p); x += 41; }
            t.setShadowLayer(14, 0, 0, Style.alpha(Style.accent, .75f * a));
            t.setAlpha(Math.round(255 * a));
            c.drawText(n, x, y - (t.ascent() + t.descent()) / 2, t);
            t.clearShadowLayer();
            c.restore();
        }

        @Override protected void onDraw(Canvas c) {
            long now = System.nanoTime();
            float dt = last == 0 ? .016f : Geo.clamp((now - last) / 1e9f, 0, .05f);
            last = now;
            dt *= Style.pace / 1.1f;
            boolean busy = down;
            if (in != 1) { in += (1 - in) * Math.min(1, dt * 9); if (1 - in < .004f) in = 1; if (in > .97f && !firm) { firm = true; post(() -> { if (!going) solid(true); }); } busy = true; }
            float m = held != null ? Math.min(1, Math.max(0, -held.y) / 150) : 0;
            boolean wait = false;
            /* The others make room so you see it fall in, but never keep you waiting for the next one. */
            if (held == null) for (Gulp g : gulps) { if (g.t < .36f) m = clearing ? 1 : .8f; if (g.t < .14f) wait = true; }
            if (dim != m) { dim += (m - dim) * (still ? 1 : Math.min(1, dt * (m > dim ? 22 : 9))); if (Math.abs(dim - m) < .004f) dim = m; busy = true; }
            if (!side && (pos != to || vel != 0)) { for (int j = 0; j < 4; j++) { float z = dt / 4; vel += ((to - pos) * 170 - vel * 22) * z; pos += vel * z; } if (still || Math.abs(to - pos) < .002f && Math.abs(vel) < .02f) { pos = to; vel = 0; } busy = true; }
            pulse *= Math.exp(-dt * 3.2f);
            if (pulse > .01f) busy = true;
            float xp = 0;
            if (grow >= 0) { grow += dt; float u = Math.min(1, grow / .27f); xp = 1 - (1 - u) * (1 - u) * (1 - u); busy = true; if (u >= 1) { grow = -1; xp = 1; final One g = grown; post(() -> enter(g)); } }
            if (entered) xp = 1;
            Bitmap hole = Home.haze == null ? Sky.still : null, home = Home.haze;
            float seen = from || home == null ? 1 : Math.min(1, in * 1.3f);
            if (home == null) c.drawColor(0xff040303);
            c.scale(U, U);
            if (home != null) {
                float g = 1 + .05f * pulse;
                p.setAlpha(Math.round(255 * seen));
                c.drawBitmap(home, null, new RectF(180 - 180 * g, geo.ch * (1 - g), 180 + 180 * g, geo.ch + (geo.real - geo.ch) * g), p);
                c.drawColor(Style.alpha(0xff030202, .42f * seen));
            } else stars(c);
            float r = (geo.small ? 250 : 300) * geo.hs * .5f * 1.3f * (1 + .07f * pulse);
            if (hole != null) { p.setAlpha(255); c.drawBitmap(hole, null, new RectF(180 - r, geo.ch - r, 180 + r, geo.ch + r), p); }
            for (int n = list.size() - 1; n >= -1; n--) {
                /* The one in the middle, or the one that is held, is drawn last. */
                int i = n < 0 ? list.indexOf(grown != null ? grown : held != null ? held : near()) : n;
                if (i < 0 || n >= 0 && list.get(i) == (grown != null ? grown : held != null ? held : near())) continue;
                One o = list.get(i);
                if (o.ix != i && !wait) { o.ix += (i - o.ix) * (still ? 1 : Math.min(1, dt * 11)); if (Math.abs(i - o.ix) < .004f) o.ix = i; busy = true; }
                if (o != held && (o.y != 0 || o.vy != 0)) { for (int j = 0; j < 4; j++) { float z = dt / 4; o.vy += (-o.y * 300 - o.vy * 25) * z; o.y += o.vy * z; } if (still || Math.abs(o.y) < .3f && Math.abs(o.vy) < 3) o.y = o.vy = 0; busy = true; }
                float d = o.ix - pos, e = Geo.clamp(in * 1.5f - Math.min(3, Math.abs(d)) * .16f, 0, 1), E = 1 - (1 - e) * (1 - e), pl = Geo.clamp(-o.y / 230, 0, 1), full = 360 / W;
                boolean me = grown == o, first = from && i == 0 && o.ix < .5f;
                float X = 180 + d * GAP + (o == held || me ? 0 : Math.signum(d) * (26 * dim + 150 * xp)), Y = TOP + H / 2 + o.y, k = (1 - Math.min(.07f, Math.abs(d) * .07f)) * (1 - .54f * pl);
                if (first) { X += (180 - X) * (1 - E); Y += (geo.real / 2 - Y) * (1 - E); k += (full - k) * (1 - E); } else { X = 180 + (X - 180) * E; Y = geo.ch + (Y - geo.ch) * E; k *= .1f + .9f * E; }
                if (me) { X += (180 - X) * xp; Y += (geo.real / 2 - Y) * xp; k += (full - k) * xp; }
                o.gx = X; o.gy = Y; o.gs = k;
                if (X + W * k / 2 < 0 || X - W * k / 2 > 360) continue;
                float al = first || me ? 1 : Math.min(1, e * 2.2f) * (o == held ? 1 : (1 - .85f * dim) * (1 - xp));
                card(c, o, al);
                label(c, o, al * (1 - xp) * (first ? E * E : 1) * Math.max(0, 1 - pl * 3.2f));
            }
            q.setStyle(Paint.Style.FILL);
            t.setTypeface(Style.plain);
            t.setTextAlign(Paint.Align.CENTER);
            if (!list.isEmpty()) {
                float a = (1 - xp) * (1 - .7f * dim) * in;
                t.setTextSize(14);
                float w = t.measureText("Close all") / 2 + 24, y = TOP + H + 22;
                RectF o = new RectF(180 - w, y, 180 + w, y + 48);
                q.setColor(Style.high);
                q.setAlpha(Math.round(255 * a));
                c.drawRoundRect(o, 24, 24, q);
                q.setStyle(Paint.Style.STROKE);
                q.setStrokeWidth(.5f);
                q.setColor(0x24ffffff);
                q.setAlpha(Math.round(36 * a));
                c.drawRoundRect(o, 24, 24, q);
                t.setColor(-1);
                t.setAlpha(Math.round(255 * a));
                c.drawText("Close all", 180, y + 24 - (t.ascent() + t.descent()) / 2, t);
            } else if (gulps.isEmpty() && !clearing) {
                t.setTextSize(15);
                t.setColor(Style.muted);
                c.drawText(Shade.live == null ? "Turn on the Black Hole service in Customize" : "Nothing is open", 180, geo.cy + (geo.small ? 120 : 150) + 10, t);
            }
            if (!gulps.isEmpty()) { gulp(c, dt); busy = true; }
            if (busy) invalidate(); else last = 0;
        }

        private One near() { One n = null; for (One o : list) if (n == null || Math.abs(o.ix - pos) < Math.abs(n.ix - pos)) n = o; return n; }

        private final float[] dots = new float[90 * 3];
        { java.util.Random d = new java.util.Random(7); for (int i = 0; i < dots.length; i++) dots[i] = d.nextFloat(); }

        private void stars(Canvas c) { q.setStyle(Paint.Style.FILL); q.setColor(0xfffff2e6); for (int i = 0; i < dots.length; i += 3) { q.setAlpha(Math.round(14 + 46 * dots[i + 2] * dots[i + 2])); c.drawCircle(dots[i] * 360, dots[i + 1] * geo.real, .55f, q); } }

        /** Where one slice of the card is on its way in: x, y and how far it has gone. */
        private void slice(float f, float p, float X, float foot, float hh, float[] o) {
            float u = Geo.clamp(p * 1.7f - f * .7f, 0, 1), e = u * u * (.3f + .7f * u);
            double dx = X - 180, dy = foot - f * hh - geo.ch, R = Math.hypot(dx, dy) * (1 - e), t = Math.atan2(dy, dx) + e * e * 4.4 + e * .5;
            o[0] = (float) (180 + R * Math.cos(t)); o[1] = (float) (geo.ch + R * Math.sin(t)); o[2] = e;
        }

        /** First the card squashes into a small slab above the hole. Then the end nearest the hole goes in, and the rest is pulled out thin behind it, turning and heating up as it falls. */
        private void gulp(Canvas c, float dt) {
            float S1 = 128 / H, Y1 = geo.ch - (geo.small ? 122 : 176), hot = 0;
            int layer = c.saveLayer(0, Math.max(0, TOP - 60), 360, Math.min(geo.real, geo.ch + 220), null);
            for (int n = gulps.size() - 1; n >= 0; n--) {
                Gulp g = gulps.get(n);
                g.t += dt;
                float a = Math.min(1, g.t / SQUASH), A = a * a * (3 - 2 * a), p = Math.max(0, (g.t - SQUASH) / SUCK), X = g.x + (180 + (g.x - 180) * .45f - g.x) * A, Y = g.y + (Y1 - g.y) * A, s = g.s + (S1 - g.s) * A, sq = (float) Math.sin(a * Math.PI) * .16f, w = W * s * (1 + sq), hh = H * s * (1 - sq);
                if (p >= 1) { gulps.remove(n); eaten(); continue; }
                this.p.setAlpha(255);
                if (p == 0) { One o = new One(); o.b = g.b; o.gx = X; o.gy = Y; o.gs = s; BitmapShader sh = new BitmapShader(g.b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); Matrix m = new Matrix(); m.setScale(w / g.b.getWidth(), hh / g.b.getHeight()); m.postTranslate(X - w / 2, Y - hh / 2); sh.setLocalMatrix(m); this.p.setShader(sh); c.drawRoundRect(new RectF(X - w / 2, Y - hh / 2, X + w / 2, Y + hh / 2), 26 * s, 26 * s, this.p); this.p.setShader(null); continue; }
                int k = 0;
                for (int j = 0; j <= NY; j++) {
                    /* From the top of the picture down: the foot is the end that goes in first. */
                    float f = 1 - j / (float) NY;
                    slice(Math.min(1, f + .5f / NY), p, X, Y + hh / 2, hh, a3);
                    slice(Math.max(0, f - .5f / NY), p, X, Y + hh / 2, hh, b3);
                    float dx = b3[0] - a3[0], dy = b3[1] - a3[1], l = (float) Math.hypot(dx, dy), e = (a3[2] + b3[2]) / 2, wide = (w * (float) Math.pow(1 - e, 1.15) + 1.2f) * (e > .99f ? 0 : 1), ox = l < .001f ? 1 : dy / l, oy = l < .001f ? 0 : -dx / l, mx = (a3[0] + b3[0]) / 2, my = (a3[1] + b3[1]) / 2;
                    for (int i = 0; i <= NX; i++) { float z = (i / (float) NX - .5f) * wide; verts[k++] = mx + ox * z; verts[k++] = my + oy * z; }
                }
                c.drawBitmapMesh(g.b, NX, NY, verts, 0, null, 0, this.p);
                pulse = Math.max(pulse, .5f * p);
                hot = Math.max(hot, Math.min(1, p * 3));
            }
            if (hot > 0) {
                /* It heats up as it gets close, and vanishes at the edge of the dark. */
                float k = (geo.small ? 250 : 300) * geo.hs * .15f * (1 + .07f * pulse);
                q.setStyle(Paint.Style.FILL);
                q.setColor(-1);
                q.setAlpha(Math.round(255 * hot));
                q.setShader(new android.graphics.RadialGradient(180, geo.ch, 190, new int[]{0xf2fff4e4, 0xccffe2be, Style.alpha(Style.accent, .55f), Style.accent & 0xffffff}, new float[]{0, .3f, .58f, 1}, Shader.TileMode.CLAMP));
                q.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_ATOP));
                c.drawRect(0, 0, 360, geo.real, q);
                q.setAlpha(255);
                q.setShader(new android.graphics.RadialGradient(180, geo.ch, k * 1.15f, new int[]{0xff000000, 0xff000000, 0}, new float[]{0, .55f / 1.15f, 1}, Shader.TileMode.CLAMP));
                q.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OUT));
                c.drawCircle(180, geo.ch, k * 1.15f, q);
                q.setXfermode(null);
                q.setShader(null);
            }
            c.restoreToCount(layer);
        }

        private void eaten() { pulse = 1.5f; performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); if (list.isEmpty() && gulps.isEmpty()) postDelayed(Recent.this::leave, still ? 0 : 260); }

        private void quit(One o) {
            int i = list.indexOf(o);
            if (i < 0 || grown != null) return;
            list.remove(i);
            shut.add(o.s.pkg);
            close(o.s.pkg);
            if (from && o.s == came) homeward = true;
            if (list.isEmpty()) homeward = true;
            to = Math.max(0, Math.min(list.size() - 1, i < to ? to - 1 : to));
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            Tones.whoosh(Recent.this, .5f);
            if (still) { eaten(); return; }
            Gulp g = new Gulp();
            g.b = o.b; g.x = o.gx == 0 ? 180 : o.gx; g.y = o.gy == 0 ? geo.cy : o.gy; g.s = o.gs;
            gulps.add(g);
            invalidate();
        }

        private boolean entered, firm;
        private final java.util.Set<String> shut = new java.util.HashSet<>();

        /** The card has grown to the whole screen, right where the app was left, so the app can take over. */
        private void enter(One o) {
            entered = true;
            invalidate();
            /* The helper goes back to the very screen that was left. The icon's way in can start the app over, like when a link or a notification had opened it. */
            if (Hand.here(Recent.this) && !o.s.pkg.equals(getPackageName())) { Hand.ask(Recent.this, "back", o.s.pkg, null, b -> { if (!Hand.ok(b)) start(o); }); return; }
            start(o);
        }

        private void start(One o) {
            Intent go = getPackageManager().getLaunchIntentForPackage(o.s.pkg);
            try { if (go != null) { startActivity(go, ActivityOptions.makeCustomAnimation(Recent.this, 0, 0).toBundle()); return; } } catch (RuntimeException e) { /* it was removed */ }
            entered = false; grown = null;
            list.remove(o);
            close(o.s.pkg);
            invalidate();
        }

        private void tapped(float x, float y) {
            if (grown != null) return;
            float w = 52, b = TOP + H + 22;
            if (!list.isEmpty() && y > b - 4 && y < b + 52 && Math.abs(x - 180) < w) {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                clearing = true;
                int n = 0;
                for (One o : new ArrayList<>(list)) postDelayed(() -> quit(o), still ? 0 : n++ * 70L);
                return;
            }
            for (One o : list) if (Math.abs(x - o.gx) < W * o.gs / 2 && Math.abs(y - o.gy) < H * o.gs / 2) { performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); grown = o; if (still) enter(o); else grow = 0; invalidate(); return; }
            leave();
        }

        private float rubber(float d, float m) { return Math.signum(d) * (1 - 1 / (Math.abs(d) * .55f / m + 1)) * m; }

        private void move(float x, float y) {
            float dx = x - x0, dy = y - y0;
            if (!moved && Math.hypot(dx, dy) > 9) {
                moved = true;
                if (list.isEmpty() || grown != null || clearing) return;
                if (Math.abs(dx) > Math.abs(dy)) { side = true; base = pos; }
                else for (One o : list) if (Math.abs(x0 - o.gx) < W * o.gs / 2 && Math.abs(y0 - o.gy) < H * o.gs / 2) held = o;
                /* The next card is still sliding in, but it is the one you mean. */
                if (!side && held == null && !list.isEmpty() && Math.abs(x0 - 180) < W / 2 && y0 > TOP && y0 < TOP + H) held = list.get(Math.max(0, Math.min(list.size() - 1, Math.round(to))));
            }
            if (side) { float at = base - dx / GAP, m = Math.max(0, list.size() - 1); pos = at < 0 ? rubber(at * GAP, 120) / GAP : at > m ? m + rubber((at - m) * GAP, 120) / GAP : at; vel = 0; }
            if (held != null) { held.y = dy > 0 ? rubber(dy, 90) : dy; held.vy = 0; boolean a = held.y < -84; if (a != held.arm) { held.arm = a; if (a) { performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); pulse = Math.max(pulse, .8f); } } }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX() / U, y = e.getY() / U;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: x0 = x; y0 = y; down = true; side = moved = false; held = null; base = pos; if (v != null) v.recycle(); v = VelocityTracker.obtain(); v.addMovement(e); break;
                case MotionEvent.ACTION_MOVE: if (v != null) { v.addMovement(e); move(x, y); } break;
                default: {
                    if (v == null) return true;
                    /* A busy phone can skip straight from down to up, and that was still a swipe. */
                    if (!moved) { v.addMovement(e); move(x, y); }
                    v.computeCurrentVelocity(1000);
                    float vx = v.getXVelocity() / U, vy = v.getYVelocity() / U;
                    v.recycle();
                    v = null;
                    boolean cancel = e.getActionMasked() == MotionEvent.ACTION_CANCEL;
                    if (side) to = Math.max(0, Math.min(list.size() - 1, Math.round(pos - vx * .0011f)));
                    else if (held != null) { One o = held; held = null; o.arm = false; if (!cancel && (o.y < -84 || vy < -550 && o.y < -14)) quit(o); }
                    else if (!moved && !cancel) tapped(x, y);
                    down = side = moved = false;
                    held = null;
                }
            }
            if (last == 0) last = System.nanoTime();
            invalidate();
            return true;
        }
    }
}
