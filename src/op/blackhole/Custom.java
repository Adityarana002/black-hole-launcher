package op.blackhole;

import android.app.ActivityManager;
import android.app.NotificationManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.view.Gravity;
import android.widget.TextView;
import android.widget.ScrollView;
import java.util.List;

/** The Customize sheet. It sits over the lower part of Home, so every change shows on the real thing behind it. All sizes are the design's. */
final class Custom extends FrameLayout {
    static final float HIGH = 364;
    private static final String[] TABS = {"Colour", "Font", "Wallpaper", "Widgets", "More"};
    private static final int[] ICONS = {R.drawable.i_palette, R.drawable.i_type, R.drawable.i_photo, R.drawable.i_grid, R.drawable.i_dots};
    private static final String[] CARDS = {"Calendar", "Music", "Alarm", "Search", "Battery", "From an app"};
    private static final int[] CARD = {R.drawable.i_calendar, R.drawable.i_music, R.drawable.i_alarm, R.drawable.i_search, R.drawable.i_saver, R.drawable.i_grid};
    static int sign(String card) { for (int i = 0; i < CARDS.length; i++) if (CARDS[i].equals(card)) return CARD[i]; return R.drawable.i_grid; }

    private final Home h;
    private final float U;
    private ScrollView scroll;
    private boolean picking, sure, drag;
    private float x0, y0;
    private int fitted = -1;
    int tab;
    /** The first-time list of what still has to be switched on. */
    boolean setup;

    Custom(Home h, float U) { super(h); this.h = h; this.U = U; setClickable(true); setClipChildren(false); setContentDescription("Customize"); }

    /** The first-time list has a page of its own, from just under the clock down, so nothing of Home sticks out behind it. */
    float high() { return setup ? h.geo.real - 168 - h.geo.pad : HIGH; }

    private int px(float v) { return Math.round(v * U); }

    private <V extends View> V put(ViewGroup in, V v, float x, float y, float w, float t) { LayoutParams p = new LayoutParams(px(w), px(t)); p.leftMargin = px(x); p.topMargin = px(y); in.addView(v, p); return v; }

    void build() {
        int keep = scroll != null && fitted == tab ? scroll.getScrollY() : 0;
        fitted = tab;
        removeAllViews();
        scroll = null;
        ViewGroup.LayoutParams size = getLayoutParams();
        if (size != null && size.height != px(high())) { size.height = px(high()); setLayoutParams(size); }
        put(this, new Back(), 0, 0, 360, high());
        step = 57;
        if (Flavor.FULL && setup) { steps(); final int at = keep; scroll.post(() -> { if (scroll != null) scroll.scrollTo(0, at); }); return; }
        for (int i = 0; i < 5; i++) { final int k = i; float w = 334.4f / 5; put(this, new Piece(0, i, i == tab, TABS[i], ICONS[i], () -> { tab = k; picking = sure = false; build(); }), 12 + i * (w + .4f), 22, w - 1.6f, 56); }
        if (tab < 3) {
            int n = tab == 0 ? Style.COLOURS.length : tab == 1 ? Style.TYPES.length : Style.PAPERS.length, on = tab == 0 ? Style.colour : tab == 1 ? Style.font : h.papering >= 0 ? h.papering : Style.paper;
            /* More than eight fonts don't fit, so the rest is reached by scrolling. */
            FrameLayout in = new FrameLayout(h);
            for (int i = 0; i < n; i++) { final int k = i, t = tab; put(in, new Piece(1 + tab, i, i == on, tab == 0 ? Style.COLOURS[i] : tab == 1 ? Style.TYPES[i].name : Style.PAPERS[i], R.drawable.i_photo, () -> pick(t, k)), i % 4 * 81.5f, i / 4 * 104, 75.5f, 98); }
            in.setMinimumHeight(px((n + 3) / 4 * 104 + 10));
            roll(in);
        } else if (tab == 3 && !picking) {
            FrameLayout in = new FrameLayout(h);
            if (h.widgetRoom() < 50) put(in, new Piece(5, 0, false, "This screen is too short for widgets", 0, null), 0, 0, 320, 49);
            else for (int i = 0; i < (android.appwidget.AppWidgetManager.getInstance(h) == null ? 5 : 6); i++) { final int k = i; put(in, new Piece(4, i, i == 5 ? h.hasWidget() : h.hasCard(CARDS[i]), CARDS[i], CARD[i], () -> { if (k == 5) { if (h.hasWidget()) h.dropWidget(); else picking = true; } else h.card(CARDS[k]); build(); }), i % 3 * 108.67f, i / 3 * 104, 102.67f, 98); }
            roll(in);
        } else {
            FrameLayout in = new FrameLayout(h);
            row = 0;
            if (tab == 3) apps(in); else more(in);
            in.setMinimumHeight(px(row * 57 + 14));
            roll(in);
        }
        final int to = keep;
        scroll.post(() -> { if (scroll != null) scroll.scrollTo(0, to); });
    }

    private void roll(FrameLayout in) {
        scroll = new ScrollView(h);
        scroll.setDefaultFocusHighlightEnabled(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(OVER_SCROLL_NEVER);
        scroll.setVerticalFadingEdgeEnabled(true);
        scroll.setFadingEdgeLength(px(18));
        scroll.addView(in, new ViewGroup.LayoutParams(-1, -2));
        float tall = high() - 92 - (setup ? 88 : 20);
        /* The sheet itself doesn't clip, so the list has to, or its rows slide over the tabs. */
        scroll.setClipBounds(new android.graphics.Rect(0, 0, px(320), px(tall)));
        put(this, scroll, 20, 92, 320, tall);
    }

    private void buzz() { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); }

    private void pick(int t, int i) {
        if (t == 2 && i == 7) { h.pickPhoto(); return; }
        /* The mark moves at once. The picture follows when it is ready. */
        if (t == 2 && i > 0) { h.paper(i); build(); return; }
        if (t == 2) h.papering = -1;
        Style.set(h, t == 0 ? "colour" : t == 1 ? "font" : "paper", i);
        h.redress();
    }

    private int row;
    /** From one row to the next: more on the setup page, where each has a second line. */
    private float step = 57;
    private FrameLayout lines;

    private void more(String s) { Piece p = (Piece) lines.getChildAt(lines.getChildCount() - 1); p.more = s; p.setContentDescription(p.word + ". " + s); }

    /** sw: -1 none, 0 off, 1 on. */
    private void row(FrameLayout in, String s, int icon, int sw, boolean on, Runnable r) { Piece p = new Piece(sw < 0 ? 5 : 6, row, on, s, icon, r); put(in, p, 0, row * step, 320, step - 8); row++; }

    private void apps(FrameLayout in) {
        row(in, "Back", R.drawable.i_left, -1, false, () -> { picking = false; build(); });
        List<AppWidgetProviderInfo> l = h.widgetChoices();
        for (AppWidgetProviderInfo w : l) {
            Drawable d = null;
            try { d = h.getPackageManager().getApplicationIcon(w.provider.getPackageName()); } catch (android.content.pm.PackageManager.NameNotFoundException e) { continue; }
            row(in, w.loadLabel(h.getPackageManager()), 0, -1, false, () -> { picking = false; h.pickWidget(w); });
            ((Piece) in.getChildAt(in.getChildCount() - 1)).icon = d;
            ((Piece) in.getChildAt(in.getChildCount() - 1)).own = true;
        }
        if (l.isEmpty()) row(in, "No app here has a widget that fits", R.drawable.i_grid, -1, false, null);
    }

    private void flip(String key, boolean was) { Style.prefs(h).edit().putBoolean(key, !was).apply(); build(); }

    private void more(FrameLayout in) {
        SharedPreferences p = Style.prefs(h);
        boolean blend = p.getBoolean("blend", true), sound = p.getBoolean("sound", false), lock = p.getBoolean("lock", true), rec = p.getBoolean("recent", true);
        if (Flavor.FULL && missing(h) > 0) row(in, "Finish setting up", R.drawable.i_power, -1, true, h::steps);
        else if (!h.isHome()) row(in, "Make this my home screen", R.drawable.i_check, -1, true, h::askHome);
        if (Flavor.FULL && Shade.live != null) row(in, "Quick settings tiles", R.drawable.i_sliders, -1, true, () -> { h.customize(false); if (Shade.live != null) Shade.live.tiles(); });
        row(in, "Apps in orbit", R.drawable.i_world, -1, true, h::orbitApps);
        row(in, "Blend busy wallpapers", R.drawable.i_photo, blend ? 1 : 0, blend, () -> { flip("blend", blend); if (Style.paper > 0) h.paper(Style.paper); });
        row(in, "Touch sounds", sound ? R.drawable.i_volume : R.drawable.i_mute, sound ? 1 : 0, sound, () -> { flip("sound", sound); Tones.pop(h); });
        if (Flavor.FULL) {
            row(in, "Black Hole lock screen", R.drawable.i_lock, lock ? 1 : 0, lock, () -> flip("lock", lock));
            if (Shade.either(h)) row(in, "Black Hole open apps", R.drawable.i_tiles, rec ? 1 : 0, rec, () -> flip("recent", rec));
        }
        row(in, "Put every app back in orbit", R.drawable.i_plus, -1, false, h::allBack);
        row(in, sure ? "Sure? Tap again to reset everything" : "Reset everything", R.drawable.i_rotate, -1, false, () -> { if (!sure) { sure = true; build(); return; } sure = false; h.resetAll(); });
        row(in, "Send feedback", R.drawable.i_notes, -1, false, () -> feedback(h, h.speed()));
    }

    private static boolean listed(android.content.Context h, String key) { String s = Settings.Secure.getString(h.getContentResolver(), key); return s != null && s.contains(h.getPackageName() + "/"); }

    static boolean home(android.content.Context h) {
        if (Build.VERSION.SDK_INT >= 29) { android.app.role.RoleManager r = h.getSystemService(android.app.role.RoleManager.class); if (r != null && r.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)) return r.isRoleHeld(android.app.role.RoleManager.ROLE_HOME); }
        android.content.pm.ResolveInfo i = h.getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
        return i != null && h.getPackageName().equals(i.activityInfo.packageName);
    }

    private static boolean[] has(android.content.Context h) { return new boolean[]{home(h), listed(h, "enabled_accessibility_services"), listed(h, "enabled_notification_listeners"), Settings.System.canWrite(h), h.getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted()}; }

    static int missing(android.content.Context h) { int n = 0; for (boolean b : has(h)) if (!b) n++; return n; }

    /** Every part Android wants the owner to allow, with its state now. Each one opens its own page. */
    private void steps() {
        boolean[] on = has(h);
        int n = missing(h);
        put(this, say(n == 0 ? "All set" : "Finish setting up", 18, Style.wide, -1, Gravity.LEFT), 24, 20, 236, 30);
        put(this, say(n == 0 ? "Everything is switched on." : "Tap each one and allow it. " + n + " left.", 14, Style.plain, Style.muted, Gravity.LEFT), 24, 50, 300, 26);
        TextView end = say(n == 0 ? "Done" : "Later", 15, Style.plain, n == 0 ? Style.onAccent : -1, Gravity.CENTER);
        android.graphics.drawable.GradientDrawable pill = new android.graphics.drawable.GradientDrawable();
        pill.setColor(n == 0 ? Style.accent : 0x17ffffff);
        pill.setCornerRadius(24 * U);
        end.setBackground(pill);
        end.setOnClickListener(v -> { buzz(); Style.prefs(h).edit().putBoolean("setup", true).apply(); h.customize(false); });
        put(this, end, 20, high() - 80, 320, 48);
        FrameLayout in = new FrameLayout(h);
        lines = in;
        row = 0;
        int rows = Build.VERSION.SDK_INT >= 33 && !(on[1] && on[2]) ? 6 : 5;
        step = Math.max(66, Math.min(78, (float) Math.floor((high() - 92 - 88) / rows)));
        android.content.ComponentName bell = new android.content.ComponentName(h, "op.blackhole.Notes"), shade = new android.content.ComponentName(h, "op.blackhole.Shade");
        Uri me = Uri.parse("package:" + h.getPackageName());
        row(in, "Home screen", R.drawable.i_check, on[0] ? 1 : 0, on[0], h::askHome); more("Makes Black Hole your home");
        row(in, "Panels and lock screen", R.drawable.i_lock, on[1] ? 1 : 0, on[1], () -> {
            android.os.Bundle b = new android.os.Bundle();
            b.putString(":settings:fragment_args_key", shade.flattenToString());
            if (!on[1] && !Style.prefs(h).getBoolean("agreed", false)) { why(shade); return; }
            hint(Build.MANUFACTURER.equalsIgnoreCase("samsung") ? "On the next page, tap Installed apps, then Black Hole, and switch it on. Come back here when you're done." : "On the next page, tap Black Hole and switch it on. Come back here when you're done.", () -> page(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).putExtra(":settings:fragment_args_key", shade.flattenToString()).putExtra(":settings:show_fragment_args", b)));
        });
        more("Our own quick settings too");
        if (rows == 6) row(in, "Switch greyed out?", R.drawable.i_gear, -1, true, () -> { hint("On the next page, tap the three dots at the top, then Allow restricted settings. If it isn't there, try the greyed out switch once first.", () -> page(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me))); });
        if (rows == 6) more("Tap here to allow it first");
        row(in, "Notifications", R.drawable.i_bell, on[2] ? 1 : 0, on[2], () -> {
            if (Build.VERSION.SDK_INT >= 30) try { h.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, bell.flattenToString())); return; } catch (RuntimeException e) { /* the whole list, then */ }
            go("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
        });
        more("Shows them in our panel");
        row(in, "Brightness", R.drawable.i_sun, on[3] ? 1 : 0, on[3], () -> page(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, me)));
        more("Lets the brightness dial work");
        row(in, "Quiet mode", R.drawable.i_quiet, on[4] ? 1 : 0, on[4], () -> { hint("On the next page, find Black Hole and allow it.", () -> go(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)); });
        more("Lets the Quiet button work");
        in.setMinimumHeight(px(row * step - 2));
        roll(in);
    }

    private TextView say(String s, float size, android.graphics.Typeface f, int col, int g) {
        TextView t = new TextView(h);
        t.setText(s); t.setTypeface(f); t.setTextColor(col); t.setIncludeFontPadding(false);
        t.setGravity(g | Gravity.CENTER_VERTICAL); t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * U * Math.min(1.12f, getResources().getConfiguration().fontScale));
        return t;
    }

    /** Why the accessibility service is needed and what it sees. Google Play wants this on its own, before Android's page, with a real yes or no. Leaving it any other way is a no. */
    private void why(android.content.ComponentName shade) {
        new android.app.AlertDialog.Builder(h, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Allow accessibility access?").setMessage(WHY)
            .setPositiveButton("Agree", (d, w) -> { Style.prefs(h).edit().putBoolean("agreed", true).apply(); android.os.Bundle b = new android.os.Bundle(); b.putString(":settings:fragment_args_key", shade.flattenToString()); hint(Build.MANUFACTURER.equalsIgnoreCase("samsung") ? "On the next page, tap Installed apps, then Black Hole, and switch it on. Come back here when you're done." : "On the next page, tap Black Hole and switch it on. Come back here when you're done.", () -> page(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).putExtra(":settings:fragment_args_key", shade.flattenToString()).putExtra(":settings:show_fragment_args", b))); })
            .setNegativeButton("No thanks", null).show();
    }

    static final String WHY = "Black Hole uses Android's AccessibilityService to draw its own notification panel, quick settings and lock screen, to follow swipes from the bottom edge and the volume buttons, and to show your open apps.\n\nFor that it sees which app is in front, and takes a picture of that app's screen for the open apps view. The pictures stay in this phone's memory. They are never saved, sent or shared.\n\nIt doesn't read the text on your screen or record what you type.\n\nYou can say no and still use Home and your apps. You can also switch it off later in Android's accessibility settings.";

    /** Said before the page opens: Android hides an app's messages once another app is in front. */
    private void hint(String s, Runnable then) { new android.app.AlertDialog.Builder(h, android.R.style.Theme_DeviceDefault_Dialog_Alert).setMessage(s).setPositiveButton("Open", (d, w) -> then.run()).setNegativeButton("Cancel", null).show(); }

    private void page(Intent i) { try { h.startActivity(i); } catch (RuntimeException e) { go(Settings.ACTION_SETTINGS); } }

    private void go(String a) { try { h.startActivity(new Intent(a)); } catch (RuntimeException e) { try { h.startActivity(new Intent(Settings.ACTION_SETTINGS)); } catch (RuntimeException f) { /* no settings app */ } } }

    /** Where feedback goes, and the page with the whole privacy policy. Empty until the user has chosen them. */
    static final String MAIL = "", POLICY = "";

    static void feedback(android.content.Context h, String speed) {
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        h.getSystemService(ActivityManager.class).getMemoryInfo(m);
        android.util.DisplayMetrics d = h.getResources().getDisplayMetrics();
        String v = "";
        try { v = h.getPackageManager().getPackageInfo(h.getPackageName(), 0).versionName; } catch (android.content.pm.PackageManager.NameNotFoundException e) { /* we are running, so it is there */ }
        String t = "Black Hole " + v + " feedback\n\nWhat I liked:\n\nWhat went wrong:\n\nWas it smooth? Did the battery drain faster?\n\n---\n" + Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE + ", " + Math.round(m.totalMem / 1e9) + " GB RAM, " + d.widthPixels + "x" + d.heightPixels + "\n" + speed + Crash.read(h);
        try { h.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t).putExtra(Intent.EXTRA_SUBJECT, "Black Hole " + v + " feedback").putExtra(Intent.EXTRA_EMAIL, MAIL.isEmpty() ? new String[0] : new String[]{MAIL}), "Send feedback")); } catch (RuntimeException e) { /* nothing can send text */ }
    }

    /* Pull the sheet down to close it. */
    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); y0 = e.getRawY(); drag = false; }
        float dy = e.getRawY() - y0;
        if (e.getActionMasked() == MotionEvent.ACTION_MOVE && dy > 9 * U && dy > Math.abs(e.getRawX() - x0) && (scroll == null || !scroll.canScrollVertically(-1) || e.getY() < 92 * U)) { drag = true; y0 = e.getRawY(); return true; }
        return false;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float dy = e.getRawY() - y0;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: x0 = e.getRawX(); y0 = e.getRawY(); drag = false; return true;
            case MotionEvent.ACTION_MOVE: if (!drag && dy > 9 * U) { drag = true; y0 = e.getRawY(); dy = 0; } if (drag) { animate().cancel(); setTranslationY(Math.max(0, dy)); } return true;
            default: if (drag) { drag = false; if (dy > 70 * U && e.getActionMasked() == MotionEvent.ACTION_UP) h.customize(false); else animate().translationY(0).setDuration(Style.ms(550)).setInterpolator(Ease.SPRING).start(); } return true;
        }
    }

    /** The sheet itself: round on top, lit by the hole, with a small bar to pull. */
    private final class Back extends View {
        private final Lit l = new Lit(U, 34, 180, 405 - 436);
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Back() { super(h); l.top = true; l.fill = Style.mix(Style.high, -1, .03f); }
        @Override protected void onDraw(Canvas c) { l.hy = h.holeY() - (getRootView().getHeight() / U - high()); l.setBounds(0, 0, getWidth(), getHeight()); l.draw(c); p.setColor(0x55ffffff); c.drawRoundRect(new RectF(162 * U, 9 * U, 198 * U, 13 * U), 2 * U, 2 * U, p); }
    }

    /** One thing to tap. kind: 0 tab, 1 colour, 2 font, 3 wallpaper, 4 widget, 5 row, 6 row with a switch. */
    private final class Piece extends View {
        private final int kind, i;
        private final boolean on;
        private final String word;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.text.TextPaint t = new android.text.TextPaint(Style.TEXT);
        Drawable icon;
        boolean own;
        String more;

        Piece(int kind, int i, boolean on, String word, int icon, Runnable r) {
            super(h);
            this.kind = kind; this.i = i; this.on = on; this.word = word;
            if (icon != 0) this.icon = getResources().getDrawable(icon, null).mutate();
            setContentDescription(word);
            setSelected(on && kind < 5);
            if (kind == 6 && Build.VERSION.SDK_INT >= 30) setStateDescription(on ? "On" : "Off"); else if (kind == 6) setContentDescription(word + (on ? ", on" : ", off"));
            if (r != null) setOnClickListener(v -> { buzz(); r.run(); });
            setFocusable(r != null);
            setDefaultFocusHighlightEnabled(false);
        }

        @Override public void setPressed(boolean on) { if (on != isPressed() && kind > 0) Ease.press(this, on, .96f); super.setPressed(on); }

        private void box(Canvas c, RectF r, float k, int fill, boolean line) { p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(fill); c.drawRoundRect(r, k, k, p); if (line) { RectF o = new RectF(r); o.inset(.75f, .75f); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f); p.setColor(Style.accent); c.drawRoundRect(o, k - .75f, k - .75f, p); p.setStyle(Paint.Style.FILL); } }

        private void icon(Canvas c, float x, float y, float s, int col) { if (icon == null) return; if (!own) icon.setTint(col); icon.setBounds(Math.round(x - s / 2), Math.round(y - s / 2), Math.round(x + s / 2), Math.round(y + s / 2)); float k = 4; c.save(); c.translate(x - s / 2, y - s / 2); c.scale(1 / k, 1 / k); icon.setBounds(0, 0, Math.round(s * k), Math.round(s * k)); icon.draw(c); c.restore(); }

        private void word(Canvas c, float x, float y, float w) { c.drawText(android.text.TextUtils.ellipsize(word, t, w, android.text.TextUtils.TruncateAt.END).toString(), x, y - (t.ascent() + t.descent()) / 2, t); }

        @Override protected void onDraw(Canvas c) {
            c.scale(U, U);
            float w = getWidth() / U, hh = getHeight() / U, m = w / 2, fs = Math.min(1.12f, getResources().getConfiguration().fontScale);
            RectF all = new RectF(0, 0, w, hh);
            t.setTypeface(Style.plain);
            t.setTextAlign(Paint.Align.CENTER);
            t.setTextSize(13 * fs);
            t.setColor(kind == 0 && !on ? Style.muted : -1);
            if (kind == 0) { if (on) box(c, all, 20, Style.mix(Style.ember, 0xff0a0706, .5f), false); icon(c, m, 18.5f, 21, on ? -1 : Style.muted); float wide = t.measureText(word); if (wide > w - 4) t.setTextSize(t.getTextSize() * (w - 4) / wide); word(c, m, 40, w); return; }
            if (kind < 5) {
                if (kind == 2) box(c, all, 22, on ? Style.mix(Style.ember, 0xff0a0706, .6f) : 0x0dffffff, on); else if (on) box(c, all, 22, 0x12ffffff, true);
                if (kind == 1) {
                    float[] o = Style.OWN[i];
                    if (o == null) { SweepGradient g = new SweepGradient(m, 38, new int[]{0xffff7324, 0xffffbd29, 0xff1ae099, 0xff3d9eff, 0xff9952ff, 0xffff4285, 0xffff7324}, null); Matrix q = new Matrix(); q.setRotate(-90, m, 38); g.setLocalMatrix(q); p.setColor(-1); p.setShader(g); c.drawCircle(m, 38, 23, p); p.setShader(null); p.setColor(0xff000000); c.drawCircle(m, 38, 13, p); }
                    else { int k = Style.rgb(o[0], o[1], o[2]); p.setColor(-1); p.setShader(new RadialGradient(m, 38, 32.53f, new int[]{0xff000000, 0xff000000, k, -1, k, k & 0xffffff}, new float[]{0, .4f, .47f, .55f, .62f, .71f}, Shader.TileMode.CLAMP)); c.drawCircle(m, 38, 23, p); p.setShader(null); }
                    word(c, m, 75, w);
                } else if (kind == 2) { c.save(); c.translate(m - 31, 21); c.scale(1.24f / 3, 1.24f / 3); c.translate(-105, -78.7f); h.face().sample(c, Style.TYPES[i]); c.restore(); word(c, m, 69, w); }
                else {
                    RectF r = new RectF(7, 7, w - 7, 65);
                    if (kind == 3) swatch(c, r); else { box(c, r, 15, 0x0dffffff, false); }
                    if (kind == 4 || i == 7) icon(c, m, 36, 22, -1);
                    word(c, m, 77, w);
                }
                return;
            }
            box(c, all, 20, 0x0dffffff, false);
            icon(c, 26.5f, hh / 2, own ? 26 : 21, -1);
            t.setTextAlign(Paint.Align.LEFT);
            t.setTextSize(15 * fs);
            float room = w - (kind == 6 ? 125 : on ? 100 : 66);
            word(c, icon == null ? 16 : 49, hh / 2 - (more == null ? 0 : 9.5f), room);
            if (more != null) { t.setTextSize(12.5f * fs); t.setColor(Style.muted); c.drawText(android.text.TextUtils.ellipsize(more, t, room + 6, android.text.TextUtils.TruncateAt.END).toString(), 49, hh / 2 + 10.5f - (t.ascent() + t.descent()) / 2, t); }
            if (kind == 6) { box(c, new RectF(w - 60, hh / 2 - 13, w - 16, hh / 2 + 13), 13, on ? Style.accent : 0x30ffffff, false); p.setColor(on ? Style.onAccent : -1); c.drawCircle(w - (on ? 29 : 47), hh / 2, 9, p); }
            else if (on) { Drawable keep = icon; if (next == null) next = getResources().getDrawable(R.drawable.i_right, null).mutate(); icon = next; icon(c, w - 26.5f, hh / 2, 21, -1); icon = keep; }
        }

        private Drawable next;

        private void swatch(Canvas c, RectF r) {
            c.save();
            android.graphics.Path k = new android.graphics.Path();
            k.addRoundRect(r, 15, 15, android.graphics.Path.Direction.CW);
            c.clipPath(k);
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setColor(new int[]{0xff050303, -1, -1, 0xff000000, 0xff26303f, -1, -1, 0x14ffffff}[i]);
            float w = r.width(), hh = r.height(), x = r.left, y = r.top;
            if (i == 1) p.setShader(new LinearGradient(0, y, 0, r.bottom, new int[]{0xff80bdff, 0xffffdcbd, 0xffff9e99}, new float[]{0, .6f, 1}, Shader.TileMode.CLAMP));
            if (i == 5) p.setShader(new LinearGradient(x, y, r.right, r.bottom, 0xff1b0a3a, 0xff3a1050, Shader.TileMode.CLAMP));
            if (i == 6) p.setShader(new LinearGradient(0, y, 0, r.bottom, 0xff141a33, 0xff8a3f4a, Shader.TileMode.CLAMP));
            c.drawRect(r, p);
            p.setShader(null);
            if (i == 0) dots(c, r, new float[]{.24f, .34f, 1.3f, .70f, .62f, 1.5f, .52f, .22f, 1.1f, .84f, .26f, 1.25f}, new int[]{-1, 0xffffd9b8, -1, -1});
            if (i == 4) dots(c, r, new float[]{.20f, .40f, 11.5f, .45f, .70f, 13.5f, .66f, .28f, 12.5f, .88f, .66f, 11.5f}, new int[]{0xff7b5cff, 0xff33c08d, 0xffff6a88, 0xffffb347});
            if (i == 5) { p.setColor(-1); p.setShader(new RadialGradient(x + w * .4f, y + hh * .3f, (float) Math.hypot(w * .6f, hh * .7f), new int[]{0xff7a2a8e, 0x007a2a8e}, new float[]{0, .7f}, Shader.TileMode.CLAMP)); c.drawRect(r, p); p.setShader(null); }
            c.restore();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1);
            p.setColor(0x2bffffff);
            RectF o = new RectF(r);
            o.inset(.5f, .5f);
            c.drawRoundRect(o, 14.5f, 14.5f, p);
            p.setStyle(Paint.Style.FILL);
        }

        private void dots(Canvas c, RectF r, float[] d, int[] k) { for (int j = 0; j < k.length; j++) { p.setColor(k[j]); c.drawCircle(r.left + r.width() * d[j * 3], r.top + r.height() * d[j * 3 + 1], d[j * 3 + 2], p); } }
    }
}
