package op.blackhole;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The endless strip of apps going round the hole. Six fit on the ring; the swap happens in the shadow behind the hole. */
final class Orbit {
    static final int N = 6;

    static final class Slot {
        float off, d, icon = 1, shade = 1, grow = 1, aim, press = 1, pv, back, hx, hy, x, y, r;
        int j;
        String key;
        boolean gap, hidden;
    }

    final Slot[] slots = new Slot[N];
    final List<String> loop = new ArrayList<>();
    final Set<String> gone = new HashSet<>();
    float angle = Geo.AF, speed;
    Slot want;
    private int j0, i0;

    Orbit() { for (int i = 0; i < N; i++) { slots[i] = new Slot(); slots[i].off = i * Geo.TAU / N; } }

    /** all: every app on the phone in the order of their names. first: the ones to start with. */
    boolean sync(List<String> all, Collection<String> first) {
        List<String> was = new ArrayList<>(loop);
        String front = front() == null ? null : front().key;
        Set<String> have = new HashSet<>(all);
        if (loop.isEmpty()) for (String k : first) if (have.contains(k) && !loop.contains(k)) loop.add(k);
        loop.removeIf(k -> !have.contains(k));
        gone.removeIf(loop::contains);
        for (String k : all) if (!loop.contains(k) && !gone.contains(k)) loop.add(k);
        for (String k : all) if (loop.size() < N && gone.remove(k)) loop.add(k);
        if (loop.equals(was)) return false;
        Slot f = front();
        int i = front == null ? -1 : loop.indexOf(front);
        if (was.isEmpty() || f == null) { j0 = 0; i0 = loop.size() > 1 ? 1 : 0; } else { j0 = f.j; i0 = i >= 0 ? i : Geo.mod(i0, Math.max(1, loop.size())); }
        update();
        return true;
    }

    private String app(int j) { return loop.isEmpty() ? null : loop.get(Geo.mod(j - j0 + i0, loop.size())); }

    /** Works out which app each place shows, and how clear its logo is. */
    void update() {
        for (int i = 0; i < N; i++) {
            Slot b = slots[i];
            float d = angle + b.off - Geo.AF;
            int n = -(int) Math.floor((d + 2.618f) / Geo.TAU), j = i + N * n;
            String k = app(j);
            b.d = d + Geo.TAU * n;
            if (k == null ? b.key != null : !k.equals(b.key)) { if (b.j == j && b.key != null) b.grow = .2f; b.key = k; }
            b.j = j;
            b.icon = Geo.smooth((float) (Math.cos(b.d) + .25) / .55f);
            b.shade = .06f + .94f * Geo.smooth(Math.abs(Geo.wrap(b.d + 2.618f)) / .34f);
        }
    }

    Slot front() { Slot f = null; for (Slot b : slots) if (b.key != null && (f == null || Math.abs(Geo.wrap(b.d)) < Math.abs(Geo.wrap(f.d)))) f = b; return f; }

    Slot find(String key) { Slot f = null; for (Slot b : slots) if (key.equals(b.key) && (f == null || Math.abs(b.d) < Math.abs(f.d))) f = b; return f; }

    /** Lets the ring glide to a stop with an app at the front. Returns true while it still moves. */
    boolean settle(float dt, boolean still) {
        float e = 9;
        if (want != null) e = -want.d;
        else for (Slot b : slots) { float d = Geo.wrap(Geo.AF - angle - b.off); if (Math.abs(d) < Math.abs(e)) e = d; }
        if (still) { angle += e; speed = 0; }
        else for (int i = 0; i < 4; i++) {
            float z = dt / 4;
            if (want != null || Math.abs(speed) < 1.7f) speed += (e * 30 - speed * 8.5f) * z; else speed *= Math.exp(-z * 1.2);
            angle += speed * z;
            e -= speed * z;
        }
        boolean moving = true;
        if (Math.abs(e) < .002f && Math.abs(speed) < .015f) { angle += e; speed = 0; want = null; moving = false; }
        keepSmall();
        return moving;
    }

    /** Left alone, the ring drifts on: one lap in about a minute and a half, slower while an app is at the front so its name can be read. */
    void sail(float dt) {
        float e = 9;
        for (Slot b : slots) { float d = Math.abs(Geo.wrap(Geo.AF - angle - b.off)); if (d < e) e = d; }
        speed = 0;
        angle += dt * (e < .2f ? .045f : .045f + (e - .2f) * .2f);
        keepSmall();
    }

    void turn(float d, float dt) { angle += d; speed = speed * .5f + .5f * Geo.clamp(d / Math.max(.008f, dt), -16, 16); }

    /** After thousands of turns the number would lose its fine steps, so whole laps are taken off and the strip moves along instead. */
    private void keepSmall() {
        if (Math.abs(angle) < 40 * Geo.TAU || loop.isEmpty()) return;
        int laps = (int) (angle / Geo.TAU);
        angle -= laps * Geo.TAU;
        i0 = Geo.mod(i0 - N * laps, loop.size());
        for (Slot b : slots) b.j += N * laps;
    }

    /** Puts an app into this place. The ones after it move along by one. */
    void insert(String key, Slot b) {
        String to = b.key;
        if (!key.equals(to)) {
            loop.remove(key);
            gone.remove(key);
            int i = Math.max(0, loop.indexOf(to));
            loop.add(i, key);
            j0 = b.j;
            i0 = i;
        }
        update();
        b.grow = .3f;
        want = b;
    }

    /** Takes an app off the ring. Not possible with six or fewer. */
    boolean take(String key) {
        int i = loop.indexOf(key);
        if (i < 0 || loop.size() <= N) return false;
        Slot f = find(key), k = f != null ? f : front();
        String keep = k.key;
        loop.remove(i);
        gone.add(key);
        j0 = k.j;
        i0 = f != null ? i % loop.size() : loop.indexOf(keep);
        update();
        return true;
    }

    /** The place nearest to this angle. */
    Slot near(float a) { Slot f = slots[0]; for (Slot b : slots) if (Math.abs(Geo.wrap(angle + b.off - a)) < Math.abs(Geo.wrap(angle + f.off - a))) f = b; return f; }

    String save() { return String.join("\n", loop) + "\n\n" + String.join("\n", gone); }

    void load(String s) {
        loop.clear();
        gone.clear();
        if (s == null) return;
        String[] p = s.split("\n\n", -1);
        for (String k : p[0].split("\n")) if (!k.isEmpty() && !loop.contains(k)) loop.add(k);
        if (p.length > 1) for (String k : p[1].split("\n")) if (!k.isEmpty()) gone.add(k);
        j0 = 0;
        i0 = loop.size() > 1 ? 1 : 0;
    }
}
