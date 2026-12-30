package op.blackhole;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.AlarmClock;
import android.provider.Settings;
import android.text.TextPaint;
import android.text.format.DateFormat;
import android.util.DisplayMetrics;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The home screen: the hole, the ring of apps, the clock and the app drawer. */
public final class Home extends Activity implements Choreographer.FrameCallback, Apps.Ready {
    private static final class Fall { App app; float x, y, r, t, d; boolean back; Orbit.Slot slot; Runnable done; }

    private final Handler ui = new Handler(Looper.getMainLooper());
    /** Each universe has its own ring of apps. */
    private final Orbit[] orbits = {new Orbit(), new Orbit()};
    private Orbit orbit = orbits[0];
    static Home live; static long homeAt;
    private final Map<String, App> apps = new HashMap<>();
    private final List<Parts.Cell> cells = new ArrayList<>();
    private final List<Fall> falls = new ArrayList<>();
    private final List<float[]> waves = new ArrayList<>();
    private final float[] at = new float[4], ring = new float[4];

    Geo geo;
    private Sky sky;
    private Apps list;
    private Root root;
    private Parts.Clock clock;
    private Parts.Galaxy galaxy;
    private Parts.Dots dots;
    private Bar bar;
    private TextView name, appsName, bin, sub, hint;
    private float binTo = 1;
    private Fx fx;
    private Fx.Stats stats;
    private final Fx.Swirl swirl = new Fx.Swirl();
    private View core;
    private final Map<String, Integer> moons = new HashMap<>();
    private boolean statsOn, pickHole, clockAway, booting;
    private float sA, peek = .5f, neb, moon;
    private int heat;
    private Runnable landed;
    private LinearLayout menu;
    private final View[] places = new View[Orbit.N];
    private float U;

    /** While left alone: the last slow step, how many there were, and how fast the ring drifts. */
    private long was, touched;
    private int calm;
    /** The ring only comes to rest with an app at the front after someone turned it. A tap must not make it jump. */
    private boolean slow, moving, snap = true;
    private float sail, gone, under = 1;
    private android.view.accessibility.AccessibilityManager reader;
    private boolean ticking, resumed, visible, still, spit;
    private long last, wake;
    private float energy = 1, time = 3, spin, z, zv, len, lv, pulse, charge = .8f, chargeTo = .8f, ringA = 0;
    private boolean plugged;
    /** The drawer: 0 closed, 1 open. */
    private float open, openV, openTo, page, pageV, pageTo;
    private int pages = 1;
    /** The app that was swallowed, until you come back. */
    private App away;
    private Orbit.Slot awaySlot;
    private Parts.Cell awayCell;
    private boolean leaving, left;
    /* A finger */
    private Orbit.Slot pickSlot;
    private Parts.Cell pickCell;
    private boolean pickGalaxy, down, moved, turning, paging, pulling, held, dragging, dragMine, onRing, onBin;
    private float x0, y0, x, y, vx, vy, base, ringLast;
    private long tLast;
    private App dragApp;
    private Orbit.Slot aim;
    private final Runnable hold = this::holding;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        Style.own(w);
        Crash.watch(this);
        Style.load(this);
        float[] screen = Geo.screen(this);
        U = screen[0];
        geo = new Geo(screen[1]);
        z = geo.homeZ * .2f;
        root = new Root(this);
        sky = new Sky(this, geo);
        root.addView(sky, new FrameLayout.LayoutParams(-1, -1));
        sky.whenLost(this::lost);
        fx = new Fx(this, geo, U);
        root.addView(fx, new FrameLayout.LayoutParams(-1, -1));
        clock = put(new Parts.Clock(this, geo, U), 0, 0, 360, geo.ch + 60);
        name = text(15, Style.wide, 0xffffffff);
        name.setSingleLine();
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        put(name, 30, geo.labelY - 20, 300, 40);
        galaxy = put(new Parts.Galaxy(this, U), 122, geo.galaxyY - 38, 116, 76);
        appsName = text(13, Style.wide, 0xffffffff);
        appsName.setText("Apps");
        put(appsName, 120, geo.appsY - 14, 120, 28);
        sub = text(15, Style.firm, Style.muted);
        put(sub, 90, 150 + geo.pad, 180, 48);
        sub.setVisibility(View.INVISIBLE);
        sub.setOnClickListener(v -> { if (Shade.live != null) Shade.live.open(true); });
        hint = text(15, Style.plain, Style.muted);
        put(hint, 30, 108 + geo.pad, 300, 22);
        hint.setAlpha(0);
        finder();
        stats = new Fx.Stats(this, geo, U);
        root.addView(stats, new FrameLayout.LayoutParams(-1, -1));
        core = put(new View(this), 150, geo.ch - 30, 60, 60);
        core.setContentDescription("The black hole. Tap to fly to the other universe, hold for phone stats");
        core.setOnClickListener(v -> through());
        core.setOnLongClickListener(v -> { stats(true); return true; });
        boolean three = Settings.Secure.getInt(getContentResolver(), "navigation_mode", 0) == 0;
        dots = put(new Parts.Dots(this, U), 80, geo.pad + geo.vh - (three ? 53.5f : 41.5f) - 10, 200, 20);
        dots.setAlpha(0);
        dots.pages(this::flip);
        for (int i = 0; i < 2; i++) {
            final int d = i == 0 ? -1 : 1;
            Panel.Icon a = arrows[i] = put(new Panel.Icon(this, i == 0 ? R.drawable.i_left : R.drawable.i_right, 22), i == 0 ? 18 : 294, geo.pad + geo.vh - 50, 48, 48);
            a.setContentDescription(i == 0 ? "Previous page" : "Next page");
            a.setOnClickListener(v -> flip(d));
            a.setAlpha(0);
            if (three) a.setTag(this);
            if (three) a.setVisibility(View.GONE);
        }
        if (Flavor.FULL) bar = put(new Bar(this, U, false), 0, 12 + geo.pad, 360, 28);
        for (int i = 0; i < places.length; i++) {
            final int n = i;
            places[i] = put(new View(this), 152, geo.cy - 28, 56, 56);
            places[i].setOnClickListener(v -> tapSlot(orbit.slots[n]));
        }
        reader = getSystemService(android.view.accessibility.AccessibilityManager.class);
        clock.setOnClickListener(v -> openClock());
        galaxy.setContentDescription("All apps");
        galaxy.setOnClickListener(v -> drawer(true));
        appsName.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        bin = new TextView(this) {
            private final android.graphics.drawable.Drawable d = getResources().getDrawable(R.drawable.i_trash, null).mutate();
            @Override protected void onDraw(android.graphics.Canvas c) {
                super.onDraw(c);
                if (getLayout() == null) return;
                float w = getLayout().getLineWidth(0), s = 21 * U, x = (getWidth() - w - s - 10 * U) / 2;
                d.setTint(getCurrentTextColor());
                d.setBounds(0, 0, 96, 96);
                c.save(); c.translate(x, (getHeight() - s) / 2); c.scale(s / 96, s / 96); d.draw(c); c.restore();
            }
        };
        bin.setTypeface(Style.plain);
        bin.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, 15 * U * Math.min(1.2f, getResources().getConfiguration().fontScale));
        bin.setTextColor(0xffffffff);
        bin.setGravity(Gravity.CENTER);
        bin.setIncludeFontPadding(false);
        bin.setPadding(Math.round(31 * U), 0, 0, 0);
        bin.setPaintFlags(bin.getPaintFlags() | Style.TEXT);
        bin.setText("Remove");
        bin.setBackground(pill(28));
        put(bin, 100, 42 + geo.pad, 160, 56);
        bin.setAlpha(0);
        bin.setVisibility(View.INVISIBLE);
        menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setBackground(plain(26));
        menu.setClipToOutline(true);
        menu.setVisibility(View.INVISIBLE);
        root.addView(menu, new FrameLayout.LayoutParams(Math.round(208 * U), -2));
        FrameLayout wide = new Sides(this);
        wide.addView(root, new FrameLayout.LayoutParams(Math.round(360 * U), -1, Gravity.CENTER_HORIZONTAL));
        setContentView(wide);
        Style.focus(root);
        live = this;
        for (int i = 0; i < 2; i++) orbits[i].load(getPreferences(MODE_PRIVATE).getString(i == 0 ? "orbit" : "orbit2", null));
        orbit = orbits[Style.uni];
        if (b == null) shown(getIntent());
        int n = Settings.Global.getInt(getContentResolver(), Settings.Global.BOOT_COUNT, 1);
        booting = Style.prefs(this).getInt("boots", 0) != n && Settings.Global.getFloat(getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1) != 0;
        if (booting) { Style.prefs(this).edit().putInt("boots", n).apply(); z = 2; }
        list = new Apps(this, this);
        list.work.execute(() -> { Bitmap g = Parts.Galaxy.paint(); ui.post(() -> galaxy.set(g)); });
        clock(false);
        sheet = new Custom(this, U);
        sheet.setVisibility(View.INVISIBLE);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(-1, Math.round(Custom.HIGH * U), Gravity.BOTTOM);
        root.addView(sheet, sp);
        float[] o = new float[3];
        geo.ring(Geo.AF + (float) Math.PI, 1, Geo.ringScale(geo.homeZ), 0, o);
        room = o[1] - 24 - ((Flavor.FULL ? 200 : 156) + geo.pad);
        widgets = new android.appwidget.AppWidgetHost(getApplicationContext(), 77);
        redress();
        showWidget(Style.prefs(this).getInt("widget", 0));
        for (String k : Style.prefs(this).getString("cards", "").split(",")) if (!k.isEmpty()) cards.add(k);
        cards();
        wake = SystemClock.uptimeMillis();
    }

    /* ===== The look ===== */

    private static final Map<String, Bitmap> planets = new HashMap<>();
    /** The finished planet of an app, for the panels and the lock screen. */
    /** Home itself while it is in front, or null. */
    static Home front() { return live != null && live.resumed ? live : null; }
    static Sky sky_() { return live == null ? null : live.sky; }

    static Bitmap planetOf(String pkg) { return planets.get(pkg); }

    private Custom sheet;
    private boolean sheetOn, shading;
    private int dressed = -1;
    private List<App> all = new ArrayList<>();
    private List<String> firsts = new ArrayList<>();

    /** Puts the chosen colour and font on everything. */
    /** On a tablet lying down Home stands in the middle. The same wallpaper, a little darker, fills both sides. */
    private void sides() {
        if (getResources().getConfiguration().smallestScreenWidthDp < 600) return;
        if (Style.wall == null) { getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xff000000)); return; }
        android.graphics.drawable.BitmapDrawable b = new android.graphics.drawable.BitmapDrawable(getResources(), Style.wall);
        b.setColorFilter(new android.graphics.PorterDuffColorFilter(0xffb8b8b8, android.graphics.PorterDuff.Mode.MULTIPLY));
        getWindow().setBackgroundDrawable(b);
    }

    void redress() {
        dressed = Style.version;
        sides();
        clock.dress();
        float fs = Math.min(1.2f, getResources().getConfiguration().fontScale) * U * Style.type.size;
        sub.setTextColor(Style.muted);
        inked = false;
        signs(false);
        Shade.ink(false);
        galaxy.dark(false);
        if (bar != null) bar.ink(-1);
        name.setTextColor(-1);
        appsName.setTextColor(-1);
        hint.setTextColor(Style.muted);
        find.setBackground(pill(21));
        find.setHintTextColor(Style.muted);
        findX.tint(Style.muted);
        sides(hasWork);
        for (Panel.Icon a : arrows) a.tint(Style.muted);
        clock.sweep();
        TextView[] t = {name, appsName};
        float[] size = {15, 13};
        for (int i = 0; i < 2; i++) { t[i].setTypeface(Style.wide); t[i].setFontFeatureSettings("lnum"); t[i].setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size[i] * fs); }
        name.setShadowLayer(13 * U, 0, 0, Style.alpha(Style.accent, .75f));
        menu.setBackground(plain(26));
        bin.setBackground(pill(28));
        dots.invalidate();
        if (sheetOn) sheet.build();
        if (!all.isEmpty()) apps(all, firsts);
        pulse = Math.max(pulse, .8f);
        wave(180, geo.cy, 1);
        Shade.warm(1500);
        poke(true);
    }

    private final Panel.Icon[] arrows = new Panel.Icon[2];

    private void flip(int d) { int p = Math.round(pageTo) + d; if (p < 0 || p >= pages) return; buzz(HapticFeedbackConstants.CLOCK_TICK); pageTo = p; poke(true); }

    private boolean inked;

    /** Android's own time, Wi-Fi and battery at the top turn dark too, or they would be white on white. The full version draws its own. */
    private void signs(boolean dark) {
        if (Flavor.FULL) return;
        View d = getWindow().getDecorView();
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            android.view.WindowInsetsController c = d.getWindowInsetsController();
            int both = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if (c != null) c.setSystemBarsAppearance(dark ? both : 0, both);
        } else d.setSystemUiVisibility(dark ? d.getSystemUiVisibility() | 8192 | 16 : d.getSystemUiVisibility() & ~(8192 | 16));
    }

    /** On a pale wallpaper everything that stands right on it turns dark. In the drawer the wallpaper is dim, so there it turns back. */
    private void ink(boolean on) {
        if (on == inked) return;
        inked = on;
        int c = on ? 0xff17120e : -1;
        name.setTextColor(c);
        appsName.setTextColor(c);
        sub.setTextColor(on ? c : Style.muted);
        name.setShadowLayer(on ? 0 : 13 * U, 0, 0, on ? 0 : Style.alpha(Style.accent, .75f));
        galaxy.dark(on);
        if (bar != null) bar.ink(c);
        signs(on);
        Shade.ink(on && resumed);
    }

    /** Opens the list of what still has to be switched on. */
    void steps() { tip(null); sheet.setup = true; if (sheetOn) sheet.build(); else customize(true); }

    private boolean unready() { return Flavor.FULL && !Style.prefs(this).getBoolean("setup", false) && Custom.missing(this) > 0; }


    void customize(boolean on) {
        if (on == sheetOn) return;
        final float tall = sheet.high();
        if (!on) sheet.setup = false;
        sheetOn = on;
        if (on) { buzz(HapticFeedbackConstants.KEYBOARD_TAP); sheet.build(); sheet.setVisibility(View.VISIBLE); sheet.setTranslationY(tall * U); }
        sheet.animate().translationY(on ? 0 : tall * U).setDuration(Style.ms(still ? 0 : 550)).setInterpolator(Ease.SPRING).withEndAction(() -> { if (!sheetOn) sheet.setVisibility(View.INVISIBLE); }).start();
        poke(true);
    }

    /** The design writes "Sunday 27 December". Other languages keep the order they are used to. */
    static String day(boolean week) { Locale l = Locale.getDefault(); return "en".equals(l.getLanguage()) ? week ? "EEEE d MMMM" : "d MMMM" : DateFormat.getBestDateTimePattern(l, week ? "EEEEdMMMM" : "dMMMM"); }

    float holeY() { return geo.ch; }

    Parts.Clock face() { return clock; }

    void orbitApps() { customize(false); drawer(true); }

    void resetAll() {
        for (String k : new ArrayList<>(cards)) card(k);
        dropWidget();
        Style.prefs(this).edit().putInt("colour", 0).putInt("font", 0).putInt("paper", 0).putBoolean("blend", true).putBoolean("sound", false).putBoolean("lock", true).putBoolean("recent", true).putString("bar", "ring").remove("tiles18").remove("tiles").apply();
        Shade.fresh();
        for (Orbit o : orbits) { o.loop.clear(); o.gone.clear(); }
        Style.load(this);
        redress();
        Toast.makeText(this, "Everything is as it was", Toast.LENGTH_SHORT).show();
    }

    /* The cards under the clock: two at most, side by side. One alone takes the whole width. */
    private final List<String> cards = new ArrayList<>();
    private final List<Card> shown = new ArrayList<>();

    boolean hasCard(String k) { return cards.contains(k); }

    void card(String k) {
        if (!cards.remove(k)) { dropWidget(); cards.add(k); if (cards.size() > 2) cards.remove(0); }
        Style.prefs(this).edit().putString("cards", String.join(",", cards)).apply();
        cards();
    }

    private void cards() {
        for (Card c : shown) root.removeView(c);
        shown.clear();
        if (room < 50) return;
        float top = (geo.small ? 199 : Flavor.FULL ? 200 : 156) + geo.pad;
        for (int i = 0; i < cards.size(); i++) {
            Card c = put(new Card(this, cards.get(i), U, geo.small || room < 68, 16 + i * 168, top, geo.ch), 16 + i * 168, top, cards.size() > 1 ? 160 : 328, geo.small || room < 68 ? 50 : 68);
            root.removeView(c);
            root.addView(c, root.indexOfChild(clock) + 1);
            c.setOnClickListener(v -> tapCard(c, 16 + 12 + 20 + shown.indexOf(c) * 168, top + 34));
            shown.add(c);
        }
        tellCards();
        poke(true);
    }

    private void tellCards() { for (Card c : shown) c.read(Math.round(chargeTo * 100)); }

    private void tapCard(Card c, float cx, float cy) {
        if (away != null || clockAway || sheetOn) return;
        if (c.kind.equals("Battery")) { stats(true); return; }
        for (App a : all) if (a.name.getPackageName().equals(c.pkg)) { launch(a, cx, cy, 20); return; }
        Toast.makeText(this, "No app here opens this", Toast.LENGTH_SHORT).show();
    }

    void allBack() { orbit.gone.clear(); List<String> k = new ArrayList<>(); for (App a : all) k.add(a.key); orbit.sync(k, firsts); store(); Toast.makeText(this, "Every app is back in orbit", Toast.LENGTH_SHORT).show(); poke(true); }

    /** A tap on another wallpaper while one is still being made: only the last one counts. */
    int papering = -1;

    void paper(int kind) {
        papering = kind;
        Thread t = new Thread(() -> {
            synchronized (Paper.class) {
                if (papering != kind) return;
                Paper.make(this, kind, null);
            }
            ui.post(() -> { if (papering != kind) return; papering = -1; Style.set(this, "paper", kind); redress(); });
        }, "paper");
        t.start();
    }

    void pickPhoto() { try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), 5); } catch (RuntimeException e) { Toast.makeText(this, "No app here can pick a photo", Toast.LENGTH_SHORT).show(); } }

    private void photo(android.net.Uri u) {
        list.work.execute(() -> {
            Bitmap b = null;
            try {
                android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                try (java.io.InputStream i = getContentResolver().openInputStream(u)) { android.graphics.BitmapFactory.decodeStream(i, null, o); }
                int n = 1;
                while (Math.min(o.outWidth, o.outHeight) / (n * 2) >= 640) n *= 2;
                o.inJustDecodeBounds = false;
                o.inSampleSize = n;
                try (java.io.InputStream i = getContentResolver().openInputStream(u)) { b = android.graphics.BitmapFactory.decodeStream(i, null, o); }
                int turn = 0;
                try (java.io.InputStream i = getContentResolver().openInputStream(u)) { int e = new android.media.ExifInterface(i).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1); turn = e == 6 ? 90 : e == 3 ? 180 : e == 8 ? 270 : 0; } catch (java.io.IOException e) { /* a picture without that note */ }
                if (b != null && turn != 0) { android.graphics.Matrix m = new android.graphics.Matrix(); m.setRotate(turn); b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true); }
                if (b != null) Paper.make(this, 7, b);
            } catch (java.io.IOException | RuntimeException | OutOfMemoryError e) { b = null; }
            boolean ok = b != null;
            if (ok) b.recycle();
            ui.post(() -> { if (ok) { Style.set(this, "paper", 7); redress(); } else Toast.makeText(this, "That picture can't be used", Toast.LENGTH_SHORT).show(); });
        });
    }

    /** A folding phone, or another resolution: everything is measured once, so it starts over. */
    @Override public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        float[] n = Geo.screen(this);
        if (Math.abs(n[0] - U) > .01f || Math.abs(n[1] - geo.real) > 1) recreate();
    }

    boolean isHome() { return Custom.home(this); }

    private long askedAt;

    void askHome() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 29) { android.app.role.RoleManager m = getSystemService(android.app.role.RoleManager.class); if (m != null && m.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)) { askedAt = SystemClock.uptimeMillis(); startActivityForResult(m.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME), 6); return; } }
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (RuntimeException e) { Toast.makeText(this, "Open Settings, Apps, Default apps, Home app", Toast.LENGTH_LONG).show(); }
    }

    /** The very first time: how it works, in six short lines. The Black Hole app can show it again. */
    private void hello() {
        if (!resumed || sheetOn || tip != null || open > .1f) return;
        Style.prefs(this).edit().putBoolean("met", true).apply();
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        android.graphics.drawable.GradientDrawable card = new android.graphics.drawable.GradientDrawable();
        card.setColor(Style.mix(Style.high, -1, .03f)); card.setCornerRadius(28 * U); card.setStroke(Math.max(1, Math.round(.5f * U)), 0x24ffffff);
        l.setBackground(card);
        l.setClickable(true);
        int g = Math.round(20 * U);
        l.setPadding(g, g, g, Math.round(16 * U));
        TextView hi = text(18, Style.wide, -1);
        hi.setText("Welcome"); hi.setGravity(Gravity.LEFT); hi.setPadding(0, 0, 0, Math.round(14 * U));
        l.addView(hi);
        for (String s : new String[]{"Swipe around to spin your apps", "Swipe up to see all of them", "Tap the hole for a second ring", "Hold the hole to check your phone", "Hold an app to move or remove it", "Hold an empty spot for new looks"}) { TextView t = text(15, Style.plain, -1); t.setText(s); t.setGravity(Gravity.LEFT); t.setPadding(0, 0, 0, Math.round(11 * U)); l.addView(t); }
        LinearLayout b = new LinearLayout(this);
        TextView no = text(15, Style.plain, -1), yes = text(15, Style.plain, Style.onAccent);
        for (TextView t : new TextView[]{no, yes}) { android.graphics.drawable.GradientDrawable k = new android.graphics.drawable.GradientDrawable(); k.setColor(t == yes ? Style.accent : 0x17ffffff); k.setCornerRadius(24 * U); t.setBackground(k); }
        no.setText("Later");
        if (isHome() && !unready()) no.setVisibility(View.GONE);
        b.setPadding(0, Math.round(6 * U), 0, 0);
        boolean more = unready();
        yes.setText(more ? "Set it up" : isHome() ? "Got it" : "Make it my home screen");
        no.setOnClickListener(v -> tip(null));
        yes.setOnClickListener(v -> { tip(null); if (more) steps(); else if (!isHome()) askHome(); });
        b.addView(no, new LinearLayout.LayoutParams(Math.round(80 * U), Math.round(48 * U)));
        LinearLayout.LayoutParams yp = new LinearLayout.LayoutParams(0, Math.round(48 * U), 1);
        yp.leftMargin = no.getVisibility() == View.GONE ? 0 : Math.round(8 * U);
        b.addView(yes, yp);
        l.addView(b, new LinearLayout.LayoutParams(-1, -2));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(Math.round(320 * U), -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        p.bottomMargin = Math.round(60 * U);
        /* Home steps back behind it, or the planets seem to stick out from under the card. */
        FrameLayout back = new FrameLayout(this);
        back.setBackgroundColor(0xd0000000);
        back.setOnClickListener(v -> tip(null));
        back.addView(l, p);
        root.addView(back, new FrameLayout.LayoutParams(-1, -1));
        tip = back;
        poke(true);
    }

    private View tip;
    private final Runnable greet = this::hello;

    private final Runnable nudge = () -> { if (resumed && !sheetOn && tip == null && open < .1f && away == null && unready()) steps(); }, again = () -> { if (sheetOn && sheet.setup) sheet.build(); };

    private void tip(View v) { if (tip != null && v == null) { root.removeView(tip); tip = null; poke(true); } }

    private long drawn, late;

    String speed() { return drawn == 0 ? "" : "Late frames: " + late + " of " + drawn + "\n"; }

    /* ===== The widget under the clock ===== */

    private android.appwidget.AppWidgetHost widgets;
    private android.appwidget.AppWidgetHostView widget;
    private float room;
    private int asking;
    private android.appwidget.AppWidgetProviderInfo wanted;

    float widgetRoom() { return room; }

    boolean hasWidget() { return widget != null; }

    List<android.appwidget.AppWidgetProviderInfo> widgetChoices() {
        List<android.appwidget.AppWidgetProviderInfo> o = new ArrayList<>();
        /* Some small Android Go phones have no widgets at all. */
        if (android.appwidget.AppWidgetManager.getInstance(this) == null) return o;
        for (android.appwidget.AppWidgetProviderInfo i : android.appwidget.AppWidgetManager.getInstance(this).getInstalledProviders()) {
            int high = i.minResizeHeight > 0 ? Math.min(i.minResizeHeight, i.minHeight) : i.minHeight;
            if ((i.widgetCategory & android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != 0 && high <= room * U && Math.min(i.minWidth, i.minResizeWidth > 0 ? i.minResizeWidth : i.minWidth) <= 330 * U) o.add(i);
        }
        o.sort((a, b) -> a.loadLabel(getPackageManager()).compareToIgnoreCase(b.loadLabel(getPackageManager())));
        return o;
    }

    /** An app widget and our own cards share one place, so only one of the two can be there. */
    void pickWidget(android.appwidget.AppWidgetProviderInfo i) {
        asking = widgets.allocateAppWidgetId();
        wanted = i;
        if (android.appwidget.AppWidgetManager.getInstance(this).bindAppWidgetIdIfAllowed(asking, i.provider)) { setUp(); return; }
        try { startActivityForResult(new Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_BIND).putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, asking).putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, i.provider), 7); } catch (RuntimeException e) { widgets.deleteAppWidgetId(asking); }
    }

    private void setUp() {
        if (wanted != null && wanted.configure != null) try { widgets.startAppWidgetConfigureActivityForResult(this, asking, 0, 8, android.os.Build.VERSION.SDK_INT >= 34 ? android.app.ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle() : null); return; } catch (RuntimeException e) { /* it can do without */ }
        keepWidget();
    }

    private void keepWidget() { int id = asking; dropWidget(); for (String k : new ArrayList<>(cards)) card(k); Style.prefs(this).edit().putInt("widget", id).apply(); showWidget(id); if (sheetOn) sheet.build(); }

    void dropWidget() { int id = Style.prefs(this).getInt("widget", 0); if (widget != null) root.removeView(widget); widget = null; if (id != 0) widgets.deleteAppWidgetId(id); Style.prefs(this).edit().remove("widget").apply(); }

    private void showWidget(int id) {
        if (id == 0 || room < 70 || android.appwidget.AppWidgetManager.getInstance(this) == null) return;
        android.appwidget.AppWidgetProviderInfo i = android.appwidget.AppWidgetManager.getInstance(this).getAppWidgetInfo(id);
        if (i == null) { Style.prefs(this).edit().remove("widget").apply(); return; }
        try {
            widget = widgets.createView(getApplicationContext(), id, i);
            float d = getResources().getDisplayMetrics().density;
            int w = Math.round(328 * U / d), h = Math.round(room * U / d);
            widget.updateAppWidgetSize(null, w, h, w, h);
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(Math.round(328 * U), Math.round(room * U));
            p.leftMargin = Math.round(16 * U);
            p.topMargin = Math.round(((Flavor.FULL ? 200 : 156) + geo.pad) * U);
            root.addView(widget, root.indexOfChild(clock) + 1, p);
        } catch (RuntimeException e) { widget = null; }
    }

    @Override protected void onActivityResult(int code, int result, Intent d) {
        super.onActivityResult(code, result, d);
        /* Home may have been restarted while the widget's own page was open. The answer says which widget it was about. */
        if ((code == 7 || code == 8) && asking == 0) {
            asking = d == null ? 0 : d.getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
            if (asking == 0) return;
            wanted = android.appwidget.AppWidgetManager.getInstance(this).getAppWidgetInfo(asking);
        }
        /* Once someone has said "don't ask again", Android's question closes at once. Its settings page still works. */
        if (code == 6 && result != RESULT_OK && SystemClock.uptimeMillis() - askedAt < 700) try { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); } catch (RuntimeException e) { /* no settings app */ }
        if (code == 5 && result == RESULT_OK && d != null && d.getData() != null) photo(d.getData());
        if (code == 6 && sheetOn) sheet.build();
        if (code == 7) { if (result == RESULT_OK) setUp(); else widgets.deleteAppWidgetId(asking); }
        if (code == 8) { if (result == RESULT_OK) keepWidget(); else widgets.deleteAppWidgetId(asking); }
    }

    /** The design blurs what is behind the menu. A fuller colour does the same job here: the words stay easy to read. */
    private GradientDrawable plain(float r) { GradientDrawable g = pill(r); g.setColor(Style.high & 0xffffff | 0xf0000000); return g; }

    private GradientDrawable pill(float r) { GradientDrawable g = new GradientDrawable(); g.setColor(Style.up); g.setCornerRadius(r * U); g.setStroke(Math.max(1, Math.round(.5f * U)), 0x24ffffff); return g; }

    private TextView text(float size, android.graphics.Typeface f, int color) {
        TextView t = new TextView(this);
        t.setTypeface(f);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * (f == Style.wide ? Style.type.size : 1) * U * Math.min(1.2f, getResources().getConfiguration().fontScale));
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setPaintFlags(t.getPaintFlags() | Style.TEXT);
        return t;
    }

    private <V extends View> V put(V v, float x, float y, float w, float h) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(Math.round(w * U), Math.round(h * U));
        p.leftMargin = Math.round(x * U);
        p.topMargin = Math.round(y * U);
        root.addView(v, p);
        return v;
    }

    /* ===== Coming and going ===== */

    private final BroadcastReceiver news = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (!Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())) { clock(true); return; }
            int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 80), s = Math.max(1, i.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
            boolean p = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            chargeTo = l / (float) s;
            heat = Math.round(i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300) / 10f);
            tellCards();
            if (p != plugged) { plugged = p; if (p && resumed && SystemClock.uptimeMillis() - shownAt > 600) { pulse = 1; wave(180, geo.cy, 1.2f); if (statsOn) stats(false); drawer(false); Tones.note(Home.this); } }
            poke(false);
        }
    };

    private final Runnable drift = new Runnable() {
        @Override public void run() {
            if (!visible || still) return;
            /* Nobody is touching it: everything keeps moving, but slowly, and 15 steps a second are plenty for that. */
            long now = SystemClock.uptimeMillis();
            float dt = Geo.clamp((now - was) / 1000f, 0, .1f);
            was = now;
            if (!Shade.covering()) {
                gone += dt; if (gone > .05f) { if (open < .02f && !leaving) galaxy.turn(gone * 10); gone = 0; }
                if (now > calmAt) snap(now);
                if (!ticking) { slow = true; if (step(dt)) poke(false); slow = false; if (++calm % 20 == 0) describe(); }
            }
            ui.postDelayed(this, 66);
        }
    };

    /** Home as it looks at rest, small and blurred: what the open apps float in front of. */
    static volatile Bitmap haze;
    private long calmAt;

    private void snap(long now) {
        if (!Flavor.FULL || !resumed || ticking && !plugged || open > .01f || away != null || clockAway || statsOn || sheetOn || fx.dive >= 0 || fx.boot >= 0 || landed != null || Math.abs(z - geo.homeZ) > geo.homeZ * .05f || sky.getWidth() == 0) return;
        calmAt = now + 45000;
        final Bitmap back = Bitmap.createBitmap(180, Math.max(1, 180 * sky.getHeight() / sky.getWidth()), Bitmap.Config.ARGB_8888), top = back.copy(Bitmap.Config.ARGB_8888, true);
        try {
            android.view.PixelCopy.request(sky, back, a -> {
                if (a != android.view.PixelCopy.SUCCESS || !resumed) return;
                try { android.view.PixelCopy.request(getWindow(), top, b -> {
                    if (b == android.view.PixelCopy.SUCCESS) new android.graphics.Canvas(back).drawBitmap(top, 0, 0, null);
                    new Thread(() -> { for (int i = 0; i < 3; i++) blur(back, 4); haze = back; }).start();
                }, ui); } catch (RuntimeException e) { /* Home just left */ }
            }, ui);
        } catch (RuntimeException e) { /* the same */ }
    }

    /** Each pass spreads every point over its neighbours, first sideways and then up and down. Three passes look like a real blur. */
    private static void blur(Bitmap b, int r) {
        int w = b.getWidth(), h = b.getHeight(), n = 2 * r + 1;
        int[] p = new int[w * h], q = new int[w * h];
        b.getPixels(p, 0, w, 0, 0, w, h);
        for (int side = 0; side < 2; side++) {
            int len = side == 0 ? w : h, rows = side == 0 ? h : w, step = side == 0 ? 1 : w, next = side == 0 ? w : 1;
            for (int y = 0; y < rows; y++) {
                int at = y * next, R = 0, G = 0, B = 0;
                for (int i = -r; i <= r; i++) { int c = p[at + Math.max(0, Math.min(len - 1, i)) * step]; R += c >> 16 & 255; G += c >> 8 & 255; B += c & 255; }
                for (int x = 0; x < len; x++) {
                    q[at + x * step] = 0xff000000 | R / n << 16 | G / n << 8 | B / n;
                    int in = p[at + Math.min(len - 1, x + r + 1) * step], out = p[at + Math.max(0, x - r) * step];
                    R += (in >> 16 & 255) - (out >> 16 & 255); G += (in >> 8 & 255) - (out >> 8 & 255); B += (in & 255) - (out & 255);
                }
            }
            int[] t = p; p = q; q = t;
        }
        b.setPixels(p, 0, w, 0, 0, w, h);
    }

    @Override protected void onStart() {
        super.onStart();
        sky.onResume();
        visible = true;
        shownAt = SystemClock.uptimeMillis();
        notes();
        still = Settings.Global.getFloat(getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1) == 0;
        IntentFilter f = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        f.addAction(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(news, f);
        Style.load(this);
        if (dressed != Style.version) redress();
        if (tip == null && !Style.prefs(this).getBoolean("met", false)) { ui.removeCallbacks(greet); ui.postDelayed(greet, booting ? 3400 : 1800); }
        else if (tip == null && unready()) { ui.removeCallbacks(nudge); ui.postDelayed(nudge, booting ? 3400 : 900); }
        /* A switch that was just turned on can take a moment to show. */
        if (sheetOn && sheet.setup) { sheet.build(); ui.removeCallbacks(again); ui.postDelayed(again, 900); }
        try { widgets.startListening(); } catch (RuntimeException e) { /* an app sent a broken widget */ }
        clock(false);
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        calmAt = SystemClock.uptimeMillis() + 1500;
        Shade.ownTop();
        Shade.check();
        Shade.ink(inked);
        Home.homeAt = SystemClock.uptimeMillis();
        if (Flavor.FULL && Shade.covered()) {
            /* A picture of the app hides Home until it has drawn itself. The hole starts right in front of you and pulls back, like in the design. */
            boolean flew = SystemClock.uptimeMillis() - Lock.leftAt < 2500;
            if (SystemClock.uptimeMillis() - Recent.leftAt < 1500) { z = geo.homeZ; pulse = .8f; if (away != null) { away = null; if (awaySlot != null) awaySlot.hidden = false; awaySlot = null; awayCell = null; cellsOpen = -1; } } else if (flew) { z = 8; neb = 1.1f; peek = .5f; pulse = 1.6f; if (away != null) { away = null; if (awaySlot != null) awaySlot.hidden = false; awaySlot = null; awayCell = null; cellsOpen = -1; } } else { z = 4600; peek = 0; }
            zv = 0; ringA = z == geo.homeZ ? 1 : 0; leaving = left = false; arrive = 3;
        }
        else if (away != null && left) {
            overridePendingTransition(R.anim.none, Style.at(R.anim.back_out, R.anim.back_out_n, R.anim.back_out_c));
            /* The planet pops out once Home has finished sliding in, so you get to see it. */
            leaving = false;
            spit = true;
            ui.postDelayed(spitNow, Style.ms(546));
        }
        else if (clockAway && left) { overridePendingTransition(R.anim.none, Style.at(R.anim.back_out, R.anim.back_out_n, R.anim.back_out_c)); leaving = left = false; tick = true; ui.postDelayed(tickNow, Style.ms(494)); }
        else if (SystemClock.uptimeMillis() - Lock.leftAt < 1500) { Lock.leftAt = 0; pulse = 1.6f; lv = 9; wave(180, geo.cy, 1.2f); Tones.note(this); }
        poke(true);
    }

    private long shownAt;

    /** Frames until the picture of the app may go. */
    private int arrive;

    @Override public void onEnterAnimationComplete() { super.onEnterAnimationComplete(); if (spit) spitNow.run(); }

    private boolean tick;
    private final Runnable tickNow = () -> { if (tick) clockBack(); };

    /** A finger is quicker than the show: the planet or the clock comes back at once, and the touch counts. */
    private void hurry() {
        if (!resumed) return;
        if (spit) { ui.removeCallbacks(spitNow); spitNow.run(); }
        if (tick) { ui.removeCallbacks(tickNow); clockBack(); }
    }

    private final Runnable spitNow = () -> { if (spit) { spit = false; this.comeBack(); } };

    /** Pausing isn't the end: the hole is still on the screen while the app opens over it, so it keeps moving. */
    @Override protected void onPause() {
        super.onPause();
        resumed = false;
        Shade.bareTop();
        Shade.ink(false);
        if (leaving) left = true;
        if (spit) { spit = false; ui.removeCallbacks(spitNow); comeBack(); }
        letGo();
    }

    /** Out of sight: get Home ready for the way back, then do nothing at all. */
    private final Runnable tidy = () -> { if (!resumed) Style.tidy(); };

    @Override protected void onStop() {
        super.onStop(); ui.removeCallbacks(tidy); ui.postDelayed(tidy, 5000);
        unregisterReceiver(news);
        try { widgets.stopListening(); } catch (RuntimeException e) { /* the same */ }
        for (Fall f : new ArrayList<>(falls)) if (f.done != null && f.back) f.done.run();
        falls.clear();
        waves.clear();
        open = openTo = openV = page = pageTo = pageV = 0;
        pulse = len = lv = zv = 0;
        ringA = 1;
        z = away == null && !clockAway ? geo.homeZ : 520;
        fx.dive = fx.comet = fx.boot = -1;
        statsOn = false;
        neb = 0;
        if (landed != null) { landed = null; notes(); }
        leaving = false;
        step(0);
        visible = false;
        sky.onPause();
    }

    /** The galaxy rests while the notification panel or anything else covers Home. */
    @Override public void onWindowFocusChanged(boolean on) {
        super.onWindowFocusChanged(on);
        ui.removeCallbacks(drift);
        PowerManager pm = getSystemService(PowerManager.class);
        moving = on && (pm == null || !pm.isPowerSaveMode()) && Style.prefs(this).getBoolean("drift", true);
        if (moving) ui.postDelayed(drift, 50);
        if (on && booting) { booting = false; fx.boot = 0; ringA = 0; poke(true); }
        else if (on && fx.boot < 0 && !clockAway) ui.postDelayed(sweep, away != null || SystemClock.uptimeMillis() - Home.homeAt < 700 ? 800 : 0);
    }

    /** Never while an app is still on its way out: the light in the digits redraws them all, and the phone has enough to do then. */
    private final Runnable sweep = () -> { if (resumed && fx.boot < 0 && !clockAway) { clock.sweep(); poke(true); } };

    @Override protected void onDestroy() { super.onDestroy(); if (live == this) live = null; list.close(); ui.removeCallbacksAndMessages(null); }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); Home.homeAt = SystemClock.uptimeMillis(); menu(null, null, 0, 0); if (!sheet.setup) customize(false); tip(null); stats(false); if (away == null) drawer(false); shown(i); }

    /** Sent here by the Black Hole app to change something. */
    private void shown(Intent i) { String s = i == null ? null : i.getStringExtra("show"); if (s == null) return; i.removeExtra("show"); ui.postDelayed(() -> { if (Flavor.FULL && s.equals("setup")) steps(); else if (s.equals("hello")) hello(); else customize(true); }, 420); }

    @Override public void onBackPressed() { if (menu.getVisibility() == View.VISIBLE) menu(null, null, 0, 0); else if (sheetOn) customize(false); else if (tip != null) tip(null); else if (statsOn) stats(false); else drawer(false); }

    private void clock(boolean fall) {
        Date d = new Date();
        tellCards();
        boolean full = DateFormat.is24HourFormat(this);
        java.util.Calendar c = java.util.Calendar.getInstance();
        int h = c.get(java.util.Calendar.HOUR_OF_DAY);
        if (!full) h = h % 12 == 0 ? 12 : h % 12;
        boolean go = fall && resumed && !still && !leaving && away == null && !statsOn && !clockAway && fx.dive < 0 && fx.boot < 0 && open < .05f && falls.isEmpty();
        if (clock.set(String.format(Locale.US, full ? "%02d:%02d" : "%d:%02d", h, c.get(java.util.Calendar.MINUTE)), DateFormat.format(day(true), d).toString(), go)) { Tones.whoosh(this, .95f); poke(true); }
    }

    /** The digits are swallowed, and the clock app opens out of the hole. */
    private void openClock() {
        if (away != null || clockAway || clock.moving()) return;
        if (still) { startClock(null); return; }
        clockAway = true;
        left = false;
        clock.swallow();
        Tones.whoosh(this, .42f);
        ui.postDelayed(() -> {
            if (!clockAway) return;
            leaving = true;
            pulse = 1.5f; lv = 9;
            int s = Math.round(60 * U);
            if (!startClock(grow())) clockBack();
            else ui.postDelayed(() -> { if (clockAway && resumed && !left) clockBack(); }, 4000);
        }, Style.ms(676));
        poke(true);
    }

    private void clockBack() { tick = false; if (!clockAway) return; clockAway = leaving = left = false; if (z < 1400) z = Math.min(z, 520); clock.back(still); poke(true); }

    private boolean startClock(Bundle how) { try { startActivity(new Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), how); return true; } catch (RuntimeException e) { /* some clocks don't listen to this */ }
        try { android.content.pm.ResolveInfo r = getPackageManager().resolveActivity(new Intent(AlarmClock.ACTION_SHOW_ALARMS), 0); Intent go = r == null ? null : getPackageManager().getLaunchIntentForPackage(r.activityInfo.packageName); if (go != null) { startActivity(go, how); return true; } } catch (RuntimeException e) { /* no clock app */ }
        return false;
    }

    /* ===== Stats, the other universe and new messages ===== */

    private void stats(boolean on) {
        if (on == statsOn || on && (away != null || clockAway || fx.dive >= 0 || fx.boot >= 0)) return;
        statsOn = on;
        if (on) { stats.read(this, chargeTo, heat); pulse = 1; root.announceForAccessibility(stats.getContentDescription()); } else clock.sweep();
        poke(true);
    }

    /** Through the hole and out into the other universe, which has its own ring of apps. */
    private void through() {
        if (away != null || clockAway || fx.dive >= 0 || fx.boot >= 0 || statsOn || openTo > 0 || clock.moving() || !falls.isEmpty()) return;
        if (still) { arrive(); return; }
        fx.dive = 0;
        fx.blue = Style.uni == 1;
        Tones.rumble(this, 1.6f);
        buzz(HapticFeedbackConstants.KEYBOARD_TAP);
        poke(true);
    }

    private void arrive() {
        fx.dive = -1;
        Style.set(this, "uni", 1 - Style.uni);
        orbit = orbits[Style.uni];
        orbit.update();
        redress();
        z = still ? geo.homeZ : 6; zv = 0;
        neb = peek; peek = .5f; pulse = 1.6f;
        root.announceForAccessibility(Style.uni == 1 ? "The other universe" : "Back in the first universe");
    }

    /** Counts what is new for each app: a moon for each, and the line under the clock. */
    void notes() {
        tellCards();
        if (landed != null) return;
        moons.clear();
        int n = 0;
        for (android.service.notification.StatusBarNotification s : Notes.list()) if (s.isClearable()) { n++; moons.merge(s.getPackageName(), 1, Integer::sum); }
        boolean know = Notes.live != null;
        sub.setText(!know ? "" : n == 0 ? "All quiet" : n == 1 ? "1 notification" : n + " notifications");
        poke(false);
    }

    /** A new message comes in as a comet and lands on its app. False when Home isn't in sight. */
    boolean comet(String pkg) {
        if (!resumed || still || Shade.covering() || open > .1f || away != null || clockAway || statsOn || fx.dive >= 0 || fx.boot >= 0 || landed != null || !hasWindowFocus()) return false;
        Orbit.Slot to = null;
        for (Orbit.Slot s : orbit.slots) { App a = app(s); if (a != null && a.name.getPackageName().equals(pkg)) to = s; }
        final Orbit.Slot t = to;
        fx.comet = 0;
        cometTo = t;
        landed = () -> { landed = null; pulse = 1; wave(t == null ? 44 : t.x, t == null ? 26 : t.y, .8f); notes(); };
        poke(true);
        return true;
    }

    private Orbit.Slot cometTo;

    /* ===== Apps ===== */

    @Override public void apps(List<App> all, List<String> first) {
        this.all = all;
        firsts = first;
        apps.clear();
        List<String> keys = new ArrayList<>();
        for (App a : all) { apps.put(a.key, a); keys.add(a.key); }
        /* The second ring starts where the first one ends, so both together show twelve apps at once. */
        orbits[0].sync(keys, first);
        List<String> rest = new ArrayList<>(orbits[0].loop);
        java.util.Collections.rotate(rest, -Math.min(Orbit.N, rest.size() / 2));
        orbits[1].sync(keys, rest);
        store();
        for (Parts.Cell c : cells) root.removeView(c);
        cells.clear();
        boolean big = getResources().getConfiguration().fontScale > 1.05f;
        TextPaint t = new TextPaint(Style.TEXT);
        t.setTypeface(big ? Style.firm : Style.wide);
        if (big) t.setTextSize(15.5f * U);
        else {
            /* One size for all names, as large as the longest one allows, and never under 12. */
            t.setTextSize(100);
            float widest = 0;
            int letters = 1;
            for (App a : all) { String n = a.work ? a.plain : a.label; float w = t.measureText(n) / 100; if (w > widest) { widest = w; letters = n.length(); } }
            float z = Geo.clamp(80 / Math.max(.1f, widest), 12, 14);
            t.setTextSize(z * U);
            t.setLetterSpacing(Geo.clamp((81 / z - widest) / letters, -.061f, 0));
        }
        t.setColor(0xffffffff);
        t.setTextAlign(Paint.Align.CENTER);
        int size = Math.round(84 * U), under = root.indexOfChild(bin);
        App key = list.key(all);
        hasWork = false;
        for (App a : all) hasWork |= a.work;
        if (!hasWork) atWork = false;
        sides(hasWork);
        /* The drawer also shows the key that pauses work. The ring never does. */
        List<App> every = new ArrayList<>(all);
        if (key != null) { if (key.key.equals("!on")) every.add(0, key); else every.add(key); }
        for (int i = 0; i < every.size(); i++) {
            App a = every.get(i);
            Parts.Cell c = new Parts.Cell(this, a, i, t, U);
            c.setOnClickListener(v -> tapCell(c));
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(size, Math.round(98 * U));
            root.addView(c, under + i, p);
            c.setVisibility(View.INVISIBLE);
            cells.add(c);
            int place = i % geo.per;
            if (a.planet != null && a.place == place) { if (!a.look.ring && a.user == null) planets.put(a.name.getPackageName(), a.planet); continue; }
            a.place = place;
            if (Sky.lost) { normal(a); continue; }
            list.work.execute(() -> {
                Bitmap b = list.saved(a, place, size);
                ui.post(() -> { if (b != null) show(a, place, b); else sky.bake(a, place, size, n -> { show(a, place, n); list.save(a, place, size, n); }); });
            });
        }
        seek();
    }

    /* ===== Finding an app by name ===== */

    private android.widget.EditText find;
    private Panel.Icon findX;
    private String sought = "";

    /** The drawer shows the phone's own apps, or the work apps once the briefcase is tapped. */
    private boolean hasWork, atWork;
    private Panel.Icon job;

    /** Makes room for the briefcase next to the search bar. */
    private void sides(boolean room) {
        int w = Math.round((room ? 254 : 304) * U);
        if (find.getLayoutParams().width != w) { find.getLayoutParams().width = w; find.requestLayout(); }
        findX.setTranslationX(room ? -50 * U : 0);
        job.setContentDescription(atWork ? "Show personal apps" : "Show work apps");
        GradientDrawable g = pill(21);
        if (atWork) g.setColor(Style.accent);
        job.setBackground(g);
        job.tint(atWork ? 0xff101014 : Style.muted);
    }

    private void finder() {
        job = put(new Panel.Icon(this, R.drawable.i_work, 20), 290, 41 + geo.pad, 42, 42);
        job.setAlpha(0);
        job.setOnClickListener(v -> { atWork = !atWork; buzz(HapticFeedbackConstants.CLOCK_TICK); page = pageTo = pageV = 0; if (!sought.isEmpty()) find.setText(""); quiet(); sides(true); seek(); });
        find = put(new android.widget.EditText(this), 28, 41 + geo.pad, 304, 42);
        find.setHint("Search apps");
        find.setTypeface(Style.plain);
        find.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, 15 * U * Math.min(1.2f, getResources().getConfiguration().fontScale));
        find.setTextColor(-1);
        find.setHintTextColor(Style.muted);
        find.setSingleLine();
        find.setGravity(android.view.Gravity.CENTER_VERTICAL);
        find.setPadding(Math.round(44 * U), 0, Math.round(46 * U), 0);
        find.setBackground(pill(21));
        find.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_FILTER);
        find.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        /* Until it is tapped it takes no focus, or the keyboard would come up by itself. */
        find.setFocusableInTouchMode(false);
        find.setAlpha(0);
        find.setOnClickListener(v -> {
            if (find.isFocused()) return;
            find.setFocusableInTouchMode(true);
            find.requestFocus();
            getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(find, 0);
        });
        find.setOnEditorActionListener((v, id, k) -> {
            if (k != null && k.getAction() != android.view.KeyEvent.ACTION_DOWN) return true;
            if (!sought.isEmpty()) for (Parts.Cell c : cells) if (c.index == 0) { quiet(); tapCell(c); return true; }
            quiet();
            return true;
        });
        find.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence t, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence t, int a, int b, int c) { }
            @Override public void afterTextChanged(android.text.Editable t) { String q = bare(t.toString()); if (!q.equals(sought)) { sought = q; page = pageTo = pageV = 0; seek(); } }
        });
        Panel.Icon glass = put(new Panel.Icon(this, R.drawable.i_search, 18), 32, 42 + geo.pad, 40, 40);
        glass.tint(Style.muted);
        glass.setAlpha(0);
        glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        findGlass = glass;
        findX = put(new Panel.Icon(this, R.drawable.i_plus, 18), 288, 40 + geo.pad, 44, 44);
        findX.setRotation(45);
        findX.tint(Style.muted);
        findX.setAlpha(0);
        findX.setContentDescription("Clear search");
        findX.setOnClickListener(v -> find.setText(""));
    }

    private Panel.Icon findGlass;

    /** Small letters without accents, so "cafe" finds "Café". */
    private static String bare(String t) { return java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD).replaceAll("\\p{InCombiningDiacriticalMarks}+", "").toLowerCase(java.util.Locale.ROOT).trim(); }

    /** How well a name fits: 0 starts with it, 1 a later word does, 2 it is somewhere inside, 3 the first letters of the words, -1 not at all. */
    static int fits(String name, String q) {
        String n = bare(name);
        if (n.startsWith(q)) return 0;
        String[] w = n.split("[^\\p{L}\\p{M}\\p{N}]+");
        StringBuilder first = new StringBuilder();
        for (String x : w) { if (x.startsWith(q)) return 1; if (!x.isEmpty()) first.append(x.charAt(0)); }
        return n.contains(q) || n.replace(" ", "").contains(q.replace(" ", "")) ? 2 : q.length() > 1 && first.toString().startsWith(q) ? 3 : -1;
    }

    /** Gives every app its place: the best fits first, the rest out of the way. */
    private void seek() {
        int n = 0;
        if (sought.isEmpty()) for (Parts.Cell c : cells) c.index = c.app.work == atWork && c.app.key.charAt(0) != '!' || atWork && c.app.key.charAt(0) == '!' ? n++ : -1;
        else {
            int[] fit = new int[cells.size()];
            for (int i = 0; i < fit.length; i++) { App a = cells.get(i).app; fit[i] = a.key.charAt(0) == '!' ? -1 : fits(a.work ? a.plain : a.label, sought); if (fit[i] < 0 && a.work) fit[i] = fits(a.label, sought); cells.get(i).index = -1; }
            for (int k = 0; k < 4; k++) for (int i = 0; i < fit.length; i++) if (fit[i] == k) cells.get(i).index = n++;
        }
        hint.setText(n == 0 && !sought.isEmpty() ? "No app with that name" : "");
        pages = Math.max(1, (n + geo.per - 1) / geo.per);
        dots.count = pages;
        dots.invalidate();
        pageTo = Math.min(pageTo, pages - 1);
        cellsOpen = -1;
        placeCells();
        poke(true);
    }

    /** Puts the keyboard away. */
    private void quiet() {
        if (find == null || !find.isFocused()) return;
        getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(find.getWindowToken(), 0);
        find.setFocusableInTouchMode(false);
        find.clearFocus();
    }

    private void show(App a, int place, Bitmap b) {
        if (a.place != place) return;
        a.planet = b;
        String p = a.name.getPackageName();
        if (a.look == null || !a.look.ring || Sky.lost) planets.put(p, b);
        else { if (!planets.containsKey(p)) planets.put(p, b); sky.bake(a, place, b.getWidth(), true, n -> { planets.put(p, n); for (Card c : shown) c.invalidate(); }); }
        for (Card c : shown) c.invalidate();
        for (Parts.Cell c : cells) if (c.app == a) c.invalidate();
    }

    /* ===== A phone that can't draw the hole ===== */

    private Simple simple;

    /** Without this Home would be a black screen with no apps on the ring. */
    private void lost() {
        if (simple != null || isDestroyed()) return;
        simple = new Simple();
        root.addView(simple, root.indexOfChild(sky) + 1, new FrameLayout.LayoutParams(-1, -1));
        Toast.makeText(this, "This phone can't draw the moving hole, so you get a simple one.", Toast.LENGTH_LONG).show();
        Style.load(this);
        if (dressed != Style.version) redress();
        for (App a : all) normal(a);
        poke(true);
    }

    private void normal(App a) { int size = Math.round(84 * U); list.work.execute(() -> { Bitmap b = list.normal(a, size); ui.post(() -> show(a, a.place, b)); }); }

    /** The hole as a still picture, with the apps' normal icons on the ring. */
    private final class Simple extends View {
        private final android.graphics.drawable.Drawable hole = getResources().getDrawable(R.drawable.hole, null).mutate();
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF at = new android.graphics.RectF();

        Simple() { super(Home.this); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }

        private void app(Canvas c, App a, float x, float y, float r, float alpha) {
            if (a == null || a.planet == null || alpha <= 0) return;
            p.setAlpha(Math.round(255 * Math.min(1, alpha)));
            at.set((x - 2 * r) * U, (y - 2 * r) * U, (x + 2 * r) * U, (y + 2 * r) * U);
            c.drawBitmap(a.planet, null, at, p);
        }

        @Override protected void onDraw(Canvas c) {
            float r = 120 * Math.min(3, Geo.ringScale(z)) * U, x = 180 * U, y = geo.ch * U;
            hole.setBounds(Math.round(x - r), Math.round(y - r), Math.round(x + r), Math.round(y + r));
            hole.draw(c);
            for (Orbit.Slot s : orbit.slots) if (!s.hidden && !s.gap) app(c, Home.this.app(s), s.x, s.y, s.r, ringB * (1 - .5f * s.aim));
            for (Fall f : falls) { float k = Geo.clamp(f.t / f.d, 0, 1), m = f.back ? (1 - k) * (1 - k) : k; app(c, f.app, f.x + (180 - f.x) * m, f.y + (geo.ch - f.y) * m, f.r * (1 - m), 1); }
            if (dragging) app(c, dragApp, Home.this.x, Home.this.y, 30, 1);
        }
    }

    private void store() { getPreferences(MODE_PRIVATE).edit().putString("orbit", orbits[0].save()).putString("orbit2", orbits[1].save()).apply(); }

    private App app(Orbit.Slot s) { return s == null || s.key == null ? null : apps.get(s.key); }

    private void tapSlot(Orbit.Slot s) {
        if (away != null || clockAway || fx.dive >= 0 || statsOn || app(s) == null) return;
        if (s.icon < .2f) { orbit.want = s; buzz(HapticFeedbackConstants.CLOCK_TICK); poke(true); return; }
        falls.removeIf(f -> f.back && f.slot == s);
        awaySlot = s;
        launch(app(s), s.x, s.y, s.r);
    }

    private void tapCell(Parts.Cell c) {
        if (away != null || clockAway) return;
        if (c.app.key.charAt(0) == '!') { buzz(HapticFeedbackConstants.KEYBOARD_TAP); if (!list.pause(c.app)) Toast.makeText(this, "Android didn't allow that", Toast.LENGTH_SHORT).show(); return; }
        awayCell = c;
        quiet();
        launch(c.app, geo.cellX(c.index % geo.per) , geo.cellY(c.index) - 11, 21);
    }

    private Bundle grow() { return ActivityOptions.makeCustomAnimation(this, Style.at(R.anim.grow, R.anim.grow_n, R.anim.grow_c), Style.at(R.anim.hold, R.anim.hold_n, R.anim.hold_c)).toBundle(); }

    /** The app is pulled into the hole, and it opens from there while it falls. */
    private void launch(App a, float fx, float fy, float r) {
        away = a;
        left = false;
        leaving = false;
        if (awaySlot != null) awaySlot.hidden = true;
        if (awayCell != null) awayCell.setVisibility(View.INVISIBLE);
        buzz(HapticFeedbackConstants.KEYBOARD_TAP);
        Tones.whoosh(this, .42f);
        Fall f = new Fall();
        f.app = a; f.x = fx; f.y = fy; f.r = r; f.d = still ? .01f : .42f;
        f.done = () -> { pulse = 1.5f; lv = 9; wave(180, geo.ch, 1); };
        falls.add(f);
        ui.postDelayed(() -> {
            if (away != a) return;
            leaving = true;
            int s = Math.round(60 * U), cx = Math.round(180 * U), cy = Math.round(geo.ch * U);
            /* The design: from nine tenths of its size, round the hole, while it fades in. */
            Bundle how = grow();
            if (!list.open(a, new Rect(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2), how)) { Toast.makeText(this, a.label + " can't be opened", Toast.LENGTH_SHORT).show(); comeBack(); return; }
            /* If nothing covered us, the app never really opened: give the planet back. */
            ui.postDelayed(() -> { if (away == a && resumed && !left) comeBack(); }, 4000);
        }, still ? 0 : Style.ms(442));
        poke(true);
    }

    /** Back on Home: the hole spits the planet out again. */
    private void comeBack() {
        App a = away;
        Orbit.Slot s = awaySlot;
        Parts.Cell c = awayCell;
        away = null; awaySlot = null; awayCell = null; leaving = left = false;
        if (arrive == 0 && z < 1400) z = Math.min(z, 520);
        if (a == null) return;
        Tones.pop(this);
        /* The drawer may be shut already, so its planets are placed afresh: this one only shows if the drawer is open. */
        if (c != null) cellsOpen = -1;
        if (openTo > 0) { open = openTo = openV = 0; page = pageTo = pageV = 0; }
        placeCells();
        Fall f = new Fall();
        f.app = a; f.back = true; f.t = -.08f; f.d = still ? .01f : .36f;
        if (s != null && a.key.equals(s.key)) { f.slot = s; f.r = s.r; f.x = s.x; f.y = s.y; f.done = () -> s.hidden = false; }
        else { if (s != null) s.hidden = false; f.x = 180; f.y = geo.galaxyY; f.r = 12; }
        falls.add(f);
        poke(true);
    }

    /* ===== Every frame ===== */

    private void poke(boolean busy) {
        if (busy) wake = SystemClock.uptimeMillis();
        if (!ticking && visible) { ticking = true; last = 0; Choreographer.getInstance().postFrameCallback(this); }
    }

    private void wave(float wx, float wy, float a) { if (still) return; waves.add(new float[]{wx, wy, 0, a}); if (waves.size() > 3) waves.remove(0); }

    @Override public void doFrame(long now) {
        if (!visible) { ticking = false; return; }
        float dt = last == 0 ? .016f : Geo.clamp((now - last) / 1e9f, 0, .05f) * Style.pace;
        /* Charging and left alone: half the frames look the same and keep the phone cool. */
        if (plugged && last != 0 && now - last < 25000000L && SystemClock.uptimeMillis() - wake > 6000 && resumed) { Choreographer.getInstance().postFrameCallback(this); return; }
        last = now;
        if (step(dt)) Choreographer.getInstance().postFrameCallback(this);
        else { ticking = false; describe(); }
    }

    /** Moves everything on by dt seconds and draws it. False when nothing moves any more. */
    private boolean step(float dt) {
        float off = 0;
        int hit = clock.step(dt);
        if (hit > 0) { pulse = 1.1f; lv = 5; wave(180, geo.cy, 1.1f); }
        if (clock.moving() || clock.lit()) off = 9;
        if (fx.boot >= 0) {
            float b = fx.boot;
            fx.boot += dt;
            if (b < .7f && fx.boot >= .7f) { fx.bang(); pulse = 2.6f; neb = 1.1f; Tones.rumble(this, 1.2f); }
            if (fx.boot > 2.1f) { fx.boot = -1; clock.sweep(); }
        }
        if (fx.comet >= 0) { fx.comet += dt / .85f; fx.cx = cometTo == null ? 44 : cometTo.x; fx.cy = cometTo == null ? 26 : cometTo.y; if (fx.comet >= 1) { fx.comet = -1; if (landed != null) landed.run(); } }
        if (fx.step(dt)) off = 9;
        if (!slow) { drawn++; if (dt > .025f) late++; }
        boolean busy = !falls.isEmpty() || down || off > 0 || plugged || SystemClock.uptimeMillis() - wake < 2500;
        energy += ((busy && !still ? 1 : 0) - energy) * Math.min(1, dt * (busy ? 6 : 1.3f));
        /* the drawer and its pages */
        if (!pulling) {
            if (still) { open = openTo; openV = 0; }
            else if (Math.abs(openTo - open) > .001f || Math.abs(openV) > .01f) { for (int i = 0; i < 4; i++) { float d = dt / 4; openV += ((openTo - open) * 210 - openV * 27) * d; open += openV * d; } off = 9; }
            else { open = openTo; openV = 0; }
            /* Closed: the next time it starts at the first page again, however it is opened. */
            if (openTo == 0 && open < .02f) { page = pageTo = pageV = 0; if (!sought.isEmpty()) find.setText(""); if (atWork) { atWork = false; sides(hasWork); seek(); } }
        } else off = 9;
        if (!paging) {
            if (still) { page = pageTo; pageV = 0; }
            else if (Math.abs(pageTo - page) > .0006f || Math.abs(pageV) > .004f) { for (int i = 0; i < 4; i++) { float d = dt / 4; pageV += ((pageTo - page) * 190 - pageV * 23) * d; page += pageV * d; } off = 9; }
            else { page = pageTo; pageV = 0; }
        } else off = 9;
        if (openTo == 0) quiet();
        float up = dragging || leaving && openTo > 0 ? 1 : 0;
        if (Math.abs(up - lifted) > .004f) { lifted += (up - lifted) * (still ? 1 : Math.min(1, dt * 11)); cellsOpen = -1; off = 9; } else if (lifted != up) { lifted = up; cellsOpen = -1; }
        placeCells();
        /* the hole. The drawer has no room for it: it goes far away, and comes back when an app is picked up for the ring or falls in. */
        float list = Geo.smooth(open) * (1 - lifted);
        boolean gone = leaving && falls.isEmpty();
        float want = gone ? 4600 : statsOn ? 430 : geo.homeZ + (2 - geo.homeZ) * list;
        if (fx.boot >= 0 && fx.boot < .7f) { z = 2; zv = 0; want = 2; }
        else if (fx.dive >= 0) { fx.dive += dt / 1.25f; z = (float) (geo.homeZ * Math.pow(4590 / geo.homeZ, Geo.smooth(fx.dive))); zv = 0; want = z; off = 9; if (fx.dive >= 1) { arrive(); want = geo.homeZ; } }
        else if (arrive > 0) { zv = 0; off = 9; }
        else if (gone || still || z > 700) { z += (want - z) * (still ? 1 : 1 - (float) Math.exp(-dt * (gone ? 5.5f : 7))); zv = 0; }
        else for (int i = 0; i < 4; i++) { float d = dt / 4; zv += ((want - z) * 150 - zv * 20) * d; z += zv * d; }
        if (z < 2) { z = 2; zv = 0; }
        off += Math.abs(want - z) + Math.abs(zv) * .05f;
        boolean falling = false;
        for (Fall f : falls) if (!f.back && f.t > 0) falling = true;
        float pull = falling ? -.42f : down && pickHole && !moved ? -.24f : clock.pulls() ? -.12f : 0;
        for (int i = 0; i < 6; i++) { float d = dt / 6; lv += ((pull - len) * 150 - lv * 9) * d; len += lv * d; }
        if (still) len = lv = 0;
        off += Math.abs(pull - len) * 40 + Math.abs(lv);
        pulse *= Math.exp(-dt * 3.2);
        charge += (chargeTo - charge) * Math.min(1, dt * 8);
        off += pulse * 9 + Math.abs(chargeTo - charge) * 300;
        /* Only what you do gets faster. The slow drift keeps its own time. */
        float real = slow ? dt : dt / Style.pace;
        float turn = real * Math.max(energy, moving && !still ? .3f : 0) * (.55f + pulse * 2.2f + (plugged ? .5f : 0));
        moon = (moon + turn * 1.3f) % Geo.TAU;
        time = (time + turn) % (10 * (float) Math.PI);
        spin = (spin + turn * .16f) % Geo.TAU;
        boolean bare = gone || statsOn || fx.dive >= 0 || fx.boot >= 0 || booting;
        float ra = bare ? 0 : 1, sa = statsOn ? 1 : 0;
        ringA += (ra - ringA) * (still ? 1 : Math.min(1, dt * (leaving ? 14 : bare ? 11 : 6)));
        sA += (sa - sA) * (still ? 1 : Math.min(1, dt * (statsOn ? 4 : 16)));
        if (Math.abs(sa - sA) < .002f) sA = sa; else off = 9;
        stats.show(sA);
        float pk = fx.dive >= 0 ? 1.15f : gone ? 0 : .5f;
        peek += (pk - peek) * (still ? 1 : Math.min(1, dt * (leaving ? 12 : 4)));
        off += Math.abs(pk - peek) * 50;
        neb *= Math.exp(-dt * 1.5);
        if (neb < .006f) neb = 0; else off = 9;
        off += Math.abs(ra - ringA) * 20;
        /* the ring of apps */
        boolean free = moving && !still && resumed && open < .01f && !sheetOn && !statsOn && fx.dive < 0 && tip == null && away == null && falls.isEmpty() && menu.getVisibility() != View.VISIBLE && !turning && !dragging && !down && orbit.want == null && SystemClock.uptimeMillis() - touched > 2500 && !reader.isTouchExplorationEnabled();
        sail = free ? sail + (1 - sail) * Math.min(1, dt * .8f) : 0;
        if (free) orbit.sail(real * sail);
        else if (!turning && !dragging && !down && (snap || orbit.want != null || still)) { if (orbit.settle(dt, still)) off += 9; else snap = false; }
        orbit.update();
        Scene s = sky.next();
        s.time = time;
        s.charge = charge;
        s.glow = (1 + pulse * .7f + (plugged ? .2f : 0)) * (.45f + .55f * Math.min(1, charge * 2));
        s.x = 180;
        s.z = z * (1 + .07f * pulse);
        s.y = geo.ch + z * .055f;
        s.len = len;
        if (Math.abs(ra - ringA) < .02f) ringA = ra;
        ringB = ringA * (1 - Geo.clamp(list * 1.6f, 0, 1));
        s.ring = ringB;
        s.ringOn = onRing ? 1 : 0;
        s.angle = orbit.angle;
        s.sky = fx.boot >= 0 && fx.boot < .6f ? 0 : Geo.clamp(1.4f - z / 1000, 0, 1);
        s.peek = peek;
        s.calm = (fx.dive >= 0 ? 1 : 1 - Geo.smooth(open)) * (1 - sA);
        s.dark = Style.ink && s.calm > .5f;
        ink(Style.pale && s.calm > .5f);
        Shade.ink(inked && resumed && !sheetOn);
        s.neb = neb;
        s.thru = fx.dive >= 0 ? Geo.smooth((fx.dive - .5f) / .28f) : 0;
        s.veil = fx.dive >= 0 ? 1 - Style.uni : Style.uni;
        if (swirl.step(dt, plugged && !bare, 1, s, still)) off = 9;
        java.util.Arrays.fill(s.waves, 0);
        for (int i = waves.size() - 1; i >= 0; i--) { float[] w = waves.get(i); w[2] += dt; if (w[2] > 1.6f) { waves.remove(i); continue; } System.arraycopy(w, 0, s.waves, i * 4, 4); off = 9; }
        float ss = Geo.ringScale(z), kk = Geo.bend(z, len);
        Orbit.Slot front = orbit.front();
        for (Orbit.Slot b : orbit.slots) {
            App a = app(b);
            float ang = orbit.angle + b.off, sn = (float) Math.sin(ang);
            geo.ring(ang, 1, ss, kk, at);
            float size = at[2];
            Geo.ripple(s.waves, at);
            float aimTo = b == aim ? 1 : 0;
            b.aim += (aimTo - b.aim) * (still ? 1 : Math.min(1, dt * 12));
            b.grow += (1 - b.grow) * (still ? 1 : Math.min(1, dt * 4));
            float pr = down && pickSlot == b && !turning && !dragging ? .86f : 1;
            for (int i = 0; i < 4; i++) { float d = dt / 4; b.pv += ((pr - b.press) * 520 - b.pv * 20) * d; b.press += b.pv * d; }
            if (still) b.press = pr;
            off += Math.abs(aimTo - b.aim) * 20 + Math.abs(1 - b.grow) * 20 + Math.abs(pr - b.press) * 30 + Math.abs(b.pv) * .2f;
            b.x = at[0];
            b.y = at[1];
            b.r = 22 * size * (1 + .24f * (float) Math.pow(Math.max(0, Math.cos(Geo.wrap(ang - Geo.AF))), 18)) * (.35f + .65f * b.grow) * (.45f + .55f * Math.min(1, ss)) * (float) Math.max(1, Math.pow(ss, .6)) * b.press * (1 - .4f * b.aim);
            if (a == null || b.hidden || b.gap || ringB < .01f) continue;
            Scene.Ball o = ball(s, a, b.x, b.y, b.r, sn);
            o.alpha = ringB * (1 - .5f * b.aim);
            o.dim = (.58f + .42f * (sn + 1) / 2) * b.shade;
            o.icon = b.icon;
            o.turn = spin + orbit.angle * 1.6f;
            Integer m = moons.get(a.name.getPackageName());
            if (m != null) { o.moons = m; o.moon = moon + a.label.length(); if (energy > .5f) off = Math.max(off, .1f); }
        }
        if (dragging) ball(s, dragApp, x, y, 30, 9).turn = spin + orbit.angle * 1.6f;
        for (int i = falls.size() - 1; i >= 0; i--) {
            Fall f = falls.get(i);
            f.t += dt;
            if (f.slot != null) { f.x = f.slot.x; f.y = f.slot.y; f.r = f.slot.r; }
            float p = Geo.clamp(f.t / f.d, 0, 1), m = f.back ? (1 - p) * (1 - p) : p;
            geo.spiral(f.x, f.y, m, at);
            float e = at[3], st = 1 + 1.7f * e * (1 - e * .35f), w = (float) Math.pow(1 - e, .6);
            if (f.t >= 0 || !f.back) {
                Scene.Ball o = ball(s, f.app, at[0], at[1], f.r * w, 8.5f);
                o.alpha = m > .93f ? (1 - m) * 14 : 1;
                o.tilt = at[2];
                o.sx = st;
                o.sy = 1 / st;
                o.turn = spin + orbit.angle * 1.6f + e * 3;
                if (!f.back && m > .05f) { Scene.Tail q = s.tail(); q.x = f.x; q.y = f.y; q.m = m; }
            }
            if (p >= 1) { falls.remove(i); if (f.done != null) f.done.run(); }
            off = 9;
        }
        if (!(leaving && left) || (every++ & 1) == 0) sky.send(); else sky.skip();
        if (simple != null) simple.invalidate();
        if (arrive > 0 && dt > 0 && --arrive == 0) { Shade.arrived(); if (clockAway) clockBack(); else comeBack(); }
        /* the words */
        float home = Geo.clamp(1 - open * 1.8f, 0, 1) * ringA;
        under += ((sheetOn || tip != null ? 0 : 1) - under) * (still ? 1 : Math.min(1, dt * 12));
        if (Math.abs((sheetOn || tip != null ? 0 : 1) - under) > .01f) off = 9;
        App fa = app(front);
        if (fa != null && !fa.label.contentEquals(name.getText())) { name.setText(fa.label); if (turning) buzz(HapticFeedbackConstants.CLOCK_TICK); }
        fade(name, fa == null || front.gap || front.hidden || dragging ? 0 : home * under * Geo.clamp(1 - Math.abs(Geo.wrap(front.d)) * 4.5f, 0, 1));
        dimmed += ((dragging && dragMine ? .16f : 1) - dimmed) * (still ? 1 : Math.min(1, dt * 12));
        if (Math.abs((dragging && dragMine ? .16f : 1) - dimmed) > .01f) off = 9;
        fade(clock, home * dimmed);
        if (widget != null) fade(widget, home * dimmed);
        for (Card c : shown) fade(c, home * dimmed);
        fade(galaxy, home * under);
        fade(appsName, home * under);
        fade(sub, sub.length() == 0 ? 0 : home * dimmed);
        float seen = dragging ? 0 : Geo.clamp(open * 2 - 1, 0, 1) * ringA;
        fade(hint, seen);
        fade(find, seen);
        fade(findGlass, seen);
        fade(findX, sought.isEmpty() ? 0 : seen);
        fade(job, hasWork ? seen : 0);
        if (open > .02f && energy > .02f) for (Parts.Cell c : cells) if (c.getVisibility() == View.VISIBLE) { Integer m = moons.get(c.app.name.getPackageName()); c.moons(m == null ? 0 : m, moon); }
        fade(dots, Geo.clamp(open * 2 - 1, 0, 1) * ringA);
        for (int i = 0; i < 2; i++) if (arrows[i].getVisibility() != View.GONE) fade(arrows[i], (pages < 2 ? 0 : i == 0 ? pageTo > 0 ? 1 : .25f : pageTo < pages - 1 ? 1 : .25f) * Geo.clamp(open * 2 - 1, 0, 1) * ringA);
        if (bar != null) { bar.clock(Math.max(sA, Geo.clamp(open * 2 - 1, 0, 1))); float ba = fx.dive >= 0 || fx.boot >= 0 || booting || dragging && dragMine ? 0 : 1, bw = bar.getAlpha() + (ba - bar.getAlpha()) * (still ? 1 : Math.min(1, dt * 10)); if (Math.abs(ba - bw) < .01f) bw = ba; else off = 9; bar.setAlpha(bw); }
        fade(bin, dragging && dragMine ? 1 : Math.max(0, bin.getAlpha() - dt * 7));
        if (bin.getAlpha() > 0 && !dragging) off = 9;
        bin.setTranslationY(-14 * U * (1 - bin.getAlpha()));
        float bs = onBin ? 1.08f : 1;
        if (Math.abs(bs - binTo) > .001f) { binTo = bs; bin.animate().scaleX(bs).scaleY(bs).setDuration(Style.ms(still ? 0 : 200)).start(); ((GradientDrawable) bin.getBackground()).setColor(onBin ? Style.accent : Style.up); bin.setTextColor(onBin ? Style.onAccent : 0xffffffff); }
        return energy > .01f || off > .3f;
    }

    private Scene.Ball ball(Scene s, App a, float bx, float by, float r, float depth) {
        Scene.Ball o = s.ball();
        o.app = a; o.x = bx; o.y = by; o.r = r; o.z = depth; o.alpha = 1; o.dim = 1; o.icon = 1; o.turn = 0; o.tilt = 0; o.sx = o.sy = 1; o.front = 0; o.moons = 0;
        return o;
    }

    private static void fade(View v, float a) { if (Math.abs(v.getAlpha() - a) > .003f || a == 0 && v.getAlpha() != 0) v.setAlpha(a); if (v.getTag() == null) { int s = a > 0 ? View.VISIBLE : View.INVISIBLE; if (v.getVisibility() != s) v.setVisibility(s); } }

    /** Puts the hidden buttons for screen readers where the planets are. */
    private void describe() {
        for (int i = 0; i < places.length; i++) {
            Orbit.Slot b = orbit.slots[i];
            App a = app(b);
            places[i].setTranslationX((b.x - 180) * U);
            places[i].setTranslationY((b.y - geo.cy) * U);
            places[i].setContentDescription(a == null ? null : a.label);
            places[i].setImportantForAccessibility(a != null && openTo == 0 ? View.IMPORTANT_FOR_ACCESSIBILITY_YES : View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
    }

    private int every;
    /** How far the ring has come back into the open drawer, to put an app on it. */
    private float lifted;
    /** How clearly the ring shows now: not at all in the open drawer. */
    private float ringB = 1;

    private float dimmed = 1, cellsOpen = -1, cellsPage = -1;

    /** Apps fly out of the galaxy to their places, and slide with the page. */
    private void placeCells() {
        if (!leaving && open == cellsOpen && page == cellsPage && !cells.isEmpty() && cells.get(0).getTag() != null) return;
        cellsOpen = open;
        cellsPage = page;
        for (Parts.Cell c : cells) {
            if (c.index < 0) { c.setTag(this); if (c.getVisibility() == View.VISIBLE) c.setVisibility(View.INVISIBLE); continue; }
            int n = c.index % geo.per;
            float cx = geo.cellX(n) + (c.index / geo.per - page) * 360, cy = geo.cellY(n) - 11, e = Geo.clamp(open * (1.14f + .07f * (geo.row.length - 1)) - (n >> 2) * .07f - (n % 4) * .04f, 0, 1), E = e * (2 - e);
            c.setTag(this);
            boolean on = e > 0 && cx > -45 && cx < 405 && c != awayCell;
            if ((c.getVisibility() == View.VISIBLE) != on) c.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
            if (!on) continue;
            float k = .3f + .7f * E, R = still ? 1 : .2f + .8f * E, X, Y;
            /* They wind out of the galaxy the way it turns. */
            double tw = still ? 0 : (1 - E) * (1 - E) * 1.9;
            float dx = (cx - 180) * R, dy = (cy - geo.galaxyY) * R;
            X = 180 + (float) (dx * Math.cos(tw) - dy * Math.sin(tw));
            Y = geo.galaxyY + (float) (dx * Math.sin(tw) + dy * Math.cos(tw));
            c.word(still ? 1 : Geo.clamp((e - .72f) / .24f, 0, 1));
            c.setPivotX(42 * U);
            c.setPivotY(42 * U);
            c.setTranslationX((X - 42) * U);
            c.setTranslationY((Y - 42) * U);
            c.setScaleX(k);
            c.setScaleY(k);
            c.setAlpha(e * (leaving ? ringA : 1) * (1 - (leaving ? .6f : dragging && c == pickCell ? 1 : .88f) * lifted));
        }
        if (dots.at != page) { dots.at = page; dots.invalidate(); }
    }

    private void drawer(boolean on) { if (!on && openTo > 0) clock.sweep(); openTo = on ? 1 : 0; if (on && open < .05f) page = pageTo = 0; poke(true); }

    /* ===== Fingers ===== */

    private void buzz(int k) { root.performHapticFeedback(k); }

    /** The front app was picked by the name under it. */
    private boolean byName;

    private void begin(float tx, float ty) {
        touched = SystemClock.uptimeMillis();
        x0 = x = tx; y0 = y = ty;
        vx = vy = 0;
        tLast = SystemClock.uptimeMillis();
        down = true;
        moved = turning = paging = pulling = held = false;
        pickSlot = null;
        byName = false;
        pickCell = null;
        pickGalaxy = pickHole = false;
        hurry();
        if (away != null || clockAway || fx.dive >= 0 || fx.boot >= 0) return;
        if (statsOn) { stats(false); held = true; return; }
        float best = 1e9f;
        if (open < .6f) for (Orbit.Slot b : orbit.slots) { float d = (float) Math.hypot(tx - b.x, ty - b.y), r = b.icon > .2f ? Math.max(42, b.r * 1.45f) : Math.max(28, b.r * 1.15f); if (app(b) != null && d < r && d - 6 * b.r < best) { best = d - 6 * b.r; pickSlot = b; } }
        if (pickSlot == null && open > .6f) for (Parts.Cell c : cells) { if (c.index < 0) continue; int n = c.index % geo.per; if (c.index / geo.per == Math.round(page) && Math.abs(tx - geo.cellX(n)) < 41 && Math.abs(ty - geo.cellY(n)) < 41) pickCell = c; }
        /* The name under the ring belongs to the app at the front. */
        if (pickSlot == null && open < .1f && !sheetOn && Math.abs(ty - geo.labelY) < 20 && Math.abs(tx - 180) < 90 && app(orbit.front()) != null && name.getAlpha() > .5f) { pickSlot = orbit.front(); byName = true; }
        if (open < .4f && Math.abs(tx - 180) < 58 && ty > geo.galaxyY - 28 && ty < geo.appsY + 16 && pickSlot == null) pickGalaxy = true;
        if (pickSlot == null && open < .1f && !sheetOn && Math.hypot(tx - 180, ty - (geo.ch + z * .055f)) < 66 * geo.hs) pickHole = true;
        geo.at(tx, ty, z, ring);
        ringLast = ring[0];
        if (pickSlot != null || pickCell != null || open < .1f && !pickGalaxy) ui.postDelayed(hold, pickHole ? 480 : 380);
        poke(true);
    }

    private void move(float tx, float ty) {
        long now = SystemClock.uptimeMillis();
        float dt = Math.max(1, now - tLast) / 1000f;
        vx = vx * .6f + .4f * (tx - x) / dt;
        vy = vy * .6f + .4f * (ty - y) / dt;
        tLast = now;
        x = tx; y = ty;
        poke(true);
        if (away != null || clockAway || statsOn || fx.dive >= 0 || fx.boot >= 0) return;
        if (dragging) { carry(); return; }
        float dx = tx - x0, dy = ty - y0;
        if (!moved) {
            if (Math.hypot(dx, dy) < 9) return;
            moved = true;
            ui.removeCallbacks(hold);
            geo.at(x0, y0, z, ring);
            /* A swipe up from the name means the drawer, not the ring. */
            if (byName && !held && dy < 0 && Math.abs(dy) > Math.abs(dx)) { pickSlot = null; pulling = true; base = open; return; }
            boolean on = pickSlot != null || Math.abs(ring[1] - 1) < .24f && open < .5f;
            if (held) { if (pickSlot == null && pickCell == null) return; menu(null, null, 0, 0); lift(); return; }
            if (on) { turning = snap = true; geo.at(tx, ty, z, ring); ringLast = ring[0]; orbit.want = null; orbit.speed = 0; }
            else if (open > .5f && Math.abs(dx) > Math.abs(dy)) { paging = true; base = page; quiet(); }
            else if (Math.abs(dy) > Math.abs(dx) && (openTo == 0 ? dy < 0 : dy > 0)) { pulling = true; base = open; }
            else if (openTo == 0 && dy > 0 && Math.abs(dy) > Math.abs(dx)) { if (Shade.live != null && Shade.live.begin(x0 < 180)) shading = true; else shade(x0 < 180); }
            pickCell = null;
            pickGalaxy = false;
        }
        if (shading && Shade.live != null) { Shade.live.drag(dy); return; }
        if (turning) {
            geo.at(tx, ty, z, ring);
            if (pickSlot != null && Math.abs(ring[1] - 1) > .34f && pickSlot.icon > .5f) { turning = false; orbit.speed = 0; lift(); return; }
            orbit.turn(Geo.wrap(ring[0] - ringLast), dt);
            ringLast = ring[0];
        }
        if (paging) { page = base - dx / 360; if (page < 0) page *= .35f; if (page > pages - 1) page = pages - 1 + (page - pages + 1) * .35f; pageV = 0; }
        if (pulling) { open = Geo.clamp(base - dy / 300, 0, 1); openV = 0; }
    }

    private void end(boolean cancel) {
        ui.removeCallbacks(hold);
        if (!down) return;
        down = false;
        if (SystemClock.uptimeMillis() - tLast > 80) vx = vy = 0;
        if (shading) { shading = false; if (Shade.live != null) Shade.live.end(vy, cancel); }
        else if (dragging) land(cancel);
        else if (paging) { int p = Math.round(page - Geo.clamp(vx / 900, -.6f, .6f)), b = Math.round(base); pageTo = Math.max(0, Math.min(pages - 1, Math.max(b - 1, Math.min(b + 1, p)))); pageV = -vx / 360; }
        else if (pulling) { boolean was = base > .5f, fast = Math.abs(vy) > 450; boolean to = fast ? vy < 0 : was ? open > .68f : open > .32f; openV = -vy / 300; openTo = to ? 1 : 0; if (to && !was) buzz(HapticFeedbackConstants.CLOCK_TICK); }
        else if (!turning && !moved && !held && !cancel && away == null) {
            if (sheetOn) customize(false);
            else if (pickSlot != null) tapSlot(pickSlot);
            else if (pickCell != null) tapCell(pickCell);
            else if (open > .6f && pages > 1 && arrows[0].getVisibility() != View.GONE && y0 > geo.pad + geo.vh - 54 && (x0 < 70 || x0 > 290)) { View a = arrows[x0 < 70 ? 0 : 1]; Ease.press(a, true, .95f); ui.postDelayed(() -> Ease.press(a, false, .95f), 90); a.performClick(); }
            else if (pickGalaxy) { buzz(HapticFeedbackConstants.KEYBOARD_TAP); drawer(true); }
            else if (open < .1f && y0 > geo.clockTop - 6 && y0 < geo.clockTop + 62) openClock();
            else if (open < .1f && pickHole) through();
            else if (open < .1f && sub.length() > 0 && Math.abs(x0 - 180) < 90 && Math.abs(y0 - 174 - geo.pad) < 24) sub.performClick();
            else if (open < .1f) wave(x0, y0, 1);
        }
        turning = paging = pulling = moved = false;
        poke(true);
    }

    private void letGo() { if (down) end(true); menu(null, null, 0, 0); }

    /** Holding an app without moving shows its choices. Moving after that picks it up. */
    private void holding() {
        if (!down || moved) return;
        if (pickHole) { held = true; buzz(HapticFeedbackConstants.LONG_PRESS); stats(true); return; }
        App a = pickSlot != null ? app(pickSlot) : pickCell != null ? pickCell.app : null;
        if (a != null && a.key.charAt(0) == '!') return;
        if (a == null) { if (open < .1f && !pickGalaxy && away == null) { held = true; buzz(HapticFeedbackConstants.LONG_PRESS); customize(true); } return; }
        held = true;
        buzz(HapticFeedbackConstants.LONG_PRESS);
        menu(a, pickSlot, pickSlot != null ? pickSlot.x : geo.cellX(pickCell.index % geo.per), pickSlot != null ? pickSlot.y : geo.cellY(pickCell.index));
    }

    private void menu(App a, Orbit.Slot s, float mx, float my) {
        if (a == null) { if (menu.getVisibility() == View.VISIBLE) menu.setVisibility(View.INVISIBLE); return; }
        menu.removeAllViews();
        boolean in = !orbit.gone.contains(a.key);
        int n = 0;
        if (in) { row("Take off the orbit", () -> takeOff(a)); n++; } else { row("Put on the orbit", () -> { orbit.insert(a.key, orbit.front()); store(); }); n++; }
        row("App info", () -> list.info(a)); n++;
        if (list.removable(a)) { row("Uninstall", () -> list.remove(this, a)); n++; }
        float h = n * 52, top = my - 62 - h > 40 + geo.pad ? my - 62 - h : my + 54;
        menu.setTranslationX(Geo.clamp(mx - 104, 12, 140) * U);
        menu.setTranslationY(Math.min(top, geo.real - h - 60) * U);
        menu.setVisibility(View.VISIBLE);
        menu.setAlpha(0);
        menu.setScaleX(.92f);
        menu.setScaleY(.92f);
        menu.animate().alpha(1).scaleX(1).scaleY(1).setDuration(Style.ms(still ? 0 : 130)).start();
    }

    private void row(String t, Runnable r) {
        TextView v = text(15, Style.plain, 0xffffffff);
        v.setText(t);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setPadding(Math.round(20 * U), 0, Math.round(12 * U), 0);
        v.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff), null, new android.graphics.drawable.ColorDrawable(-1)));
        v.setOnClickListener(q -> { menu(null, null, 0, 0); r.run(); poke(true); });
        menu.addView(v, new LinearLayout.LayoutParams(-1, Math.round(52 * U)));
    }

    private void takeOff(App a) {
        Orbit.Slot s = orbit.find(a.key);
        float fx = s == null ? 180 : s.x, fy = s == null ? 60 : s.y, r = s == null ? 21 : s.r;
        if (!orbit.take(a.key)) { Toast.makeText(this, "Keep at least six apps in orbit", Toast.LENGTH_SHORT).show(); return; }
        store();
        if (s != null) drop(a, fx, fy, r);
    }

    private void drop(App a, float fx, float fy, float r) {
        Fall f = new Fall();
        f.app = a; f.x = fx; f.y = fy; f.r = r; f.d = still ? .01f : .42f;
        f.done = () -> { pulse = .8f; lv = 4; wave(180, geo.cy, .8f); };
        falls.add(f);
        poke(true);
    }

    private void lift() {
        dragApp = pickSlot != null ? app(pickSlot) : pickCell != null ? pickCell.app : null;
        if (dragApp == null || dragApp.key.charAt(0) == '!') { dragApp = null; return; }
        quiet();
        dragMine = pickSlot != null;
        dragging = true;
        if (dragMine) pickSlot.gap = true; else pickCell.setAlpha(.3f);
        buzz(HapticFeedbackConstants.LONG_PRESS);
        carry();
    }

    private void carry() {
        geo.at(x, y, z, ring);
        onBin = dragMine && y < 104 + geo.pad && Math.abs(x - 180) < 120;
        onRing = !onBin && ring[1] < 1.3f;
        Orbit.Slot a = onRing ? orbit.near(ring[0]) : null;
        if (a != null && a != aim) buzz(HapticFeedbackConstants.CLOCK_TICK);
        aim = a;
    }

    private void land(boolean cancel) {
        dragging = false;
        Orbit.Slot to = aim;
        aim = null;
        App a = dragApp;
        if (dragMine) { pickSlot.gap = false; pickSlot.grow = .3f; } else if (pickCell != null) { pickCell.setAlpha(1); cellsOpen = -1; }
        if (!cancel && onRing && to != null) { orbit.insert(a.key, to); store(); pulse = .7f; wave(to.x, to.y, .7f); buzz(HapticFeedbackConstants.KEYBOARD_TAP); }
        else if (!cancel && onBin) { if (orbit.take(a.key)) { store(); drop(a, x, y, 30); } else Toast.makeText(this, "Keep at least six apps in orbit", Toast.LENGTH_SHORT).show(); }
        onRing = onBin = false;
    }

    /** Swiping down opens the phone's own panels: notifications from the left, quick settings from the right. */
    private void shade(boolean notes) {
        try {
            Object s = getSystemService("statusbar");
            Class.forName("android.app.StatusBarManager").getMethod(notes ? "expandNotificationsPanel" : "expandSettingsPanel").invoke(s);
        } catch (ReflectiveOperationException | RuntimeException e) { /* this phone doesn't allow it */ }
    }

    /** Takes every touch itself, except on the little menu. */
    private final class Root extends FrameLayout {
        Root(Context c) { super(c); setMotionEventSplittingEnabled(false); }

        private boolean on(View v, MotionEvent e) { return v != null && v.getVisibility() == VISIBLE && v.getAlpha() > .5f && e.getX() >= v.getX() && e.getX() < v.getX() + v.getWidth() && e.getY() >= v.getY() && e.getY() < v.getY() + v.getHeight(); }

        private float wx, wy;
        private boolean mine;

        private boolean onMenu(MotionEvent e) { return menu.getVisibility() == VISIBLE && !down && new Rect(Math.round(menu.getTranslationX()), Math.round(menu.getTranslationY()), Math.round(menu.getTranslationX()) + menu.getWidth(), Math.round(menu.getTranslationY()) + menu.getHeight()).contains((int) e.getX(), (int) e.getY()); }

        private boolean onWidget(MotionEvent e) { if (on(widget, e)) return true; for (Card c : shown) if (on(c, e)) return true; return false; }

        /** The sky is a layer below. Without this Android skips the parts of our layer it last saw empty, and the date disappears. */
        @Override public boolean gatherTransparentRegion(android.graphics.Region r) { if (r != null) r.setEmpty(); return false; }

        @Override public boolean onInterceptTouchEvent(MotionEvent e) { 
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                mine = false;
                if (onMenu(e) || on(tip, e) || sheetOn && on(sheet, e)) return false;
                if (openTo == 1 && menu.getVisibility() != VISIBLE && tip == null && !down && (on(findX, e) || on(find, e) || on(job, e))) return false;
                if (!sheetOn && menu.getVisibility() != VISIBLE && onWidget(e)) { mine = true; wx = e.getX(); wy = e.getY(); return false; }
                return true;
            }
            /* A swipe that starts on the widget still opens the drawer or the panels. */
            if (mine && e.getActionMasked() == MotionEvent.ACTION_MOVE && Math.abs(e.getY() - wy) > 14 * U && Math.abs(e.getY() - wy) > Math.abs(e.getX() - wx)) { begin(wx / U, wy / U); mine = false; return true; }
            return false;
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float tx = e.getX() / U, ty = e.getY() / U;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (menu.getVisibility() == VISIBLE) { menu(null, null, 0, 0); return false; }
                    if (tip != null) { tip(null); return false; }
                    begin(tx, ty);
                    break;
                case MotionEvent.ACTION_MOVE: move(tx, ty); break;
                case MotionEvent.ACTION_UP: end(false); break;
                case MotionEvent.ACTION_CANCEL: end(true); break;
                default:
            }
            return true;
        }
    }

    /** On a tablet lying down the design keeps a phone's shape in the middle. The sky goes on beside it, and a finger there counts too. */
    private final class Sides extends FrameLayout {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        Sides(Context c) { super(c); setWillNotDraw(false); setBackgroundColor(0xff030202); }

        @Override protected void onDraw(android.graphics.Canvas c) {
            int l = root.getLeft();
            if (l < 2) return;
            float w = getWidth() / U, h = getHeight() / U;
            java.util.Random r = new java.util.Random(12);
            for (int i = Math.round(520 * w / 360); i > 0; i--) {
                float x = r.nextFloat() * getWidth(), y = r.nextFloat() * h * U, s = (.6f + r.nextFloat() * 1.1f) * U * .36f, k = r.nextFloat();
                if (x > l && x < root.getRight()) continue;
                p.setColor(0xfff2e6);
                p.setAlpha(Math.round(255 * (.12f + .75f * k * k * k)));
                c.drawCircle(x, y, s, p);
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            MotionEvent m = MotionEvent.obtain(e);
            m.offsetLocation(-root.getLeft(), 0);
            boolean b = root.onTouchEvent(m);
            m.recycle();
            return b;
        }
    }
}
