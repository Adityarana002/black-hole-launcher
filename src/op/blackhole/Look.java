package op.blackhole;

/** Reads an app's icon, finds its main colour and a second one, and builds a planet from them. Same app, same planet, every time. */
final class Look {
    int kind;
    boolean ring;
    float seed;
    final float[] c0 = new float[3], c1 = new float[3], c2 = new float[3], c3 = new float[3];

    private static final java.util.regex.Pattern RINGED = java.util.regex.Pattern.compile("clock|music|spotify|player|podcast|saturn");

    static Look from(int[] argb, String name) {
        double[][] bin = new double[24][4];
        double gs = 0, gn = 0;
        for (int p : argb) {
            if ((p >>> 24) < 128) continue;
            double r = ((p >> 16) & 255) / 255., g = ((p >> 8) & 255) / 255., b = (p & 255) / 255., M = Math.max(r, Math.max(g, b)), m = Math.min(r, Math.min(g, b)), s = M > 0 ? (M - m) / M : 0;
            if (s < .2 || M < .15) { gs += M; gn++; continue; }
            double u = M == r ? (g - b) / (M - m) : M == g ? 2 + (b - r) / (M - m) : 4 + (r - g) / (M - m), w = s * M;
            double[] e = bin[Geo.mod((int) Math.round(u * 4), 24)];
            e[0] += r * w; e[1] += g * w; e[2] += b * w; e[3] += w;
        }
        int best = -1, far = -1;
        for (int i = 0; i < 24; i++) if (bin[i][3] > 0 && (best < 0 || bin[i][3] > bin[best][3])) best = i;
        for (int i = 0; best >= 0 && i < 24; i++) { int t = Math.abs(i - best); if (Math.min(t, 24 - t) > 1 && bin[i][3] > bin[best][3] * .2 && (far < 0 || bin[i][3] > bin[far][3])) far = i; }
        double gv = gn > 0 ? gs / gn : .6;
        double[] A = best < 0 ? new double[]{gv, gv, Math.min(1, gv * 1.04)} : mean(bin[best]), B = far < 0 ? A : mean(bin[far]);
        long n = 7;
        for (int i = 0; i < name.length(); i++) n = (n * 31 + name.charAt(i)) & 0xffffffffL;
        Look l = new Look();
        l.kind = (int) (n % 4);
        /* The clock and the music have rings, like in the design. */
        l.ring = RINGED.matcher(name.toLowerCase(java.util.Locale.ROOT)).find();
        l.seed = 1 + (n >> 8) % 26;
        mix(B, .02, .02, .05, far < 0 ? .62 : .35, l.c0);
        mix(A, 1, 1, 1, .06, l.c1);
        mix(B, 1, 1, 1, .68, l.c2);
        mix(A, 1, 1, 1, .3, l.c3);
        return l;
    }

    private static double[] mean(double[] e) { return new double[]{e[0] / e[3], e[1] / e[3], e[2] / e[3]}; }

    private static void mix(double[] a, double r, double g, double b, double t, float[] o) { o[0] = (float) (a[0] + (r - a[0]) * t); o[1] = (float) (a[1] + (g - a[1]) * t); o[2] = (float) (a[2] + (b - a[2]) * t); }
}
