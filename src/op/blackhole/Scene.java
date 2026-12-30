package op.blackhole;

/** Everything the graphics chip needs for one frame. The touch side fills it in, the drawing side reads it. */
final class Scene {
    static final class Ball { App app; float x, y, r, z, alpha, dim, icon, turn, tilt, sx, sy, front, moon; int moons; }
    static final class Tail { float x, y, m; }
    float time, charge = .8f, glow = 1, x = 180, y = 400, z = 225, len, ring, ringOn, angle, sky = 1, peek = .5f, fade = 1, calm = 1;
    /** calm: how much Home is in front. dark: the orbit is drawn in dark ink, for a light wallpaper. */
    boolean dark;
    final float[] waves = new float[12];
    final Ball[] balls = new Ball[20];
    final Tail[] tails = new Tail[8];
    /** Small lights: x, y, size and strength. neb: how much of the coloured cloud shows behind, thru: in front. veil: 1 blue, 0 orange. */
    final float[] dots = new float[4 * 90];
    float neb, thru, veil;
    int nBalls, nTails, nDots;
    Scene() { for (int i = 0; i < balls.length; i++) balls[i] = new Ball(); for (int i = 0; i < tails.length; i++) tails[i] = new Tail(); }
    Ball ball() { return nBalls < balls.length ? balls[nBalls++] : balls[balls.length - 1]; }
    Tail tail() { return nTails < tails.length ? tails[nTails++] : tails[tails.length - 1]; }
    void clear() { nBalls = nTails = nDots = 0; neb = thru = 0; }
    void dot(float x, float y, float r, float a) { int i = nDots * 4; if (i >= dots.length || a <= .01f) return; dots[i] = x; dots[i + 1] = y; dots[i + 2] = r; dots[i + 3] = a; nDots++; }
}
