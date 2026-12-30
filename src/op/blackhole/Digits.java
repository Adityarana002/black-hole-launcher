package op.blackhole;

import java.util.ArrayList;
import java.util.List;

/** The clock's own numbers. Each one is a single wide line on a grid 100 high. */
final class Digits {
    private static final String[] D = {
        "M46 0H66A46 46 0 0 1 112 46V54A46 46 0 0 1 66 100H46A46 46 0 0 1 0 54V46A46 46 0 0 1 46 0", "M0 20L28 0V100", "M2 0H80A25 25 0 0 1 80 50H32A32 32 0 0 0 0 82V100H106", "M2 0H79A25 25 0 0 1 79 50H28H79A25 25 0 0 1 79 100H0", "M80 100V0L0 68H108",
        "M102 0H4V44H74A28 28 0 0 1 74 100H0", "M96 0H46A46 46 0 0 0 0 46V70A30 30 0 0 0 30 100H76A28 28 0 0 0 76 44H0", "M0 0H104L46 100", "M54 48H28A24 24 0 0 1 28 0H80A24 24 0 0 1 80 48H54H82A26 26 0 0 1 82 100H26A26 26 0 0 1 26 48H54", "M8 100H58A46 46 0 0 0 104 54V30A30 30 0 0 0 74 0H28A28 28 0 0 0 28 56H104"};
    private static final int[] W = {112, 28, 106, 104, 108, 102, 104, 104, 108, 104};
    private static final float[][] made = new float[10][];

    static int width(int d) { return W[d]; }

    /** The line as points: x, y, x, y and so on. */
    static float[] line(int d) {
        if (made[d] != null) return made[d];
        List<Float> o = new ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("([MLHVA])([^MLHVA]*)").matcher(D[d]);
        double x = 0, y = 0;
        while (m.find()) {
            String[] s = m.group(2).trim().split(" ");
            double[] n = new double[s.length];
            for (int i = 0; i < n.length; i++) n[i] = Double.parseDouble(s[i]);
            switch (m.group(1).charAt(0)) {
                case 'H': x = n[0]; break;
                case 'V': y = n[0]; break;
                case 'A': {
                    double r = n[0], X = n[5], Y = n[6], dx = X - x, dy = Y - y, q = Math.hypot(dx, dy), h = Math.sqrt(Math.max(0, r * r - q * q / 4)), side = n[4] > 0 ? 1 : -1;
                    double cx = (x + X) / 2 - side * h * dy / q, cy = (y + Y) / 2 + side * h * dx / q, a = Math.atan2(y - cy, x - cx), b = Math.atan2(Y - cy, X - cx), t = b - a;
                    if (side > 0 && t < 0) t += 2 * Math.PI;
                    if (side < 0 && t > 0) t -= 2 * Math.PI;
                    int k = (int) Math.ceil(Math.abs(t) * r / 3);
                    for (int i = 1; i < k; i++) { o.add((float) (cx + r * Math.cos(a + t * i / k))); o.add((float) (cy + r * Math.sin(a + t * i / k))); }
                    x = X; y = Y; break;
                }
                default: x = n[0]; y = n[1];
            }
            o.add((float) x);
            o.add((float) y);
        }
        float[] f = new float[o.size()];
        for (int i = 0; i < f.length; i++) f[i] = o.get(i);
        return made[d] = f;
    }
}
