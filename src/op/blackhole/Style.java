package op.blackhole;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import java.io.File;

/** Colour, font and wallpaper. Every screen reads its look from here. */
final class Style {
    static final String[] COLOURS = {"Auto", "Ember", "Ice", "Violet", "Mint", "Rose", "Gold", "Mono"};
    static final float[][] OWN = {null, {1, .45f, .14f}, {.24f, .62f, 1}, {.6f, .32f, 1}, {.1f, .88f, .6f}, {1, .26f, .52f}, {1, .74f, .16f}, {.86f, .87f, .9f}};
    static final String[] PAPERS = {"Space", "Sky", "White", "Black", "Bubbles", "Nebula", "Dusk", "Photo"};

    /** One clock face, with the letters that belong to it: the names, the date and the numbers each have their own weight, and other text its own font. */
    static final class Type {
        final String name, text; final float sx, lw, size; final char kind; final String[] file; final int[] weight;
        Type(String n, String text, float sx, float lw, float s, char k, String... f) { name = n; this.text = text; this.sx = sx; this.lw = lw; size = s; kind = k; file = new String[3]; weight = new int[3]; for (int i = 0; i < 3; i++) { String[] p = f[i].split(":"); file[i] = p[0]; weight[i] = Integer.parseInt(p[1]); } }
    }
    /* c glowing core, l hollow line, f full line, x clean cut, d dots. Then the names, the date and the numbers. */
    static final Type[] TYPES = {
        new Type("Horizon", "figtree", 1, 10.5f, 1, 'c', "unbounded:400", "unbounded:300", "unbounded:250"),
        new Type("Pulsar", "figtree", 1, 11, .94f, 'l', "michroma:400", "michroma:400", "michroma:400"),
        new Type("Nebula", "figtree", .95f, 13, 1.1f, 'f', "syne:600", "syne:650", "syne:600"),
        new Type("Voyager", "chakrapetch", 1, 9.5f, 1.1f, 'x', "chakrapetch:400", "chakrapetch-500:500", "chakrapetch:400"),
        new Type("Cassini", "spacegrotesk", .96f, 7.5f, 1.08f, 'c', "spacegrotesk:400", "spacegrotesk:450", "spacegrotesk:400"),
        new Type("Stardust", "geist", 1, 5.6f, 1.2f, 'd', "doto:700", "doto:750", "doto:700"),
        new Type("Drift", "figtree", .96f, 7, 1.1f, 'f', "montserratalternates:400", "montserratalternates-300:300", "montserratalternates-300:300"),
        new Type("Apollo", "jost", .94f, 3.2f, 1.24f, 'f', "jost:400", "jost:350", "jost:300")};
    /** Letters keep their exact width at every size. Without this Android rounds each one to whole pixels, and small words come out tighter than drawn. */
    static final int TEXT = android.graphics.Paint.ANTI_ALIAS_FLAG | android.graphics.Paint.SUBPIXEL_TEXT_FLAG | android.graphics.Paint.LINEAR_TEXT_FLAG;

    /** ember: the deep glow of switched-on things. glow: the light on a planet. high: raised surfaces, solid. */
    static int accent, rim, muted, up, onAccent, ember, glow, high, colour, font, paper, uni;
    static float[] acc, k = new float[9];
    static Type type = TYPES[0];
    /** wide: names. thin: the date. num: numbers and titles. plain: all other words, and firm the ones that stand out. */
    static Typeface wide, thin, num, plain, firm;
    /** Goes up with every change, so a screen can see that it must dress again. */
    static int version;
    static Bitmap wall;
    /** pale: so light that words on it are dark. ink: light enough in the middle for a dark orbit. dim: how far it is darkened behind the clock and the names. */
    static boolean pale, ink;
    static float[] dim = {1, 1};
    /** The colour of words right on the wallpaper. */
    static int words() { return pale ? 0xff17120e : 0xffffffff; }
    static int quiet() { return pale ? 0xff2b221b : muted; }
    private static String made = "";

    /** Our own status bar takes the place of Android's on this screen. */
    static void own(android.view.Window w) {
        w.getDecorView().setSystemUiVisibility(1280 | 512 | (Flavor.FULL ? 4 | 4096 : 0));
        if (Flavor.FULL && android.os.Build.VERSION.SDK_INT >= 28) { android.view.WindowManager.LayoutParams p = w.getAttributes(); p.layoutInDisplayCutoutMode = 1; w.setAttributes(p); }
    }

    /** Android draws a grey square over whatever has the focus. Here it gets the design's thin ring in the accent colour, and only while keys are used. */
    static void focus(android.view.View root) {
        final android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        final android.view.View[] had = {null};
        root.getViewTreeObserver().addOnGlobalFocusChangeListener((a, b) -> {
            if (had[0] != null) had[0].getOverlay().remove(g);
            had[0] = null;
            if (b == null || b == root || b.isInTouchMode() || b instanceof android.widget.EditText) return;
            b.setDefaultFocusHighlightEnabled(false);
            float u = root.getResources().getDisplayMetrics().widthPixels / 360f;
            /* Whole panels and backgrounds are no buttons: a line round half the screen says nothing. */
            if (b.getHeight() > 260 * u) return;
            g.setStroke(Math.round(2 * u), accent);
            g.setCornerRadius(Math.min(b.getHeight() / 2f, 28 * u));
            g.setBounds(0, 0, b.getWidth(), b.getHeight());
            b.getOverlay().add(g);
            had[0] = b;
        });
        off(root);
    }

    private static void off(android.view.View v) { v.setDefaultFocusHighlightEnabled(false); if (v instanceof android.view.ViewGroup) { android.view.ViewGroup g = (android.view.ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) off(g.getChildAt(i)); } }

    private static long tidied;

    /** Old pictures only leave the memory when Android cleans up, which it puts off for a long time. This does it on a quiet thread, at moments when nothing of ours moves. */
    static void tidy() {
        long t = android.os.SystemClock.uptimeMillis();
        if (t - tidied < 30000) return;
        tidied = t;
        Thread q = new Thread(() -> { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND); Runtime.getRuntime().gc(); }, "tidy");
        q.start();
    }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("style", Context.MODE_PRIVATE); }

    /** How fast things move: the choice in the settings. */
    static float pace = 1.6f;

    /** The moves that Android plays by itself have a fixed length, so there is one for each speed. */
    static int at(int fast, int normal, int calm) { return pace > 1.3f ? fast : pace > .8f ? normal : calm; }

    static long ms(long t) { return Math.round(t / pace); }

    static void load(Context c) {
        SharedPreferences p = prefs(c);
        if (!p.getBoolean("papers8", false)) { p.edit().putBoolean("papers8", true).putInt("paper", new int[]{0, 5, 6, 3, 0}[Math.max(0, Math.min(4, p.getInt("paper", 0)))]).apply(); new File(c.getFilesDir(), "paper.png").delete(); made = ""; }
        pace = new float[]{1.6f, 1.1f, .6f}[Math.max(0, Math.min(2, p.getInt("pace", 0)))];
        int col = Math.max(0, Math.min(COLOURS.length - 1, p.getInt("colour", 0))), f = Math.max(0, Math.min(TYPES.length - 1, p.getInt("font", 0))), w = Sky.lost ? 0 : Math.max(0, Math.min(PAPERS.length - 1, p.getInt("paper", 0)));
        uni = p.getInt("uni", 0) & 1;
        String now = uni + "|" + col + "|" + f + "|" + w + "|" + p.getInt("stamp", 0);
        if (now.equals(made)) return;
        made = now;
        colour = col; font = f; paper = w;
        type = TYPES[f];
        wide = face(c, type.file[0], type.weight[0]);
        thin = face(c, type.file[1], type.weight[1]);
        num = face(c, type.file[2], type.weight[2]);
        plain = face(c, type.text, 400);
        firm = face(c, type.text.equals("chakrapetch") ? "chakrapetch-500" : type.text, 500);
        wall = w == 0 ? null : BitmapFactory.decodeFile(new File(c.getFilesDir(), "paper.png").getPath());
        if (wall == null && w > 0 && Paper.make(c, w, null)) wall = BitmapFactory.decodeFile(new File(c.getFilesDir(), "paper.png").getPath());
        if (wall == null) paper = 0;
        pale = paper > 0 && p.getBoolean("pale", false);
        ink = paper > 0 && p.getBoolean("ink", false);
        dim = new float[]{p.getFloat("s0", 1), p.getFloat("s1", 1)};
        tint(col == 0 ? paper == 0 ? null : seed(p.getInt("seed", 0)) : OWN[col]);
        if (col == 0) k = uni == 1 ? new float[]{.03f, .1f, .7f, .1f, .48f, 1, .8f, .94f, 1} : new float[]{.75f, .11f, .02f, 1, .42f, .12f, 1, .9f, .76f};
        version++;
    }

    private static float[] seed(int c) { return c == 0 ? null : new float[]{((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f}; }

    private static Typeface face(Context c, String f, int w) {
        try { Typeface t = new Typeface.Builder(c.getAssets(), f + ".ttf").setFontVariationSettings("'wght' " + w).build(); if (t != null) return t; } catch (RuntimeException e) { /* fall through */ }
        return Typeface.DEFAULT;
    }

    static int rgb(float r, float g, float b) { return 0xff000000 | Math.round(255 * Geo.clamp(r, 0, 1)) << 16 | Math.round(255 * Geo.clamp(g, 0, 1)) << 8 | Math.round(255 * Geo.clamp(b, 0, 1)); }

    private static void tint(float[] o) {
        if (o == null && uni == 1) {
            ember = 0xff1546b8; glow = 0xff4aa2ff; high = 0xff0e141d; accent = 0xff8cc8ff; rim = 0xff2a6cff; muted = 0xffbcd2e6; up = 0xc70e141d; onAccent = 0xff071320;
            k = new float[]{.03f, .1f, .7f, .1f, .48f, 1, .8f, .94f, 1};
        } else if (o == null || o == OWN[1]) {
            ember = 0xffb23a0c; glow = 0xffff8a45; high = 0xff17110e; accent = 0xffffb27a; rim = 0xffd9500f; muted = 0xffd9c8bc; up = 0xc717110e; onAccent = 0xff1a1009;
            k = new float[]{.75f, .11f, .02f, 1, .42f, .12f, 1, .9f, .76f};
        } else {
            float r = o[0], g = o[1], b = o[2], m = Math.min(r, Math.min(g, b)), M = Math.max(r, Math.max(g, b));
            if (M == 0) M = 1;
            /* The accent is lightened until small words in it are easy to read, and the ember is darkened until white is easy to read on it. */
            float[] a = {r, g, b}, x = new float[3];
            for (int n = 0; n < 40 && (light(a) + .05f) / (light(new float[]{.14f, .11f, .09f}) + .05f) < 7; n++) for (int i = 0; i < 3; i++) a[i] += (1 - a[i]) * .07f;
            for (int i = 0; i < 3; i++) x[i] = (o[i] - m * .85f) / (M - m * .85f) * .62f;
            while (light(x) > .115f) for (int i = 0; i < 3; i++) x[i] *= .95f;
            float q = M - m * .7f == 0 ? 1 : M - m * .7f;
            accent = rgb(a[0], a[1], a[2]);
            ember = rgb(x[0], x[1], x[2]);
            rim = rgb((r - m * .7f) / q * .9f, (g - m * .7f) / q * .9f, (b - m * .7f) / q * .9f);
            muted = uni == 1 ? 0xffbcd2e6 : 0xffd9c8bc;
            high = rgb(.05f + r * .05f, .05f + g * .05f, .05f + b * .05f);
            up = high & 0xffffff | 0xc7000000;
            glow = rgb(r * .6f + a[0] * .4f, g * .6f + a[1] * .4f, b * .6f + a[2] * .4f);
            onAccent = rgb(r * .08f, g * .08f, b * .08f);
            k = new float[]{(float) Math.pow(r, 1.6) * .74f, (float) Math.pow(g, 1.6) * .74f, (float) Math.pow(b, 1.6) * .74f, r * .95f + .03f, g * .95f + .03f, b * .95f + .03f, r * .24f + .76f, g * .24f + .76f, b * .24f + .76f};
        }
        if (paper > 0 && paper != 3) muted = uni == 1 ? 0xffe6f1fc : 0xfffbeee3;
        acc = new float[]{((accent >> 16) & 255) / 255f, ((accent >> 8) & 255) / 255f, (accent & 255) / 255f};
    }

    private static float light(float[] c) { double t = 0; float[] w = {.2126f, .7152f, .0722f}; for (int i = 0; i < 3; i++) t += w[i] * (c[i] <= .04045f ? c[i] / 12.92 : Math.pow((c[i] + .055) / 1.055, 2.4)); return (float) t; }

    /** From a to b, solid. */
    static int mix(int a, int b, float t) { int o = 0xff000000; for (int s = 0; s < 24; s += 8) o |= Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t) << s; return o; }

    static void set(Context c, String key, int v) { SharedPreferences p = prefs(c); p.edit().putInt(key, v).putInt("stamp", p.getInt("stamp", 0) + 1).apply(); load(c); }

    static int alpha(int c, float a) { return c & 0xffffff | Math.round(255 * Geo.clamp(a, 0, 1)) << 24; }
}
