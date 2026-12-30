package op.blackhole;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

/** The small pieces that sit above the sky. */
final class Parts {
    static int mix(int c, float t) { int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255; return 0xff000000 | Math.round(255 + (r - 255) * t) << 16 | Math.round(255 + (g - 255) * t) << 8 | Math.round(255 + (b - 255) * t); }

    /** The glowing clock and the date. Painted once a minute and kept as a picture. Only when the minute changes does it move: the old digits come undone and fall into the hole. */
    static final class Clock extends View {
        private static final float TOP = 88, H = 54, S = H / 100;
        private static final float[][] made = new float[11][];
        private static final class Glyph { char c; float f = 1, x, x0, to, t; int kind; boolean done; Glyph(char c, float x, int kind, float t) { this.c = c; this.x = x0 = to = x; this.kind = kind; this.t = t; } }

        private final float u;
        private final Geo geo;
        private String time = "", date = "";
        private Bitmap pic;
        private java.util.List<Glyph> move;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), q = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint t = new TextPaint(Style.TEXT);
        private final float[] at = new float[4];

        Clock(Context c, Geo geo, float u) { super(c); this.geo = geo; this.u = u; }

        /** Gives true when a digit changed and is now falling. */
        boolean set(String time, String date, boolean fall) {
            if (time.equals(this.time) && date.equals(this.date)) return false;
            String was = this.time;
            this.time = time;
            if (out) { this.date = date; pic = null; setContentDescription(time + ", " + date); invalidate(); return false; }
            this.date = date;
            setContentDescription(time + ", " + date);
            move = null;
            if (fall && was.length() == time.length() && !was.equals(time)) {
                java.util.List<Glyph> a = glyphs(was), b = glyphs(time);
                move = new java.util.ArrayList<>();
                int n = 0;
                for (int i = 0; i < a.size(); i++) {
                    Glyph g = a.get(i), h = b.get(i);
                    if (g.c == h.c) { g.to = h.x; g.kind = 0; move.add(g); }
                    else { move.add(new Glyph(g.c, g.x, 1, -n * .14f)); move.add(new Glyph(h.c, h.x, 2, -.7f - n * .14f)); n++; }
                }
            }
            pic = null;
            invalidate();
            return move != null;
        }

        void dress() { pic = null; invalidate(); }

        /** Draws "08" in another font, for the choice of fonts. bare: without the light round the digits. */
        private boolean bare;
        void sample(Canvas k, Style.Type o) {
            Style.Type was = Style.type;
            boolean pale = Style.pale;
            Style.type = o;
            Style.pale = false;
            bare = true;
            k.save();
            k.translate(0, -geo.pad);
            int l = o.kind == 'l' ? k.saveLayer(0, 0, 360, geo.pad + 300, null) : -1;
            for (Glyph g : glyphs("08")) digit(k, g, 1, o.kind == 'l');
            if (l >= 0) k.restoreToCount(l);
            k.restore();
            bare = false;
            Style.type = was;
            Style.pale = pale;
        }

        @Override public boolean hasOverlappingRendering() { return false; }

        boolean moving() { return move != null && !(out && gone); }

        /** out: the digits were swallowed because the clock was tapped. gone: the last one is in. */
        private boolean out, gone;
        private float light = -1;

        void swallow() { move = new java.util.ArrayList<>(); out = true; gone = false; light = -1; int i = 0; for (Glyph g : glyphs(time)) { g.kind = 1; g.f = 2.4f; g.t = -i++ * .07f; move.add(g); } pic = null; invalidate(); }

        void back(boolean still) { if (!out) return; out = gone = false; move = null; pic = null; if (!still) { move = new java.util.ArrayList<>(); int i = 0; for (Glyph g : glyphs(time)) { g.kind = 2; g.f = 1.9f; g.t = -.1f - i++ * .08f; move.add(g); } } invalidate(); }

        /** A streak of light that runs through the digits. */
        void sweep() { if (move == null && Style.type.kind != 'd') light = 0; }

        boolean lit() { return light >= 0; }

        /** The digits bend the hole a little while they are on their way in. */
        boolean pulls() { if (move != null && !gone) for (Glyph g : move) if (g.kind == 1 && g.t > .2f && !g.done) return true; return false; }

        /** Moves the falling digits on. Gives how many reached the hole just now. */
        int step(float dt) {
            if (light >= 0) { light += dt * 1.15f; if (light > 1.35f || move != null) light = -1; invalidate(); }
            if (move == null || out && gone) return 0;
            int hit = 0;
            boolean left = false;
            for (Glyph g : move) {
                g.t += dt * g.f;
                if (g.kind == 1) { if (g.t < 1.42f) left = true; else if (!g.done) { g.done = true; hit++; } }
                else { float f = Geo.clamp(g.t / (g.kind == 2 ? .75f : .5f), 0, 1); if (f < 1) left = true; if (g.kind == 0) g.x = g.x0 + (g.to - g.x0) * (1 - (float) Math.pow(1 - f, 2.2)); }
            }
            if (!left) { if (out) gone = true; else { move = null; pic = null; } }
            invalidate();
            return hit;
        }

        /** A digit as points at even steps, so any part of its line can be drawn. */
        private static float[] dots(char c) {
            int d = c == ':' ? 10 : c - '0';
            if (made[d] != null) return made[d];
            if (d == 10) return made[d] = new float[]{2.5f, 30, 2.5f, 70};
            float[] l = Digits.line(d);
            Path w = new Path();
            w.moveTo(l[0], l[1]);
            for (int i = 2; i < l.length; i += 2) w.lineTo(l[i], l[i + 1]);
            android.graphics.PathMeasure m = new android.graphics.PathMeasure(w, false);
            int n = Math.round(m.getLength() / 2.5f);
            float[] o = new float[(n + 1) * 2], xy = new float[2];
            for (int i = 0; i <= n; i++) { m.getPosTan(m.getLength() * i / n, xy, null); o[i * 2] = xy[0]; o[i * 2 + 1] = xy[1]; }
            return made[d] = o;
        }

        private java.util.List<Glyph> glyphs(String s) {
            float gap = 6 + Style.type.lw, k = S * Style.type.sx, w = -gap;
            for (char c : s.toCharArray()) w += (c == ':' ? 5 * S : Digits.width(c - '0') * k) + gap;
            float x = 180 - w / 2;
            java.util.List<Glyph> o = new java.util.ArrayList<>();
            for (char c : s.toCharArray()) { o.add(new Glyph(c, x, 0, 0)); x += (c == ':' ? 5 * S : Digits.width(c - '0') * k) + gap; }
            return o;
        }

        @Override protected void onDraw(Canvas k) {
            if (pic == null && getWidth() > 0) paint();
            if (pic != null) k.drawBitmap(pic, 0, 0, null);
            if (light >= 0 && move == null && !Style.pale) shine(k);
            if (move == null) return;
            k.save();
            k.scale(u, u);
            for (Glyph g : move) if (g.kind == 1) fall(k, g); else if (g.kind == 0) digit(k, g, 1, false); else if (g.t > 0) { float f = 1 - (float) Math.pow(1 - Geo.clamp(g.t / .75f, 0, 1), 2.2); digit(k, g, f, false); spark(k, g, f); }
            k.restore();
        }

        private void shine(Canvas k) {
            k.save();
            k.scale(u, u);
            float lw = Style.type.lw;
            for (int pass = 0; pass < 2; pass++) {
                pen(null, pass == 0 ? Style.accent : -1, pass == 0 ? lw + 7 : lw * .6f);
                p.setAlpha(Math.round(255 * (pass == 0 ? .2f : .6f) * Math.min(1, (1.35f - light) * 3)));
                int i = 0;
                for (Glyph g : glyphs(time)) {
                    float a = Geo.clamp(light - .24f - i * .05f, 0, 1), b = Geo.clamp(light - i++ * .05f, 0, 1);
                    if (g.c == ':' || b <= a) continue;
                    float[] d = dots(g.c);
                    float sx = S * Style.type.sx, y0 = geo.pad + TOP;
                    int n = d.length / 2 - 1, s = Math.round(n * a), e = Math.round(n * b);
                    Path w = new Path();
                    w.moveTo(g.x + d[s * 2] * sx, y0 + d[s * 2 + 1] * S);
                    for (int j = s + 1; j <= e; j++) w.lineTo(g.x + d[j * 2] * sx, y0 + d[j * 2 + 1] * S);
                    k.drawPath(w, p);
                }
            }
            k.restore();
        }

        private void paint() {
            pic = Bitmap.createBitmap(getWidth(), Math.round((geo.pad + 168) * u), Bitmap.Config.ARGB_8888);
            Canvas k = new Canvas(pic);
            k.scale(u, u);
            t.setTypeface(Style.thin);
            t.setFontFeatureSettings("lnum");
            t.setTextSize(12.5f * Style.type.size);
            t.setColor(Style.quiet());
            t.setTextAlign(Paint.Align.CENTER);
            k.drawText(date, 180, geo.pad + 69, t);
            if (move == null) for (Glyph g : glyphs(time)) digit(k, g, 1, true);
        }

        private Path line(Glyph g, float to) {
            float[] d = dots(g.c);
            Path w = new Path();
            float sx = S * (g.c == ':' ? 1 : Style.type.sx), y0 = geo.pad + TOP;
            int n = d.length / 2, e = Math.round((n - 1) * to);
            if (g.c == ':') { for (int i = 0; i < 2; i++) w.addCircle(g.x + d[i * 2] * S, y0 + d[i * 2 + 1] * S, 1, Path.Direction.CW); return w; }
            w.moveTo(g.x + d[0] * sx, y0 + d[1] * S);
            for (int i = 1; i <= e; i++) w.lineTo(g.x + d[i * 2] * sx, y0 + d[i * 2 + 1] * S);
            return w;
        }

        private void pen(Shader s, int c, float w) { p.reset(); p.setAntiAlias(true); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Style.type.kind == 'x' ? Paint.Cap.BUTT : Paint.Cap.ROUND); p.setStrokeJoin(Style.type.kind == 'x' ? Paint.Join.MITER : Paint.Join.ROUND); p.setColor(c); p.setShader(s); p.setStrokeWidth(w); }

        /** glow: with its light round it, which is only worth doing once, for the kept picture. */
        private void digit(Canvas k, Glyph g, float to, boolean glow) {
            float lw = Style.type.lw * (bare ? 1.12f : 1), top = geo.pad + TOP;
            char kind = Style.type.kind;
            Shader rim = new LinearGradient(0, top - 5, 0, top + H + 5, Style.accent, Style.rim, Shader.TileMode.CLAMP), lit = new LinearGradient(0, top, 0, top + H, new int[]{0xffffffff, 0xffffffff, mix(Style.accent, .42f)}, new float[]{0, .25f, 1}, Shader.TileMode.CLAMP);
            if (Style.pale) { pen(null, 0xff17120e, lw); ink(k, g, to, lw); if (kind == 'l') { pen(null, glow ? 0 : 0xfff4ece6, lw * .27f); if (glow) p.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)); ink(k, g, to, lw * .27f); p.setXfermode(null); } return; }
            if (bare) { /* just the line */ }
            else if (glow) { pen(null, Style.accent, lw); p.setAlpha(150); p.setMaskFilter(new BlurMaskFilter(10.5f, BlurMaskFilter.Blur.NORMAL)); ink(k, g, to, lw); }
            else { pen(null, Style.accent, lw + 7); p.setAlpha(34); ink(k, g, to, lw + 7); }
            pen(kind == 'c' ? rim : lit, -1, lw);
            ink(k, g, to, lw);
            if (kind == 'c') { pen(lit, -1, lw * .5f); ink(k, g, to, lw * .5f); }
            else if (kind == 'l') { pen(null, 0xff0a0505, lw * .27f); if (glow) p.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)); ink(k, g, to, lw * .27f); p.setXfermode(null); }
        }

        private void ink(Canvas k, Glyph g, float to, float w) {
            float[] d = dots(g.c);
            float sx = S * (g.c == ':' ? 1 : Style.type.sx), y0 = geo.pad + TOP;
            if (g.c == ':' || Style.type.kind == 'd') {
                p.setStyle(Paint.Style.FILL);
                int n = d.length / 2, st = g.c == ':' ? 1 : 5;
                for (int i = 0; i <= (n - 1) * to; i += st) { if (st == 5 && i > n - 4 && (g.c == '0' || g.c == '8')) break; k.drawCircle(g.x + d[i * 2] * sx, y0 + d[i * 2 + 1] * S, w * (g.c == ':' ? .62f : .48f), p); }
                return;
            }
            k.drawPath(line(g, to), p);
        }

        private void spark(Canvas k, Glyph g, float f) {
            if (f >= 1) return;
            float[] d = dots(g.c);
            int i = Math.round((d.length / 2 - 1) * f) * 2;
            float X = g.x + d[i] * S * (g.c == ':' ? 1 : Style.type.sx), Y = geo.pad + TOP + d[i + 1] * S, lw = Style.type.lw;
            q.setColor(Style.accent); q.setAlpha(41); k.drawCircle(X, Y, lw + 5, q); q.setAlpha(90); k.drawCircle(X, Y, lw * .5f + 4, q); q.setColor(-1); k.drawCircle(X, Y, lw * .5f, q);
        }

        /** The digit's line comes undone from the foot up and winds into the hole. */
        private void fall(Canvas k, Glyph g) {
            if (g.done) return;
            float[] d = dots(g.c);
            float sx = S * (g.c == ':' ? 1 : Style.type.sx), y0 = geo.pad + TOP, lw = Style.type.lw;
            boolean dot = g.c == ':' || Style.type.kind == 'd';
            int st = g.c == ':' ? 1 : dot ? 5 : 3, n = d.length / 2, m = 0;
            float[] X = new float[n / st + 2], Y = new float[n / st + 2], E = new float[n / st + 2];
            for (int i = 0; i < n; i += st, m++) { float v = Geo.clamp(g.t - .42f * (1 - d[i * 2 + 1] / 100), 0, 1); geo.spiral(g.x + d[i * 2] * sx, y0 + d[i * 2 + 1] * S, v * v * (3 - 2 * v) * .35f + v * v * .65f, at); X[m] = at[0]; Y[m] = at[1]; E[m] = at[3]; }
            int a = Style.pale ? 0xff17120e : Style.accent, r = (a >> 16) & 255, gr = (a >> 8) & 255, b = a & 255;
            q.setStrokeCap(Paint.Cap.ROUND);
            for (int pass = 0; pass < (Style.type.kind == 'c' ? 2 : 1); pass++) for (int i = dot ? 0 : 1; i < m; i++) {
                float e = E[i];
                if (e >= .985f) continue;
                float w = lw * (pass == 0 ? 1 : .5f) * (1 - .6f * e), dim = 1 - Math.min(1, .25f + e);
                q.setColor(Style.type.kind == 'c' && pass == 0 ? Style.rgb(r / 255f * (1 - Math.min(1, .25f + e) * .12f), gr / 255f * (1 - Math.min(1, .25f + e) * .5f), b / 255f * (1 - Math.min(1, .25f + e) * .6f)) : Style.pale ? a : mix(a, Math.min(1, .12f + e)));
                q.setAlpha(Math.round(255 * Math.min(1, (1 - e) * 9)));
                if (dot) k.drawCircle(X[i], Y[i], w * (g.c == ':' ? .62f : .48f), q);
                else { q.setStrokeWidth(w); k.drawLine(X[i - 1], Y[i - 1], X[i], Y[i], q); }
            }
        }
    }

    /** The turning galaxy that opens the app drawer. Only this small patch is drawn again when it turns. */
    static final class Galaxy extends View {
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG), core = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Bitmap pic;
        private float turn;
        private final float u;

        Galaxy(Context c, float u) {
            super(c);
            this.u = u;
            core.setShader(new RadialGradient(0, 0, 14 * u, new int[]{0xfffffaf0, 0xe0ffe9c8, 0x66ffc98a, 0x00ffb27a}, new float[]{0, .22f, .52f, 1}, Shader.TileMode.CLAMP));
        }

        void set(Bitmap b) { pic = b; invalidate(); }

        /** A dark patch behind it, so it still shines on a pale wallpaper. */
        private Paint patch;
        private boolean dark;
        void dark(boolean on) { if (on == dark) return; dark = on; if (on && patch == null) { patch = new Paint(Paint.ANTI_ALIAS_FLAG); patch.setShader(new RadialGradient(0, 0, 58 * u, new int[]{0xf0070308, 0xf0070308, 0x00070308}, new float[]{0, .55f, 1}, Shader.TileMode.CLAMP)); } invalidate(); }

        void turn(float deg) { turn = (turn - deg) % 360; invalidate(); }

        @Override protected void onDraw(Canvas k) {
            if (pic == null) return;
            k.translate(getWidth() / 2f, getHeight() / 2f);
            if (dark) { k.save(); k.rotate(-16); k.scale(1, 32 / 58f); k.drawCircle(0, 0, 58 * u, patch); k.restore(); }
            k.save();
            k.rotate(-16);
            k.scale(1, .5f);
            k.rotate(turn);
            float r = 50 * u;
            k.drawBitmap(pic, null, new android.graphics.RectF(-r, -r, r, r), p);
            k.restore();
            k.rotate(-16);
            k.scale(1, .93f);
            k.drawCircle(0, 0, 14 * u, core);
        }

        private static double h(double i, double j) { double s = Math.sin(i * 127.1 + j * 311.7) * 43758.5453; return s - Math.floor(s); }

        private static double n(double u, double v) { double i = Math.floor(u), j = Math.floor(v), f = u - i, g = v - j, a = f * f * (3 - 2 * f), b = g * g * (3 - 2 * g); return (h(i, j) * (1 - a) + h(i + 1, j) * a) * (1 - b) + (h(i, j + 1) * (1 - a) + h(i + 1, j + 1) * a) * b; }

        private static double cl(double v) { return Math.max(0, Math.min(1, v)); }

        /** Every dot of light: a soft disc, two winding arms, dark dust, pink clouds and young blue stars. */
        static Bitmap paint() {
            final int S = 224;
            int[] out = new int[S * S];
            double[] far = {116, 150, 255}, mid = {255, 178, 122}, hot = {255, 240, 214}, pinks = {255, 92, 150};
            for (int j = 0; j < S; j++) for (int i = 0; i < S; i++) {
                double u = (i - S / 2.) / (S / 2.), v = (j - S / 2.) / (S / 2.), r = Math.hypot(u, v);
                if (r >= 1) continue;
                double q = .6 * n(u * 7 + 9, v * 7 + 9) + .4 * n(u * 17 + 3, v * 17 + 3), t = Math.atan2(v, u) - 3.1 * Math.log(r + .13) + (q - .5) * .75, arm = Math.pow(.5 + .5 * Math.cos(2 * t), 2.2), dust = Math.pow(.5 + .5 * Math.cos(2 * (t + .62)), 7) * cl((r - .1) * 6), spur = Math.pow(.5 + .5 * Math.cos(4 * t + 1.2), 4) * .22, fade = Math.pow(cl(1 - r), .75) * cl((1 - r) * 5);
                double L = fade * (.1 + (1.35 * arm + spur) * (.35 + .95 * q) * cl(r * 5) + 1.5 * Math.exp(-r * 8.5)) * (1 - .72 * dust), k = cl((r - .12) * 1.75), w = cl(1 - r * 3.4), pink = arm * cl((n(u * 13 + 40, v * 13 + 40) - .63) * 5) * cl((r - .2) * 4) * fade, M = 0;
                double[] C = new double[3];
                for (int c = 0; c < 3; c++) { double base = mid[c] * (1 - k) + far[c] * k; C[c] = (base * (1 - w) + hot[c] * w) * L * 1.25 + pinks[c] * pink * .75; M = Math.max(M, C[c]); }
                if (M < 1) continue;
                out[j * S + i] = (int) Math.min(255, M) << 24 | (int) (C[0] / M * 255) << 16 | (int) (C[1] / M * 255) << 8 | (int) (C[2] / M * 255);
            }
            Bitmap b = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
            b.setPixels(out, 0, S, 0, 0, S, S);
            Canvas k = new Canvas(b);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            for (int i = 0; i < 150; i++) {
                double R = .16 + .76 * Math.pow(h(i, 1), .8), a = (i % 2) * Math.PI + 3.1 * Math.log(R + .13) + (h(i, 2) - .5) * (h(i, 4) > .3 ? .75 : 3), z = h(i, 3);
                p.setColor(h(i, 5) > .6 ? 0xffcfe0ff : 0xffffffff);
                p.setAlpha((int) (255 * (.45 + .55 * z) * (1 - R * .45)));
                k.drawCircle((float) (S / 2. * (1 + R * Math.cos(a))), (float) (S / 2. * (1 + R * Math.sin(a))), (float) ((z > .9 ? 2.6 : 1.1 + z * 1.1) * S / 288), p);
            }
            return b;
        }
    }

    /** One app in the drawer. */
    static final class Cell extends View {
        final App app;
        /** Its place in the drawer, or -1 while a search leaves it out. */
        int index;
        private final TextPaint t;
        private final String label;
        private final float u;
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        private android.graphics.drawable.Drawable badge;
        private float shown = 0, word = 1, moon;
        private int moons;

        Cell(Context c, App a, int index, TextPaint t, float u) {
            super(c);
            app = a;
            this.index = index;
            this.t = t;
            this.u = u;
            if (a.work) { badge = c.getDrawable(R.drawable.i_work).mutate(); badge.setTint(0xff101014); }
            label = TextUtils.ellipsize(a.plain == null || !a.work ? a.label : a.plain, t, 82 * u, TextUtils.TruncateAt.END).toString();
            setContentDescription(a.label);
            setFocusable(true);
        }

        void word(float a) { a = Math.round(a * 10) / 10f; if (a != word) { word = a; invalidate(); } }

        void moons(int n, float at) { if (n == 0 && moons == 0) return; moons = n; moon = at + app.label.length(); invalidate(); }

        private void moons(Canvas k, boolean behind) {
            for (int j = 0; j < Math.min(3, moons); j++) {
                double a = moon + j * 2.2, sn = Math.sin(a);
                if (sn < 0 != behind) continue;
                float r = Math.max(2.4f, 21 * .13f) * (1 + .2f * (float) sn) * u, x = (42 + (float) Math.cos(a) * 31.5f) * u, y = (42 + (float) sn * 26 - 1) * u;
                int c = Style.accent;
                p.setAntiAlias(true);
                p.setColor(Style.rgb(1 + (((c >> 16) & 255) / 255f - 1) * .45f, 1 + (((c >> 8) & 255) / 255f - 1) * .45f, 1 + ((c & 255) / 255f - 1) * .45f));
                p.setAlpha(50); k.drawCircle(x, y, r * 1.8f, p);
                p.setAlpha(255); k.drawCircle(x, y, r, p);
            }
        }

        @Override protected void onDraw(Canvas k) {
            Bitmap b = app.planet;
            moons(k, true);
            if (b != null) {
                if (shown < 1) { shown = Math.min(1, shown + .12f); invalidate(); }
                p.setAlpha((int) (255 * shown * (app.paused ? .4f : 1)));
                k.drawBitmap(b, 42 * u - b.getWidth() / 2f, 42 * u - b.getHeight() / 2f, p);
            }
            moons(k, false);
            if (badge != null) {
                p.setAntiAlias(true);
                p.setColor(app.paused ? 0xff8a8f9a : Style.accent);
                k.drawCircle(60 * u, 58 * u, 8.5f * u, p);
                p.setColor(-1);
                badge.setBounds(Math.round(54.5f * u), Math.round(52.5f * u), Math.round(65.5f * u), Math.round(63.5f * u));
                badge.draw(k);
            }
            t.setAlpha(Math.round(255 * word));
            k.drawText(label, 42 * u, 78 * u - (t.ascent() + t.descent()) / 2, t);
            t.setAlpha(255);
        }
    }

    /** Which page of the drawer you are on. */
    static final class Dots extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float u;
        int count;
        float at, size = 3.5f;

        Dots(Context c, float u) { super(c); this.u = u; }

        /** For a screen reader: which page this is, and a way to turn it. */
        void pages(java.util.function.IntConsumer turn) {
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
            setAccessibilityDelegate(new AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo i) {
                    super.onInitializeAccessibilityNodeInfo(v, i);
                    if (getAlpha() < .5f) { i.setVisibleToUser(false); return; }
                    i.setContentDescription("Page " + (Math.round(at) + 1) + " of " + Math.max(1, count));
                    i.setScrollable(count > 1);
                    if (at < count - 1) i.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
                    if (at > 0) i.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
                }
                @Override public boolean performAccessibilityAction(View v, int a, android.os.Bundle b) {
                    if (a == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) { turn.accept(1); return true; }
                    if (a == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) { turn.accept(-1); return true; }
                    return super.performAccessibilityAction(v, a, b);
                }
            });
        }

        @Override protected void onDraw(Canvas k) {
            if (count < 2) return;
            for (int i = 0; i < count; i++) {
                float on = Math.max(0, 1 - Math.abs(at - i));
                p.setColor(on > .5f ? Style.accent : size > 3 ? 0x59ffffff : 0x4dffffff);
                k.drawCircle(getWidth() / 2f + (i - (count - 1) / 2f) * Math.min(14, 190f / (count - 1)) * u, getHeight() / 2f, size * (1 + (size > 3 ? .5f : .35f) * on) * u, p);
            }
        }
    }
}
