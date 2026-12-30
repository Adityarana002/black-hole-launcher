package op.blackhole;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.UserHandle;
import android.provider.MediaStore;
import java.io.File;
import java.io.FileOutputStream;
import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;

/** The list of apps. Everything slow happens on one quiet thread, and finished pictures are kept on disk. */
final class Apps extends LauncherApps.Callback {
    static final int LOGO = 86, LOOKS = 8;
    interface Ready { void apps(List<App> list, List<String> first); }

    private final Context c;
    private final LauncherApps la;
    private final UserHandle me = Process.myUserHandle();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Map<String, App> known = new HashMap<>();
    private final File dir;
    private final Ready ready;
    /** Work that comes in after Home was closed is dropped: whoever asked for it is gone. */
    final ExecutorService work = new java.util.concurrent.ThreadPoolExecutor(1, 1, 0, java.util.concurrent.TimeUnit.SECONDS, new java.util.concurrent.LinkedBlockingQueue<>(), r -> { Thread t = new Thread(r, "apps"); t.setPriority(Thread.MIN_PRIORITY + 1); return t; }, new java.util.concurrent.ThreadPoolExecutor.DiscardPolicy());
    private final Runnable again = () -> work.execute(this::load);

    Apps(Context c, Ready ready) {
        this.c = c.getApplicationContext();
        this.ready = ready;
        la = c.getSystemService(LauncherApps.class);
        dir = new File(this.c.getCacheDir(), "planets");
        dir.mkdirs();
        la.registerCallback(this, ui);
        /* Android says nothing through the callback when a work profile comes, goes, unlocks or is paused. */
        android.content.IntentFilter f = new android.content.IntentFilter();
        for (String s : new String[]{Intent.ACTION_MANAGED_PROFILE_ADDED, Intent.ACTION_MANAGED_PROFILE_REMOVED, Intent.ACTION_MANAGED_PROFILE_AVAILABLE, Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE, Intent.ACTION_MANAGED_PROFILE_UNLOCKED, "android.intent.action.PROFILE_ADDED", "android.intent.action.PROFILE_REMOVED"}) f.addAction(s);
        this.c.registerReceiver(profiles, f);
        work.execute(this::load);
    }

    private final android.content.BroadcastReceiver profiles = new android.content.BroadcastReceiver() { @Override public void onReceive(Context x, Intent i) { soon(); } };

    void close() { try { c.unregisterReceiver(profiles); } catch (RuntimeException e) { /* already gone */ } ui.removeCallbacksAndMessages(null); la.unregisterCallback(this); work.shutdown(); }

    /** Several changes often come at once, like after an update, so wait a moment first. */
    private void soon() { ui.removeCallbacks(again); ui.postDelayed(again, 350); }

    @Override public void onPackageRemoved(String p, UserHandle u) { soon(); }
    @Override public void onPackageAdded(String p, UserHandle u) { soon(); }
    @Override public void onPackageChanged(String p, UserHandle u) { soon(); }
    @Override public void onPackagesAvailable(String[] p, UserHandle u, boolean r) { soon(); }
    @Override public void onPackagesUnavailable(String[] p, UserHandle u, boolean r) { soon(); }

    private void load() {
        try {
            List<App> out = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            android.os.UserManager users = c.getSystemService(android.os.UserManager.class);
            for (UserHandle u : la.getProfiles()) for (LauncherActivityInfo i : la.getActivityList(null, u)) {
                boolean mine = u.equals(me);
                ComponentName n = i.getComponentName();
                if (n.getPackageName().equals(c.getPackageName()) && (!mine || !n.getClassName().endsWith(".Hub"))) continue;
                String key = n.flattenToShortString() + (mine ? "" : "#" + c.getSystemService(android.os.UserManager.class).getSerialNumberForUser(u));
                if (!seen.add(key)) continue;
                long stamp = 0;
                try { stamp = c.getPackageManager().getPackageInfo(n.getPackageName(), 0).lastUpdateTime; } catch (PackageManager.NameNotFoundException e) { /* it was just removed */ }
                String plain = String.valueOf(i.getLabel()).trim(), label = mine ? plain : String.valueOf(c.getPackageManager().getUserBadgedLabel(plain, u)).trim();
                /* Android says "Work" in front of a work app, but nothing for a second copy of an app. */
                boolean job = !mine && !label.equals(plain), off = job && users.isQuietModeEnabled(u);
                if (!mine && !job) label = plain + " 2";
                App a = known.get(key);
                if (a == null || a.stamp != stamp || !a.label.equals(label)) {
                    a = new App();
                    a.key = key;
                    a.name = n;
                    a.user = mine ? null : u;
                    a.stamp = stamp;
                    a.label = label.isEmpty() ? n.getPackageName() : label;
                    try { read(a, i.getIcon(0)); } catch (RuntimeException | OutOfMemoryError e) { a.look = Look.from(new int[]{0xff8a8f9a}, a.label); }
                    known.put(key, a);
                }
                a.work = job;
                a.paused = off;
                a.plain = plain.isEmpty() ? a.label : plain;
                out.add(a);
            }
            known.keySet().retainAll(seen);
            Collator by = Collator.getInstance();
            out.sort((x, y) -> { int d = by.compare(x.label, y.label); return d != 0 ? d : x.key.compareTo(y.key); });
            List<String> first = first(out);
            ui.post(() -> ready.apps(out, first));
        } catch (RuntimeException e) { android.util.Log.w("BlackHole", "Could not read the app list", e); }
    }

    /** The apps most people open every day, in the order they join the first two rings. "=0" to "=5" are the phone's own: camera, browser, gallery, phone, messages, settings. */
    private static final String[] DAILY = {"=0", "com.whatsapp", "=1", "=2", "=3", "com.google.android.youtube", "com.instagram.android", "=4", "com.android.vending", "com.google.android.apps.maps", "=5", "com.spotify.music"};

    /** What the orbit starts with. An app that isn't there is left out, and the next one moves up. */
    private List<String> first(List<App> all) {
        Intent[] ask = {new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")), Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY), new Intent(Intent.ACTION_DIAL), Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING), new Intent(android.provider.Settings.ACTION_SETTINGS)};
        String[] hint = {"camera", "chrome|browser|jelly|firefox", "gallery|photos", "dialer|phone", "messag|mms|sms", "settings"};
        Set<String> o = new LinkedHashSet<>();
        for (String d : DAILY) {
            if (d.charAt(0) != '=') { for (App a : all) if (a.user == null && a.name.getPackageName().equals(d)) { o.add(a.key); break; } continue; }
            int i = d.charAt(1) - '0';
            String p = null;
            try { ResolveInfo r = c.getPackageManager().resolveActivity(ask[i], PackageManager.MATCH_DEFAULT_ONLY); if (r != null) p = r.activityInfo.packageName; } catch (RuntimeException e) { /* nothing answers */ }
            String hit = null;
            for (App a : all) if (a.user == null && a.name.getPackageName().equals(p)) { hit = a.key; break; }
            java.util.regex.Pattern h = java.util.regex.Pattern.compile(hint[i]);
            if (hit == null) for (App a : all) if (h.matcher(a.key.toLowerCase()).find()) { hit = a.key; break; }
            if (hit != null) o.add(hit);
        }
        return new ArrayList<>(o);
    }

    private static Bitmap draw(Drawable d, int size, float zoom) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Rect was = d.copyBounds();
        int m = Math.round(size * (zoom - 1) / 2);
        d.setBounds(-m, -m, size + m, size + m);
        d.draw(new Canvas(b));
        d.setBounds(was);
        return b;
    }

    /** Splits an icon into planet colours and a logo. */
    private static void read(App a, Drawable d) {
        int n = 48;
        int[] px = new int[n * n];
        Bitmap whole = draw(d, n, 1);
        whole.getPixels(px, 0, n, 0, 0, n, n);
        whole.recycle();
        a.look = Look.from(px, a.label);
        Drawable front = d instanceof AdaptiveIconDrawable ? ((AdaptiveIconDrawable) d).getForeground() : null;
        Bitmap b = null;
        if (front != null) { b = draw(front, 144, 1.5f); if (!shape(b)) { b.recycle(); b = null; } }
        if (b == null) { b = draw(d, 144, 1); if (!shape(b)) b = round(b); }
        /* When much of a logo would sink into the dark or into its own planet, use the app's plain one-colour logo, if it has one. */
        boolean plain = false;
        if (android.os.Build.VERSION.SDK_INT >= 33 && d instanceof AdaptiveIconDrawable && murky(b, a.look)) {
            Drawable mono = ((AdaptiveIconDrawable) d).getMonochrome();
            Bitmap m = mono == null ? null : draw(mono, 144, 1.5f);
            if (m != null && shape(m)) { b.recycle(); b = m; plain = true; } else if (m != null) m.recycle();
        }
        int[] p = new int[144 * 144];
        b.getPixels(p, 0, 144, 0, 0, 144, 144);
        int x1 = 144, y1 = 144, x2 = -1, y2 = -1;
        double r = 0, g = 0, bl = 0, w = 0, r2 = 0, g2 = 0, b2 = 0;
        for (int i = 0; i < p.length; i++) {
            int al = p[i] >>> 24;
            if (al < 40) continue;
            int x = i % 144, y = i / 144;
            x1 = Math.min(x1, x); x2 = Math.max(x2, x); y1 = Math.min(y1, y); y2 = Math.max(y2, y);
            double k = al / 255., R = ((p[i] >> 16) & 255) / 255., G = ((p[i] >> 8) & 255) / 255., B = (p[i] & 255) / 255.;
            r += R * k; g += G * k; bl += B * k; r2 += R * R * k; g2 += G * G * k; b2 += B * B * k; w += k;
        }
        if (w == 0) return;
        r /= w; g /= w; bl /= w;
        double spread = Math.sqrt(Math.max(0, r2 / w - r * r + g2 / w - g * g + b2 / w - bl * bl)), near = Math.sqrt(sq(r - a.look.c1[0]) + sq(g - a.look.c1[1]) + sq(bl - a.look.c1[2])), light = .3 * r + .59 * g + .11 * bl;
        Bitmap o = Bitmap.createBitmap(LOGO, LOGO, Bitmap.Config.ARGB_8888);
        Paint q = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        /* A one-colour logo that would vanish into its own planet, or into the dark, is carved in white instead. */
        if (plain || spread < .3 && (near < .5 || light < .22)) {
            for (int i = 0; i < p.length; i++) {
                int al = p[i] >>> 24;
                if (al == 0) continue;
                /* Lines in another colour, like dark ones on a green disc, are cut out. Painted over, only a blank disc would be left. */
                double off = Math.sqrt(sq(((p[i] >> 16) & 255) / 255. - r) + sq(((p[i] >> 8) & 255) / 255. - g) + sq((p[i] & 255) / 255. - bl)), keep = plain ? 1 : Math.max(0, Math.min(1, (.5 - off) / .15));
                p[i] = (int) Math.round(al * keep) << 24 | 0xf6f8ff;
            }
            b.setPixels(p, 0, 144, 0, 0, 144, 144);
        }
        float s = LOGO / (float) Math.max(x2 - x1 + 1, y2 - y1 + 1), W = (x2 - x1 + 1) * s, H = (y2 - y1 + 1) * s;
        new Canvas(o).drawBitmap(b, new Rect(x1, y1, x2 + 1, y2 + 1), new android.graphics.RectF((LOGO - W) / 2, (LOGO - H) / 2, (LOGO + W) / 2, (LOGO + H) / 2), q);
        b.recycle();
        a.logo = o;
    }

    /** True when over a third of the logo is very dark or almost the planet's own colour. */
    private static boolean murky(Bitmap b, Look l) {
        int on = 0, bad = 0;
        for (int y = 2; y < b.getHeight(); y += 4) for (int x = 2; x < b.getWidth(); x += 4) {
            int c = b.getPixel(x, y);
            if ((c >>> 24) < 100) continue;
            double R = ((c >> 16) & 255) / 255., G = ((c >> 8) & 255) / 255., B = (c & 255) / 255.;
            on++;
            if (.3 * R + .59 * G + .11 * B < .3 || Math.sqrt(sq(R - l.c1[0]) + sq(G - l.c1[1]) + sq(B - l.c1[2])) < .35) bad++;
        }
        return on > 0 && bad > on * .35;
    }

    private static double sq(double v) { return v * v; }

    /** True when this picture is a real logo shape: not empty, and not a full square. */
    private static boolean shape(Bitmap b) {
        int on = 0, n = 0;
        for (int y = 3; y < b.getHeight(); y += 6) for (int x = 3; x < b.getWidth(); x += 6) { n++; if ((b.getPixel(x, y) >>> 24) > 100) on++; }
        return on > n * .03 && on < n * .7;
    }

    private static Bitmap round(Bitmap b) {
        int n = b.getWidth();
        Bitmap o = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Canvas k = new Canvas(o);
        Path p = new Path();
        p.addCircle(n / 2f, n / 2f, n * .46f, Path.Direction.CW);
        k.clipPath(p);
        k.drawBitmap(b, 0, 0, null);
        b.recycle();
        return o;
    }

    private File file(App a, int place, int size) { return new File(dir, Integer.toHexString((a.key + "|" + a.label).hashCode()) + "-" + Long.toHexString(a.stamp) + "-" + place + "-" + size + "-" + LOOKS + ".png"); }

    /** Finds a finished planet on disk, or gives null. Runs on the quiet thread. */
    Bitmap saved(App a, int place, int size) {
        Bitmap b = BitmapFactory.decodeFile(file(a, place, size).getPath());
        return b != null && b.getWidth() == size ? b : null;
    }

    /** The app's normal icon at the size of a planet, for a phone that can't draw planets. Runs on the quiet thread. */
    Bitmap normal(App a, int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        try {
            for (LauncherActivityInfo i : la.getActivityList(a.name.getPackageName(), a.user == null ? me : a.user)) if (i.getComponentName().equals(a.name)) {
                Drawable d = i.getIcon(0);
                d.setBounds(size / 4, size / 4, size - size / 4, size - size / 4);
                d.draw(new Canvas(b));
                break;
            }
        } catch (RuntimeException | OutOfMemoryError e) { /* its name still shows */ }
        return b;
    }

    void save(App a, int place, int size, Bitmap b) {
        work.execute(() -> {
            String mine = Integer.toHexString((a.key + "|" + a.label).hashCode()) + "-";
            File[] old = dir.listFiles((d, n) -> n.startsWith(mine));
            if (old != null) for (File f : old) f.delete();
            File f = file(a, place, size);
            try (FileOutputStream o = new FileOutputStream(f)) { b.compress(Bitmap.CompressFormat.PNG, 100, o); } catch (java.io.IOException e) { f.delete(); }
        });
    }

    /** The key that pauses work apps, or turns them on again. It looks like an app and stands in the Work view. Null if this phone can't. */
    App key(List<App> all) {
        if (android.os.Build.VERSION.SDK_INT < 28) return null;
        for (App w : all) if (w.work) {
            App a = new App();
            a.key = w.paused ? "!on" : "!off";
            a.name = new ComponentName("op.blackhole.work", a.key);
            a.user = w.user;
            a.label = a.plain = w.paused ? "Turn on" : "Pause";
            Drawable d = c.getDrawable(w.paused ? R.drawable.i_power : R.drawable.i_minus);
            try { read(a, d); } catch (RuntimeException | OutOfMemoryError e) { a.look = Look.from(new int[]{0xff8a8f9a}, a.label); }
            return a;
        }
        return null;
    }

    boolean pause(App key) {
        if (android.os.Build.VERSION.SDK_INT < 28) return false;
        try { c.getSystemService(android.os.UserManager.class).requestQuietModeEnabled(key.key.equals("!off"), key.user); return true; } catch (RuntimeException e) { return false; }
    }

    boolean open(App a, Rect from, Bundle how) {
        try { la.startMainActivity(a.name, a.user == null ? me : a.user, from, how); return true; } catch (RuntimeException e) { return false; }
    }

    void info(App a) { try { la.startAppDetailsActivity(a.name, a.user == null ? me : a.user, null, null); } catch (RuntimeException e) { /* it was just removed */ } }

    void remove(Activity h, App a) { try { h.startActivity(new Intent(Intent.ACTION_DELETE, Uri.fromParts("package", a.name.getPackageName(), null))); } catch (RuntimeException e) { info(a); } }

    boolean removable(App a) { if (a.user != null) return false; try { return (c.getPackageManager().getApplicationInfo(a.name.getPackageName(), 0).flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0; } catch (PackageManager.NameNotFoundException e) { return false; } }
}
