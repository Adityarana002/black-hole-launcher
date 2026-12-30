package op.blackhole;

import java.util.*;

public class LogicTest {
    static int n, bad;
    static void ok(boolean b, String s) { n++; if (!b) { bad++; System.out.println("FAIL " + s); } }

    public static void main(String[] a) {
        for (float h : new float[]{640, 700, 720, 760, 780, 800, 840, 900, 1000}) {
            Geo g = new Geo(h);
            float[] o = new float[4];
            ok(g.per == (h < 720 ? 8 : 16), "places per page " + h);
            for (int i = 1; i < g.row.length; i++) ok(g.row[i] - g.row[i - 1] >= 80, "rows clear of each other " + h);
            for (float z : new float[]{g.homeZ, g.appsZ}) for (float t = 0; t < 7; t += .05f) {
                g.ring(t, 1, Geo.ringScale(z), 0, o);
                ok(o[0] > 12 && o[0] < 348, "ring inside the screen " + h);
                float[] q = new float[2];
                g.at(o[0], o[1], z, q);
                ok(Math.abs(Geo.wrap(q[0] - t)) < .01 && Math.abs(q[1] - 1) < .01, "finger finds the ring " + h + " " + t + " " + q[0] + " " + q[1]);
            }
            g.ring(Geo.AF, 1, Geo.ringScale(g.homeZ), 0, o);
            ok(o[1] + 42 * g.hs < g.labelY - 6, "front planet above its name " + h + ": " + (o[1] + 42 * g.hs) + " " + g.labelY);
            ok(g.labelY + 20 < g.galaxyY - 20, "name above the galaxy " + h);
            g.spiral(300, 700, 0, o); ok(Math.hypot(o[0] - 300, o[1] - 700) < .1, "spiral starts at the app");
            g.spiral(300, 700, 1, o); ok(Math.hypot(o[0] - 180, o[1] - g.ch) < .1, "spiral ends in the hole");
        }
        List<String> all = new ArrayList<>(); for (int i = 0; i < 20; i++) all.add("app" + (char) ('a' + i));
        Orbit r = new Orbit();
        r.sync(all, Arrays.asList("appc", "appm", "missing"));
        ok(r.front().key.equals("appm"), "second one starts at the front, got " + r.front().key);
        ok(r.loop.size() == 20, "every app is on the strip");
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 4000; i++) { float before = r.angle; Map<Orbit.Slot, String> was = new HashMap<>(); for (Orbit.Slot s : r.slots) was.put(s, s.key); r.turn(-.03f, .016f); r.update(); for (Orbit.Slot s : r.slots) { seen.add(s.key); if (!s.key.equals(was.get(s))) ok(s.shade < .25f && s.icon == 0, "swap only in the shadow"); } }
        ok(seen.size() == 20, "going round shows every app: " + seen.size());
        r.angle -= 400; r.update(); String f0 = r.front().key;
        for (int i = 0; i < 900 && r.settle(.016f, false); i++) r.update();
        r.update(); ok(Math.abs(Geo.wrap(r.front().d)) < .01, "stops with an app at the front");
        ok(Math.abs(r.angle) < 45 * Geo.TAU, "number stays small");
        Orbit k = new Orbit(); k.sync(all, Collections.emptyList()); k.angle = 39.98f * Geo.TAU + Geo.AF; k.update(); String[] b4 = new String[6]; for (int i = 0; i < 6; i++) b4[i] = k.slots[i].key; k.angle += .03f * Geo.TAU; k.speed = 0; k.update(); String fr = k.front().key; k.settle(.001f, false); k.update(); ok(k.angle < Geo.TAU * 2 && k.front().key.equals(fr), "taking laps off changes nothing you see");
        String t = r.front().key; ok(r.take(t) && !r.loop.contains(t) && r.gone.contains(t), "take off");
        for (Orbit.Slot s : r.slots) ok(!t.equals(s.key), "gone from the ring");
        Orbit.Slot s = r.slots[2]; String old = s.key; r.insert(t, s); ok(s.key.equals(t) && r.loop.size() == 20 && r.loop.get(Geo.mod(r.loop.indexOf(t) + 1, 20)).equals(old), "put back in place");
        for (int i = 0; i < 40; i++) r.take(r.front().key); ok(r.loop.size() == 6, "never fewer than six");
        String saved = r.save(); Orbit q = new Orbit(); q.load(saved); q.sync(all, Collections.emptyList()); ok(q.loop.equals(r.loop) && q.gone.equals(r.gone), "saved and loaded");
        all.remove(q.loop.get(0)); all.add("new"); q.sync(all, Collections.emptyList()); ok(q.loop.contains("new") && q.loop.size() == 6, "a new app joins, an uninstalled one leaves: " + q.loop.size());
        Orbit few = new Orbit(); few.sync(Arrays.asList("x", "y"), Collections.emptyList()); ok(few.front() != null, "works with two apps"); new Orbit().sync(new ArrayList<>(), Collections.emptyList());
        for (int d = 0; d < 10; d++) { float[] l = Digits.line(d); float x1 = 1e9f, x2 = -1e9f, y1 = 1e9f, y2 = -1e9f; for (int i = 0; i < l.length; i += 2) { x1 = Math.min(x1, l[i]); x2 = Math.max(x2, l[i]); y1 = Math.min(y1, l[i + 1]); y2 = Math.max(y2, l[i + 1]); } ok(x1 > -1 && x2 < Digits.width(d) + 1 && y1 > -1 && y2 < 101 && y2 - y1 > 95, "digit " + d + " " + x1 + " " + x2 + " " + y1 + " " + y2); }
        int[] px = new int[100]; Arrays.fill(px, 0xff25d366); Look w = Look.from(px, "WhatsApp"); ok(w.c1[1] > w.c1[0] && w.c1[1] > w.c1[2], "a green icon makes a green planet"); Arrays.fill(px, 0xff000000); w = Look.from(px, "Black"); for (float c : w.c3) ok(c >= 0 && c <= 1, "black icon is fine"); Look.from(new int[4], "Empty");
        System.out.println(n + " checks, " + bad + " failed"); System.exit(bad > 0 ? 1 : 0);
    }
}
