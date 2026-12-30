package op.blackhole;

/** Where everything sits, on a screen that is 360 units wide. No Android in here, so it can be tested on the laptop. */
final class Geo {
    static final float RR = 134, KY = .85f, PK = .26f, RO = .2f, TAU = 6.2831853f;
    static final float RC = (float) Math.cos(RO), RS = (float) Math.sin(RO);
    /** The spot on the ring nearest to you. */
    static final float AF = (float) Math.atan2(1, KY * Math.tan(RO));

    final float real, vh, pad, ch, cy, hs, as, homeZ, appsZ, galaxyY, appsY, labelY, dateY, clockTop;
    final boolean small;
    final float[] row;
    final int per;

    Geo(float real) {
        this.real = real;
        vh = Math.max(640, Math.min(900, real));
        pad = (real - vh) / 2;
        float vb = vh - 780, sf = vb * .5f, c = 398 + sf, rg = vh < 700 ? 82 : 92;
        small = vh < 720;
        ch = 393 + sf + pad;
        cy = c + pad;
        hs = Math.min(1, (vh - 138 - 40 - 398 - sf) / 185);
        float[] r = small ? new float[]{130, vh - 120} : new float[]{130, 130 + rg, 680 + vb - rg + (rg > 90 ? 2 : 0), 680 + vb};
        per = r.length * 4;
        as = Math.min(172 / 225f, Math.min((c - r[r.length / 2 - 1] - 68) / 100, (r[r.length / 2] - 68 - c) / 150));
        for (int i = 0; i < r.length; i++) r[i] += pad;
        row = r;
        homeZ = 225 * hs;
        appsZ = 225 * as;
        galaxyY = 670 + vb + pad;
        appsY = 708 + vb + pad;
        dateY = 69 + pad;
        clockTop = 88 + pad;
        float[] o = new float[3];
        ring(AF, 1, ringScale(homeZ), 0, o);
        labelY = Math.min(cy + 185 * hs + 30, galaxyY - 42);
    }

    /** How big one design unit is here, and how many of them fit from top to bottom. Phones always stand up. A tablet or an unfolded phone may lie down, and then the design keeps a phone's shape in the middle. */
    static float[] screen(android.content.Context c) {
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        ((android.view.WindowManager) c.getSystemService(android.content.Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(m);
        boolean big = c.getResources().getConfiguration().smallestScreenWidthDp >= 600;
        float w = big ? m.widthPixels : Math.min(m.widthPixels, m.heightPixels), h = big ? m.heightPixels : Math.max(m.widthPixels, m.heightPixels), u = Math.min(w / 360, h / 640);
        return new float[]{u, h / u};
    }

    static float wrap(float d) { return (float) Math.atan2(Math.sin(d), Math.cos(d)); }

    static int mod(int a, int n) { return ((a % n) + n) % n; }

    static float clamp(float v, float a, float b) { return v < a ? a : Math.min(v, b); }

    static float smooth(float v) { v = clamp(v, 0, 1); return v * v * (3 - 2 * v); }

    /** How big the orbit is for a hole of this size. */
    static float ringScale(float z) { return (float) (Math.min(1, z / 225) * Math.pow(Math.max(1, z / 225), .7)); }

    static float bend(float z, float len) { float e = z * .2f; return e * e * 1.9f * len; }

    /** A point on the tilted ring: near ones are lower and bigger. Gives x, y and size. */
    void ring(float a, float m, float ss, float kk, float[] o) {
        double sin = Math.sin(a), s = 1 / (1 - PK * sin), x = RR * m * Math.cos(a) * s, y = RR * m * KY * sin * s;
        double X = (x * RC - y * RS) * ss, Y = (x * RS + y * RC) * ss, r0 = Math.max(1e-3, Math.hypot(X, Y)), r1 = (r0 + Math.sqrt(Math.max(0, r0 * r0 + 4 * kk))) / 2;
        o[0] = (float) (180 + X * r1 / r0);
        o[1] = (float) (cy + Y * r1 / r0);
        o[2] = (float) s;
    }

    /** Where a finger is on the ring: its angle, and how far out it is (1 is on the line). */
    void at(float x, float y, float z, float[] o) {
        float s = z / 225, X = (x - 180) / s, Y = (y - cy) / s;
        double u = (X * RC + Y * RS) / RR, v = (-X * RS + Y * RC) / (RR * KY), a = Math.atan2(v, u);
        o[0] = (float) a;
        o[1] = (float) (Math.hypot(u, v) * (1 - PK * Math.sin(a)));
    }

    /** The way into the hole. m goes from 0 (outside) to 1 (gone). Gives x, y, angle and how deep. */
    void spiral(float fx, float fy, float m, float[] o) {
        double e = m * m * m * .8 + m * m * .2, dx = fx - 180, dy = fy - ch, r = Math.hypot(dx, dy) * (1 - e), a = Math.atan2(dy, dx) + e * e * 3.6;
        o[0] = (float) (180 + r * Math.cos(a));
        o[1] = (float) (ch + r * Math.sin(a));
        o[2] = (float) a;
        o[3] = (float) e;
    }

    /** Ripples push things outward as they pass. waves holds x, y, age and strength for each. */
    static void ripple(float[] waves, float[] p) {
        float X = p[0], Y = p[1];
        for (int i = 0; i < waves.length; i += 4) {
            if (waves[i + 3] <= 0) continue;
            double dx = p[0] - waves[i], dy = p[1] - waves[i + 1], l = Math.max(1, Math.hypot(dx, dy)), z = (l - waves[i + 2] * 430) / 27, k = Math.exp(-z * z) * waves[i + 3] * Math.exp(-waves[i + 2] * 2.1) * 9;
            X += dx / l * k;
            Y += dy / l * k;
        }
        p[0] = X;
        p[1] = Y;
    }

    /** Middle of a place in the app drawer, before paging. */
    float cellX(int i) { return 54 + (i % 4) * 84; }

    float cellY(int i) { return row[(i % per) >> 2]; }
}
