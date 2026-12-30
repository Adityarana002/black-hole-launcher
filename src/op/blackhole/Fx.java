package op.blackhole;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;
import java.util.Random;

/** The short effects of the design: the bang when the phone starts, the flight to the other universe, comets, the charging swirl and the four rings. */
final class Fx extends View {
    private static final int BANG = 240;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float u;
    private final Geo geo;
    private float[] a, v, r, c;
    float boot = -1, flash, dive = -1, comet = -1, cx, cy;
    boolean blue;

    Fx(Context x, Geo geo, float u) { super(x); this.geo = geo; this.u = u; setVisibility(INVISIBLE); p.setStrokeCap(Paint.Cap.ROUND); }

    @Override public boolean hasOverlappingRendering() { return false; }

    void bang() {
        Random d = new Random();
        a = new float[BANG]; v = new float[BANG]; r = new float[BANG]; c = new float[BANG];
        for (int i = 0; i < BANG; i++) { float k = d.nextFloat(); a[i] = d.nextFloat() * Geo.TAU; v[i] = 60 + 640 * k * k; r[i] = 2; c[i] = d.nextFloat(); }
        flash = 1;
    }

    /** True while there is something to draw. */
    boolean step(float dt) {
        flash *= Math.exp(-dt * 4.5);
        if (flash < .01f) flash = 0;
        if (boot < 0) a = null;
        if (a != null) for (int i = 0; i < BANG; i++) { r[i] += v[i] * dt; v[i] *= Math.exp(-dt * .7); }
        boolean on = boot >= 0 || flash > 0 || dive >= 0 || comet >= 0;
        if ((getVisibility() == VISIBLE) != on) setVisibility(on ? VISIBLE : INVISIBLE);
        if (on) invalidate();
        return on;
    }

    @Override protected void onDraw(Canvas k) {
        k.save();
        k.scale(u, u);
        float y0 = geo.cy + 12;
        if (boot >= 0 && boot < .7f) { float m = boot / .7f; p.setColor(-1); k.drawCircle(180, y0, .6f + 2.6f * m * m, p); }
        if (a != null) {
            p.setStrokeWidth(1.4f);
            for (int i = 0; i < BANG; i++) {
                float o = 1 - r[i] / 470, l = Math.min(26, v[i] * .05f), x = (float) Math.cos(a[i]), y = (float) Math.sin(a[i]);
                if (o <= .01f) continue;
                p.setColor(c[i] < .6f ? 0xffffd2a8 : c[i] < .85f ? 0xffff7a33 : 0xffa9d4ff);
                p.setAlpha(Math.round(255 * Math.min(1, o)));
                k.drawLine(180 + r[i] * x, y0 + r[i] * y, 180 + (r[i] + l) * x, y0 + (r[i] + l) * y, p);
            }
        }
        if (dive >= 0) {
            float n = (float) Math.sin(Math.min(1, dive) * Math.PI);
            p.setColor(blue ? 0xffffd0a4 : 0xffa9d8ff);
            for (int i = 0; i < 110; i++) {
                double w = Math.abs(Math.sin(i * 91.7) * 43758.5) % 1 * 6.283, f = (Math.abs(Math.sin(i * 37.3) * 9631.7) + dive * 1.5) % 1, R = 20 + f * f * 430, S = R * (1 + .24 * n);
                p.setAlpha((int) (255 * n * f * .8));
                p.setStrokeWidth((float) (.6 + f * 1.4));
                k.drawLine((float) (180 + R * Math.cos(w)), (float) (geo.ch + R * Math.sin(w)), (float) (180 + S * Math.cos(w)), (float) (geo.ch + S * Math.sin(w)), p);
            }
        }
        if (comet >= 0) {
            float e = comet * comet * (1.6f - .6f * comet);
            for (int j = 19; j >= 0; j--) {
                float q = e - j * .016f, z = 1 - j / 20f;
                p.setColor(j < 3 ? -1 : Style.accent);
                p.setAlpha(Math.round(255 * z * .9f));
                p.setStrokeWidth(z * 3 + .4f);
                k.drawLine(way(q, true), way(q, false), way(q - .016f, true), way(q - .016f, false), p);
            }
        }
        if (flash > 0) { p.setColor(0xfffff3e6); p.setAlpha(Math.round(153 * flash)); k.drawRect(0, 0, 360, geo.real, p); }
        k.restore();
    }

    private float way(float m, boolean x) {
        m = Geo.clamp(m, 0, 1);
        float n = 1 - m;
        return x ? n * n * (cx > 180 ? -30 : 390) + 2 * m * n * (cx > 180 ? 60 : 300) + m * m * cx : n * n * 170 + 2 * m * n * 200 + m * m * cy;
    }

    /** Points of light that spiral into the hole while the phone charges. */
    static final class Swirl {
        private final float[] a = new float[90], r = new float[90];
        private final Random d = new Random(3);
        float on;

        Swirl() { for (int i = 0; i < 90; i++) { a[i] = i * 2.4f; r[i] = 60 + i * 2.6f; } }

        /** Gives true while it shows. */
        boolean step(float dt, boolean plugged, float light, Scene s, boolean still) {
            float to = plugged ? 1 : 0;
            on += (to - on) * (still ? 1 : Math.min(1, dt * 8));
            if (Math.abs(to - on) < .01f) on = to;
            if (on == 0) return false;
            for (int i = 0; i < 90; i++) {
                if (!still) { r[i] -= dt * (40 + 5200 / r[i]); a[i] += dt * (150 / Math.max(30, r[i])); }
                if (r[i] < 52) { r[i] = 300; a[i] = d.nextFloat() * Geo.TAU; }
                s.dot(s.x + r[i] * (float) Math.cos(a[i]), s.y + r[i] * (float) Math.sin(a[i]), 1.45f, Math.min(.85f, (300 - r[i]) / 170) * on * light);
            }
            return true;
        }
    }

    /** Hold the hole: storage, memory, battery and heat, one ring in each corner. */
    static final class Stats extends View {
        private final Paint t = new Paint(Style.TEXT), q = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float u;
        private final Geo geo;
        private final RectF o = new RectF();
        final float[] part = new float[4];
        final int[] n = new int[4];
        private float shown;

        Stats(Context c, Geo geo, float u) { super(c); this.geo = geo; this.u = u; setVisibility(INVISIBLE); q.setStyle(Paint.Style.STROKE); q.setStrokeCap(Paint.Cap.ROUND); t.setTextAlign(Paint.Align.CENTER); }

        void read(Context c, float charge, int heat) {
            android.os.StatFs f = new android.os.StatFs(android.os.Environment.getDataDirectory().getPath());
            part[0] = 1 - f.getAvailableBytes() / (float) Math.max(1, f.getTotalBytes());
            android.app.ActivityManager.MemoryInfo m = new android.app.ActivityManager.MemoryInfo();
            c.getSystemService(android.app.ActivityManager.class).getMemoryInfo(m);
            part[1] = 1 - m.availMem / (float) Math.max(1, m.totalMem);
            part[2] = charge;
            part[3] = Geo.clamp(heat / 68f, 0, 1);
            for (int i = 0; i < 3; i++) n[i] = Math.round(part[i] * 100);
            n[3] = heat;
            setContentDescription("Storage " + n[0] + " percent used, memory " + n[1] + " percent used, battery " + n[2] + " percent, heat " + heat + " degrees");
        }

        void show(float a) { if (a == shown) return; shown = a; setVisibility(a > .01f ? VISIBLE : INVISIBLE); setAlpha(Math.min(1, a * 1.6f)); invalidate(); }

        @Override protected void onDraw(Canvas k) {
            k.scale(u, u);
            for (int i = 0; i < 4; i++) {
                float x = i % 2 == 0 ? 77 : 283, y = i < 2 ? Math.max(112 + geo.pad, geo.cy - 202) : geo.cy + 214;
                o.set(x - 49, y - 49, x + 49, y + 49);
                q.setColor(0x33ffffff); q.setStrokeWidth(3); k.drawOval(o, q);
                q.setColor(Style.accent); q.setStrokeWidth(4); k.drawArc(o, -90, 360 * part[i] * shown, false, q);
                t.setTypeface(Style.num); t.setFontFeatureSettings("lnum"); t.setTextSize(19 * Style.type.size); t.setColor(-1);
                k.drawText(Math.round(n[i] * shown) + (i == 3 ? "\u00b0C" : "%"), x, y - 8.8f - (t.ascent() + t.descent()) / 2, t);
                t.setTypeface(Style.plain); t.setTextSize(13); t.setColor(Style.muted);
                k.drawText(new String[]{"Storage", "Memory", "Battery", "Heat"}[i], x, y + 12.8f - (t.ascent() + t.descent()) / 2, t);
            }
        }
    }
}
