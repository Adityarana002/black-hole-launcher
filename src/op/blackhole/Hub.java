package op.blackhole;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The Black Hole app itself: turn it on or off, finish setting up, and choose how it moves. How it looks is changed on Home, where you see it. */
public final class Hub extends Activity {
    private float U;
    private LinearLayout list;
    private Hole hole;
    private boolean busy;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Style.own(getWindow());
        Style.load(this);
        android.util.DisplayMetrics m = getResources().getDisplayMetrics();
        /* A tablet gets a readable column in the middle, not a giant phone. */
        U = Math.min(Math.min(m.widthPixels, m.heightPixels) / 360f, m.density * 1.35f);
        ScrollView s = new ScrollView(this);
        s.setVerticalScrollBarEnabled(false);
        s.setDefaultFocusHighlightEnabled(false);
        s.setBackgroundColor(0xff050404);
        s.setOverScrollMode(View.OVER_SCROLL_NEVER);
        s.setClipToPadding(false);
        s.setOnApplyWindowInsetsListener((v, i) -> { v.setPadding(0, i.getSystemWindowInsetTop(), 0, i.getSystemWindowInsetBottom() + px(20)); return i; });
        LinearLayout all = new LinearLayout(this);
        all.setOrientation(LinearLayout.VERTICAL);
        int side = Math.max(px(16), Math.round((m.widthPixels - 328 * U) / 2));
        all.setPadding(side, 0, side, 0);
        hole = new Hole();
        all.addView(hole, new LinearLayout.LayoutParams(-1, px(236)));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        all.addView(list);
        s.addView(all);
        FrameLayout f = new FrameLayout(this);
        f.addView(s);
        /* The list disappears before it reaches the time and the battery. */
        View top = new View(this);
        top.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xff050404, 0xff050404, 0xff050404, 0x00050404}));
        f.addView(top, new FrameLayout.LayoutParams(-1, px(44)));
        f.setOnApplyWindowInsetsListener((v, i) -> { top.getLayoutParams().height = i.getSystemWindowInsetTop() + px(14); top.requestLayout(); return v.onApplyWindowInsets(i); });
        if (Flavor.FULL) { Bar bar = new Bar(this, U, true); FrameLayout.LayoutParams l = new FrameLayout.LayoutParams(-1, px(28)); Geo g = new Geo(Math.max(m.heightPixels, m.widthPixels) / U); l.topMargin = px(12 + g.pad); f.addView(bar, l); }
        setContentView(f);
        Style.focus(f);
        build(true);
    }

    @Override protected void onResume() { super.onResume(); Style.load(this); if (!busy) build(false); hole.invalidate(); }

    private int px(float v) { return Math.round(v * U); }

    /** It is on when it is the home screen and hasn't been switched off here. */
    /** In the Play version it is on exactly when it is the home app, also after a change of mind. */
    private boolean on() { return (!Flavor.FULL || Style.prefs(this).getBoolean("skin", true)) && Custom.home(this); }

    private void build(boolean first) {
        SharedPreferences p = Style.prefs(this);
        boolean on = on();
        list.removeAllViews();
        list.addView(new Row(R.drawable.i_power, "Black Hole", on ? "On" : "Off. Your phone looks like before.", on ? 1 : 0, true, this::flip));
        if (!on && "xiaomi".equalsIgnoreCase(android.os.Build.MANUFACTURER)) list.addView(new Row(R.drawable.i_gear, "If it won't turn on", "Steps for Xiaomi, Redmi and POCO phones", -1, false, this::xiaomi));
        if (on) {
            int left = Flavor.FULL ? Custom.missing(this) : 0;
            if (left > 0) list.addView(new Row(R.drawable.i_check, "Finish setting up", left == 1 ? "1 thing left to allow" : left + " things left to allow", -1, true, () -> show("setup")));
            head("Look");
            list.addView(new Row(R.drawable.i_palette, "Customize", "Colours, fonts, wallpaper and widgets", -1, false, () -> show("customize")));
            if (Flavor.FULL && Shade.live != null) list.addView(new Row(R.drawable.i_sliders, "Quick settings tiles", "Choose and arrange them", -1, false, () -> Shade.live.tiles()));
            head("Animations");
            list.addView(new Speed(p.getInt("pace", 0)), gap(56, 0));
            boolean move = p.getBoolean("drift", true), sound = p.getBoolean("sound", false);
            list.addView(new Row(R.drawable.i_world, "Keep Home moving", "The hole and planets drift slowly. Off saves a little battery.", move ? 1 : 0, false, () -> set("drift", !move)));
            list.addView(new Row(sound ? R.drawable.i_volume : R.drawable.i_mute, "Touch sounds", null, sound ? 1 : 0, false, () -> { set("sound", !sound); Tones.pop(this); }));
            if (Flavor.FULL) {
                boolean lock = p.getBoolean("lock", true), rec = p.getBoolean("recent", true);
                head("Parts");
                list.addView(new Row(R.drawable.i_lock, "Lock screen", null, lock ? 1 : 0, false, () -> set("lock", !lock)));
                if (Shade.either(this)) list.addView(new Row(R.drawable.i_tiles, "Open apps", null, rec ? 1 : 0, false, () -> set("recent", !rec)));
                list.addView(new Row(R.drawable.i_check, "Setup", left == 0 ? "Everything is allowed" : left + " left", -1, false, () -> show("setup")));
            }
        }
        head("About");
        if (on) list.addView(new Row(R.drawable.i_world, "How it works", null, -1, false, () -> show("hello")));
        String v = "";
        try { v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (android.content.pm.PackageManager.NameNotFoundException e) { /* we are running, so it is there */ }
        list.addView(new Row(R.drawable.i_notes, "Send feedback", new java.io.File(getFilesDir(), "crash.txt").exists() ? "It stopped by itself once. You can send us the note." : null, -1, false, () -> Custom.feedback(this, "")));
        list.addView(new Row(R.drawable.i_lock, "Privacy", null, -1, false, this::privacy));
        list.addView(new Row(R.drawable.i_type, "Licences", null, -1, false, this::licences));
        TextView t = text("Version " + v + (Hand.here(this) ? ", with the helper for this phone" : ""), 13, Style.plain, Style.muted);
        list.addView(t, gap(40, 0));
        if (first && !still()) for (int i = 0; i < list.getChildCount(); i++) { View w = list.getChildAt(i); w.setAlpha(0); w.setTranslationY(24 * U); w.animate().alpha(1).translationY(0).setStartDelay(60 + Math.min(i, 9) * 30).setDuration(Style.ms(360)).setInterpolator(new DecelerateInterpolator(1.6f)).start(); }
    }

    /** The fonts and icons are free to use as long as their notices come with the app. */
    private void licences() {
        String s;
        try (java.io.InputStream i = getAssets().open("licences.txt"); java.util.Scanner c = new java.util.Scanner(i, "UTF-8").useDelimiter("\\A")) { s = c.next(); } catch (java.io.IOException e) { return; }
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Licences").setMessage(s).setPositiveButton("Close", null).show();
    }

    /** Some of these phones refuse another home screen the normal way. */
    private void xiaomi() {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("On some Xiaomi phones")
            .setMessage("1. Open Settings, Apps, Manage apps.\n2. Tap the three dots, then Other settings, Default apps, Launcher.\n3. Reset it, press Home and choose Black Hole.\n\nXiaomi may swap swipe gestures for three buttons while you use a home screen that isn't its own. An app can't change that.")
            .setPositiveButton("Close", null).show();
    }

    private void privacy() {
        AlertDialog.Builder d = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Privacy")
            .setMessage("Black Hole has no internet access, no ads and no tracking. Nothing it sees leaves your phone.\n\nIt reads the list of apps on your phone to show them, and nothing else about them.\n\nIt keeps your settings, your wallpaper, pictures of your apps' icons and a note of its last crash on this phone." + (Flavor.FULL ? "\n\nIt shows your notifications but doesn't store them.\n\n" + Custom.WHY : "") + "\n\nSend feedback only shares the text you can see and change before you send it.")
            .setPositiveButton("Close", null);
        if (!Custom.POLICY.isEmpty()) d.setNeutralButton("Full policy", (x, w) -> { try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(Custom.POLICY))); } catch (RuntimeException e) { /* no browser */ } });
        d.show();
    }

    private boolean still() { return Settings.Global.getFloat(getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1) == 0; }

    private void set(String key, boolean to) { Style.prefs(this).edit().putBoolean(key, to).apply(); build(false); }

    private void show(String what) { startActivity(new Intent(this, Home.class).putExtra("show", what).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }

    /** On or off, everything at once. With the helper it happens right here. Without it Android asks which home screen to use. */
    private void flip() {
        if (busy) return;
        boolean to = !on();
        Style.prefs(this).edit().putBoolean("skin", to).apply();
        if (Flavor.FULL) Shade.skin(to);
        hole.pulse = 1.4f;
        hole.invalidate();
        if (Hand.here(this)) {
            busy = true;
            Bundle b = new Bundle();
            /* Android's own swipes only come back if they were the ones we took over. */
            if (!to) Style.prefs(this).edit().putBoolean("swipes", Shade.free(this)).commit();
            b.putBoolean("swipes", Style.prefs(this).getBoolean("swipes", false));
            Hand.ask(this, "skin", to ? "on" : "off", b, r -> { busy = false; if (!Hand.ok(r)) ask(to); build(false); });
        } else if (to != Custom.home(this)) ask(to);
        build(false);
    }

    private void ask(boolean to) {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setMessage(to ? "On the next page, choose Black Hole as your home app." : (Flavor.FULL ? "The panels and lock screen are off now. " : "") + "On the next page, choose the home app you want instead.")
            .setPositiveButton("Open", (d, w) -> { try { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); } catch (RuntimeException e) { try { startActivity(new Intent(Settings.ACTION_SETTINGS)); } catch (RuntimeException f) { /* no settings app */ } } }).setNegativeButton("Not now", null).show();
    }

    private LinearLayout.LayoutParams gap(float h, float top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, h < 0 ? -2 : px(h)); p.topMargin = px(top); p.bottomMargin = px(8); return p; }

    private void head(String s) { TextView t = text(s, 14, Style.wide, Style.muted); t.setGravity(Gravity.BOTTOM | Gravity.LEFT); list.addView(t, gap(26, 10)); }

    private TextView text(String s, float size, android.graphics.Typeface f, int col) {
        TextView t = new TextView(this);
        t.setText(s); t.setTypeface(f); t.setTextColor(col); t.setIncludeFontPadding(false);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(px(4), 0, px(4), 0);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * U * Math.min(1.3f, getResources().getConfiguration().fontScale));
        return t;
    }

    private GradientDrawable flat(int c, float r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(r * U); return g; }

    private void touch(View v) { v.setOnTouchListener((q, e) -> { if (e.getActionMasked() == MotionEvent.ACTION_DOWN) Ease.press(q, true, .97f); else if (e.getActionMasked() != MotionEvent.ACTION_MOVE) Ease.press(q, false, .97f); return false; }); }

    private final class Row extends LinearLayout {
        Row(int icon, String name, String more, int state, boolean strong, Runnable r) {
            super(Hub.this);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(px(14), px(10), px(14), px(10));
            setMinimumHeight(px(60));
            GradientDrawable g = flat(strong ? Style.mix(Style.high, Style.accent, .14f) : Style.high, 22);
            g.setStroke(Math.max(1, px(.5f)), strong ? Style.alpha(Style.accent, .45f) : 0x1fffffff);
            setBackground(g);
            FrameLayout k = new FrameLayout(Hub.this);
            boolean lit = strong && state != 0;
            k.setBackground(flat(lit ? Style.accent : 0x1fffffff, 14));
            Panel.Icon i = new Panel.Icon(Hub.this, icon, 20).unit(U);
            i.tint(lit ? Style.onAccent : -1);
            k.addView(i, new FrameLayout.LayoutParams(-1, -1));
            addView(k, new LayoutParams(px(38), px(38)));
            LinearLayout w = new LinearLayout(Hub.this);
            w.setOrientation(VERTICAL);
            w.addView(text(name, 16, Style.plain, -1));
            if (more != null) { TextView t = text(more, 13, Style.plain, Style.muted); t.setPadding(px(4), px(3), px(4), 0); w.addView(t); }
            LayoutParams l = new LayoutParams(0, -2, 1);
            l.leftMargin = px(10);
            l.rightMargin = px(8);
            addView(w, l);
            if (state >= 0) addView(new Knob(state == 1), new LayoutParams(px(46), px(28)));
            else { Panel.Icon n = new Panel.Icon(Hub.this, R.drawable.i_right, 18).unit(U); n.tint(Style.muted); addView(n, new LayoutParams(px(22), px(22))); }
            setContentDescription(name + (state < 0 ? "" : state == 1 ? ", on" : ", off") + (more == null ? "" : ". " + more));
            setFocusable(true);
            setOnClickListener(v -> { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); r.run(); });
            touch(this);
            setLayoutParams(gap(-1, 0));
        }
    }

    private final class Knob extends View {
        private final boolean on;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Knob(boolean on) { super(Hub.this); this.on = on; }
        @Override protected void onDraw(Canvas c) {
            float h = getHeight(), w = getWidth();
            p.setColor(on ? Style.accent : 0x33ffffff);
            c.drawRoundRect(new RectF(0, 0, w, h), h / 2, h / 2, p);
            p.setColor(on ? Style.onAccent : -1);
            c.drawCircle(on ? w - h / 2 : h / 2, h / 2, h / 2 - 4 * U, p);
        }
    }

    /** Fast, normal or calm. The light part slides to the one you choose, at that very speed. */
    private final class Speed extends FrameLayout {
        private final View light = new View(Hub.this);
        private final TextView[] t = new TextView[3];

        Speed(int now) {
            super(Hub.this);
            setBackground(flat(Style.high, 22));
            light.setBackground(flat(Style.accent, 18));
            addView(light, new LayoutParams(px(320f / 3), px(48)));
            light.setTranslationY(4 * U);
            light.setTranslationX(at(now));
            String[] n = {"Fast", "Normal", "Calm"};
            for (int i = 0; i < 3; i++) {
                final int k = i;
                t[i] = text(n[i], 15, Style.plain, i == now ? Style.onAccent : -1);
                t[i].setGravity(Gravity.CENTER);
                t[i].setContentDescription(n[i] + " animations" + (i == now ? ", chosen" : ""));
                t[i].setOnClickListener(v -> {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    Style.prefs(Hub.this).edit().putInt("pace", k).apply();
                    Style.load(Hub.this);
                    /* The hole shows the speed you just chose. */
                    if (!still()) { hole.in = .15f; hole.pulse = 1.2f; hole.invalidate(); }
                    light.animate().translationX(at(k)).setDuration(still() ? 0 : Style.ms(420)).setInterpolator(Ease.SPRING).start();
                    for (int j = 0; j < 3; j++) t[j].setTextColor(j == k ? Style.onAccent : -1);
                });
                LayoutParams l = new LayoutParams(px(320f / 3), px(48));
                l.leftMargin = Math.round(at(i));
                l.topMargin = px(4);
                addView(t[i], l);
            }
        }

        private float at(int i) { return (4 + i * 320f / 3) * U; }
    }

    /** The hole as it was last drawn on Home. It grows in when the app opens and beats when you switch. */
    private final class Hole extends View {
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private long last;
        private float in, pulse;

        Hole() { super(Hub.this); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }

        @Override protected void onDraw(Canvas c) {
            long now = System.nanoTime();
            float dt = last == 0 ? .016f : Geo.clamp((now - last) / 1e9f, 0, .05f) * Style.pace;
            last = now;
            in = still() ? 1 : in + (1 - in) * Math.min(1, dt * 6);
            pulse *= Math.exp(-dt * 3.2f);
            float x = getWidth() / 2f, y = getHeight() * .56f, r = 178 * U * (.55f + .45f * in) * (1 + .07f * pulse);
            Bitmap b = Sky.still;
            if (b != null) { p.setAlpha(Math.round(255 * in)); c.drawBitmap(b, null, new RectF(x - r, y - r, x + r, y + r), p); }
            else { Drawable d = getResources().getDrawable(R.drawable.hole, null); d.setBounds((int) (x - r), (int) (y - r), (int) (x + r), (int) (y + r)); d.setAlpha(Math.round(255 * in)); d.draw(c); }
            if (1 - in > .003f || pulse > .01f) invalidate(); else last = 0;
        }
    }
}
