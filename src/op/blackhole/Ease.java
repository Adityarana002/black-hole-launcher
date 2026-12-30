package op.blackhole;

import android.animation.TimeInterpolator;

/** The two springs everything in the design moves with, as a list of steps. */
final class Ease implements TimeInterpolator {
    /** What a web page uses when nothing else is said. */
    static final android.animation.TimeInterpolator CSS = new android.view.animation.PathInterpolator(.25f, .1f, .25f, 1);

    static final Ease SPRING = new Ease(0, .058f, .189f, .348f, .505f, .644f, .759f, .849f, .915f, .96f, .99f, 1.007f, 1.016f, 1.02f, 1.019f, 1.017f, 1.014f, 1.011f, 1.008f, 1.006f, 1.004f, 1.002f, 1.001f, 1, 1);
    static final Ease SNAP = new Ease(0, .103f, .331f, .589f, .815f, .98f, 1.079f, 1.122f, 1.123f, 1.101f, 1.069f, 1.038f, 1.012f, .996f, .987f, .984f, .986f, .989f, .993f, .997f, 1, 1.001f, 1.002f, 1.002f, 1);
    private final float[] v;

    private Ease(float... v) { this.v = v; }

    @Override public float getInterpolation(float t) { if (t <= 0) return 0; if (t >= 1) return 1; float x = t * (v.length - 1); int i = (int) x; return v[i] + (v[i + 1] - v[i]) * (x - i); }

    /** A press goes in fast and comes back with a small bounce. */
    static void press(android.view.View w, boolean on, float to) { w.animate().cancel(); w.animate().scaleX(on ? to : 1).scaleY(on ? to : 1).setDuration(Style.ms(on ? 90 : 500)).setInterpolator(SNAP).start(); }
}
