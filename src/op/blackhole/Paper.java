package op.blackhole;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/**
 * Makes a wallpaper that never fights with the clock or the hole. Quiet pictures stay as they are. The busier one is, the softer, darker and closer to one colour it gets,
 * most of all behind the clock and around the hole. All the work is done once, when it is picked.
 */
final class Paper {
    static final int W = 512, H = 1024;
    private static final String[] FILES = {null, "sky", null, null, "bubbles", "nebula", "dusk", null};
    private static final float[] LIN = new float[256];
    static { for (int i = 0; i < 256; i++) { float v = i / 255f; LIN[i] = v <= .04045f ? v / 12.92f : (float) Math.pow((v + .055) / 1.055, 2.4); } }

    private static float lum(int c) { return .2126f * LIN[c >> 16 & 255] + .7152f * LIN[c >> 8 & 255] + .0722f * LIN[c & 255]; }

    /** photo: a new picture of the user's own, or null to use the one that was kept. False when there is no picture. */
    static boolean make(Context c, int kind, Bitmap photo) {
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas k = new Canvas(b);
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        float[] n = Geo.screen(c);
        float wide = n[0] * 360, high = n[0] * n[1];
        Geo g = new Geo(n[1]);
        File own = new File(c.getFilesDir(), "photo.jpg");
        if (kind == 7) {
            if (photo != null) {
                /* The phone is about 9 to 20, the picture we keep is 1 to 2, so it is cut to the screen's shape first. */
                float shape = wide / high, w = photo.getWidth(), t = photo.getHeight(), cw = Math.min(w, t * shape), ch = cw / shape;
                k.drawBitmap(photo, new Rect((int) ((w - cw) / 2), (int) ((t - ch) / 2), (int) ((w + cw) / 2), (int) ((t + ch) / 2)), new Rect(0, 0, W, H), p);
                try (FileOutputStream o = new FileOutputStream(own)) { b.compress(Bitmap.CompressFormat.JPEG, 95, o); } catch (IOException e) { /* then blending can't be switched later */ }
            } else { Bitmap f = BitmapFactory.decodeFile(own.getPath()); if (f == null) return false; k.drawBitmap(f, null, new Rect(0, 0, W, H), p); f.recycle(); }
        } else if (FILES[kind] == null) k.drawColor(kind == 2 ? 0xffffffff : 0xff000000);
        else try (InputStream i = c.getAssets().open(FILES[kind] + ".webp")) { Bitmap f = BitmapFactory.decodeStream(i); k.drawBitmap(f, null, new Rect(0, 0, W, H), p); f.recycle(); } catch (IOException e) { return false; }
        long t0 = android.os.SystemClock.uptimeMillis();
        int[] px = new int[W * H];
        b.getPixels(px, 0, W, 0, 0, W, H);
        float[] s = new float[4];
        int seed = study(px, g, s);
        if (Style.prefs(c).getBoolean("blend", true) && settle(px, g, seed)) { study(px, g, s); b.setPixels(px, 0, W, 0, 0, W, H); }
        try (FileOutputStream o = new FileOutputStream(new File(c.getFilesDir(), "paper.png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); } catch (IOException e) { /* it is made again next time */ }
        b.recycle();
        android.util.Log.i("BlackHole", "wallpaper took " + (android.os.SystemClock.uptimeMillis() - t0) + " ms");
        SharedPreferences.Editor e = Style.prefs(c).edit();
        e.putInt("seed", seed).putFloat("s0", s[0]).putFloat("s1", s[1]).putBoolean("ink", s[2] > 0).putBoolean("pale", s[3] > 0).apply();
        return true;
    }

    private static float[] light(int[] d, double y0, double y1) {
        int a = (int) (y0 * H), n = 0;
        float[] l = new float[((int) (y1 * H) - a) / 5 * 104 + 208];
        for (int y = a; y < y1 * H && n + 104 <= l.length; y += 5) for (int x = 0; x < W; x += 5) l[n++] = lum(d[Math.min(H - 1, y) * W + x]);
        l = Arrays.copyOf(l, n);
        Arrays.sort(l);
        return l;
    }

    /** Reads the picture once: how far the bright parts behind words must be dimmed, whether the orbit and the words need dark ink, and its main colour. */
    private static int study(int[] d, Geo g, float[] o) {
        double low = (g.cy + 185 * g.hs) / g.real;
        float[] t = light(d, 0, .27), b = light(d, low, 1), m = light(d, .3, .7);
        o[0] = (float) Math.min(1, Math.pow(.105 / Math.max(.001, t[(int) (t.length * .995)]), 1 / 2.3));
        o[1] = (float) Math.min(1, Math.pow(.105 / Math.max(.001, b[(int) (b.length * .995)]), 1 / 2.3));
        o[2] = m[m.length >> 1] > .3f ? 1 : 0;
        boolean pale = t[(int) (t.length * .01)] > .45f && b[(int) (b.length * .01)] > .45f;
        o[3] = pale ? 1 : 0;
        if (pale) o[0] = o[1] = 1;
        double[][] bin = new double[12][4];
        for (int i = 0; i < d.length; i += 19) {
            double r = (d[i] >> 16 & 255) / 255., gr = (d[i] >> 8 & 255) / 255., bl = (d[i] & 255) / 255., M = Math.max(r, Math.max(gr, bl)), n = Math.min(r, Math.min(gr, bl)), s = M > 0 ? (M - n) / M : 0;
            if (s < .12) continue;
            double u = M == r ? (gr - bl) / (M - n) : M == gr ? 2 + (bl - r) / (M - n) : 4 + (r - gr) / (M - n), w = s * M;
            double[] e = bin[(int) ((Math.round(u * 2) % 12 + 12) % 12)];
            e[0] += r * w; e[1] += gr * w; e[2] += bl * w; e[3] += w;
        }
        double[] e = bin[0];
        for (double[] x : bin) if (x[3] > e[3]) e = x;
        if (e[3] <= 200) return 0;
        double[] c = {e[0] / e[3], e[1] / e[3], e[2] / e[3]};
        double n = Math.min(c[0], Math.min(c[1], c[2])), M = Math.max(c[0], Math.max(c[1], c[2])), s = Math.max(.6, (M - n) / M), q = Math.max(.75, M), z = M - n == 0 ? 1 : M - n;
        for (int i = 0; i < 3; i++) c[i] = q * (1 - s + s * (c[i] - n) / z);
        return Style.rgb((float) c[0], (float) c[1], (float) c[2]);
    }

    private static double light;

    private static double rough(Bitmap b, int w, int h) {
        /* Halving step by step is what a browser does for its best quality. */
        Bitmap t = b;
        while (t.getWidth() > w) { Bitmap n = Bitmap.createScaledBitmap(t, t.getWidth() / 2, t.getHeight() / 2, true); if (t != b) t.recycle(); t = n; }
        int[] p = new int[w * h];
        t.getPixels(p, 0, w, 0, 0, w, h);
        t.recycle();
        double s = 0;
        int n = 0;
        light = 0;
        for (int y = 0; y < h - 1; y++) for (int x = 0; x < w - 1; x++) { int a = p[y * w + x], r = p[y * w + x + 1], d = p[y * w + w + x]; for (int j = 0; j < 24; j += 8) s += (Math.abs((a >> j & 255) - (r >> j & 255)) + Math.abs((a >> j & 255) - (d >> j & 255))) / 2.; light += (a >> 16 & 255) * .3 + (a >> 8 & 255) * .59 + (a & 255) * .11; n++; }
        light /= n * 255.;
        return s / (n * 765.);
    }

    private static double mix(double a, double b, double t) { return a + (b - a) * Geo.clamp((float) t, 0, 1); }

    private static boolean settle(int[] d, Geo g, int tone) {
        Bitmap a = Bitmap.createBitmap(d, W, H, Bitmap.Config.ARGB_8888);
        double fine = rough(a, 128, 256), much = rough(a, 32, 64), b = Math.max(0, Math.min(1, (Math.max(much, fine * 1.5) - .045) / .085));
        rough(a, 128, 256);
        a.recycle();
        if (b < .06) return false;
        double dim = 1 + (Math.min(1, .3 / Math.max(.05, light)) - 1) * b, sat = 1 - .35 * b;
        blur(d, W, H, b * 5);
        for (int i = 0; i < d.length; i++) {
            double r = d[i] >> 16 & 255, gr = d[i] >> 8 & 255, bl = d[i] & 255, l = .213 * r + .715 * gr + .072 * bl;
            d[i] = pack((l + (r - l) * sat) * dim, (l + (gr - l) * sat) * dim, (l + (bl - l) * sat) * dim);
        }
        /* The strong blur has no fine detail left, so a quarter of the size is enough for it, and sixteen times quicker. */
        Bitmap full = Bitmap.createBitmap(d, W, H, Bitmap.Config.ARGB_8888), half = Bitmap.createScaledBitmap(full, W / 2, H / 2, true), tiny = Bitmap.createScaledBitmap(half, W / 4, H / 4, true);
        int[] few = new int[W / 4 * (H / 4)], soft = new int[W * H];
        tiny.getPixels(few, 0, W / 4, 0, 0, W / 4, H / 4);
        blur(few, W / 4, H / 4, b * 7.5);
        tiny.recycle();
        tiny = Bitmap.createBitmap(few, W / 4, H / 4, Bitmap.Config.ARGB_8888);
        half.recycle();
        full.recycle();
        full = Bitmap.createScaledBitmap(tiny, W, H, true);
        full.getPixels(soft, 0, W, 0, 0, W, H);
        full.recycle();
        tiny.recycle();
        double u = H / (double) g.real, mm = Math.min(1, b * 1.3), tr = tone >> 16 & 255, tg = tone >> 8 & 255, tb = tone & 255, tl = .3 * tr + .59 * tg + .11 * tb;
        java.util.stream.IntStream.range(0, H).parallel().forEach(y -> {
            double v = y / u, band = Math.max(v < 190 ? 1 : v < 300 ? (300 - v) / 110 : 0, v > g.real - 110 ? 1 : v > g.real - 190 ? (v - g.real + 190) / 80 : 0);
            double top = v < 196 ? mix(.62 * b, .5 * b, v / 196) : v < 280 ? mix(.5 * b, 0, (v - 196) / 84) : 0, bot = v > g.real - 240 ? .6 * b * (v - g.real + 240) / 240 : 0;
            for (int x = 0; x < W; x++) {
                int i = y * W + x, c = d[i], s = soft[i];
                double q = Math.hypot((x - 256) * 360. / W, v - g.cy), e = q / 220, m = 1 - (1 - band) * (1 - (e < .62 ? 1 : e < 1 ? (1 - e) / .38 : 0)), w = m * mm;
                double r = mix(c >> 16 & 255, s >> 16 & 255, w), gr = mix(c >> 8 & 255, s >> 8 & 255, w), bl = mix(c & 255, s & 255, w);
                if (tone != 0) {
                    double k = .3 * r + .59 * gr + .11 * bl - tl, R = tr + k, G = tg + k, B = tb + k, L = .3 * R + .59 * G + .11 * B, lo = Math.min(R, Math.min(G, B)), hi = Math.max(R, Math.max(G, B));
                    if (lo < 0) { double z = L / (L - lo); R = L + (R - L) * z; G = L + (G - L) * z; B = L + (B - L) * z; }
                    if (hi > 255) { double z = (255 - L) / (hi - L); R = L + (R - L) * z; G = L + (G - L) * z; B = L + (B - L) * z; }
                    r = mix(r, R, .5 * b); gr = mix(gr, G, .5 * b); bl = mix(bl, B, .5 * b);
                }
                double f = q / 250, h = f < .45 ? mix(.92 * b, .86 * b, f / .45) : f < .62 ? mix(.86 * b, .62 * b, (f - .45) / .17) : f < 1 ? mix(.62 * b, 0, (f - .62) / .38) : 0;
                double z = 1 - (1 - h) * (1 - top) * (1 - bot);
                r = mix(r, 5, z); gr = mix(gr, 3, z); bl = mix(bl, 4, z);
                d[i] = pack(r, gr, bl);
            }
        });
        return true;
    }

    private static int pack(double r, double g, double b) { return 0xff000000 | (int) Math.max(0, Math.min(255, r + .5)) << 16 | (int) Math.max(0, Math.min(255, g + .5)) << 8 | (int) Math.max(0, Math.min(255, b + .5)); }

    /** Three quick passes that come out like a real soft blur. */
    private static void blur(int[] d, int wide, int high, double sigma) {
        int r = (int) Math.round((Math.sqrt(4 * sigma * sigma + 1) - 1) / 2);
        if (r < 1) return;
        int[] t = new int[d.length];
        for (int i = 0; i < 3; i++) { pass(d, t, wide, high, 1, wide, r); pass(t, d, high, wide, wide, 1, r); }
    }

    private static void pass(int[] a, int[] o, int n, int rows, int step, int next, int r) {
        int all = 2 * r + 1;
        for (int y = 0; y < rows; y++) {
            int s = y * next, R = 0, G = 0, B = 0;
            for (int i = -r; i <= r; i++) { int c = a[s + Math.max(0, Math.min(n - 1, i)) * step]; R += c >> 16 & 255; G += c >> 8 & 255; B += c & 255; }
            for (int x = 0; x < n; x++) {
                o[s + x * step] = 0xff000000 | R / all << 16 | G / all << 8 | B / all;
                int c = a[s + Math.min(n - 1, x + r + 1) * step], q = a[s + Math.max(0, x - r) * step];
                R += (c >> 16 & 255) - (q >> 16 & 255); G += (c >> 8 & 255) - (q >> 8 & 255); B += (c & 255) - (q & 255);
            }
        }
    }
}
