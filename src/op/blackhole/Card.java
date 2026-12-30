package op.blackhole;

import android.app.AlarmManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.View;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** One of the design's own cards under the clock: a small planet, a line and what it says. It needs nothing the phone hasn't already allowed. */
final class Card extends View {
    final String kind;
    /** The app it opens, or null for Battery. */
    final String pkg;
    private final float U;
    private final boolean small;
    private final Lit back;
    private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final TextPaint t = new TextPaint(Style.TEXT);
    private String top = "", low = "";
    private android.graphics.drawable.Drawable sign;

    Card(Context c, String kind, float U, boolean small, float x, float y, float holeY) {
        super(c);
        this.kind = kind; this.U = U; this.small = small;
        back = new Lit(U, small ? 20 : 24, 180 - x, holeY - y);
        pkg = app(c, kind);
        setFocusable(true);
        setDefaultFocusHighlightEnabled(false);
        read(80);
    }

    static String app(Context c, String kind) {
        Intent i = kind.equals("Calendar") ? Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR) : kind.equals("Music") ? Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
            : kind.equals("Alarm") ? new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS) : kind.equals("Search") ? new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")) : new Intent(android.provider.Settings.ACTION_SETTINGS);
        try {
            ResolveInfo r = c.getPackageManager().resolveActivity(i, 0);
            if (r != null && !"android".equals(r.activityInfo.packageName)) return r.activityInfo.packageName;
            List<ResolveInfo> l = c.getPackageManager().queryIntentActivities(i, 0);
            return l.isEmpty() ? null : l.get(0).activityInfo.packageName;
        } catch (RuntimeException e) { return null; }
    }

    /** What is playing now, or null. Android only tells this to an app that may read notifications. */
    private static MediaController playing(Context c) {
        if (!Flavor.FULL || Notes.live == null) return null;
        try { List<MediaController> l = c.getSystemService(MediaSessionManager.class).getActiveSessions(new ComponentName(c, Notes.class)); return l.isEmpty() ? null : l.get(0); } catch (RuntimeException e) { return null; }
    }

    void read(int charge) {
        String a = "", b = "";
        Date now = new Date();
        switch (kind) {
            case "Calendar": a = DateFormat.format("EEEE", now).toString(); b = DateFormat.format(Home.day(false), now).toString(); break;
            case "Alarm": {
                AlarmManager.AlarmClockInfo i = getContext().getSystemService(AlarmManager.class).getNextAlarmClock();
                a = i == null ? "No alarm" : DateFormat.getTimeFormat(getContext()).format(new Date(i.getTriggerTime()));
                b = i == null ? "Set one" : android.text.format.DateUtils.getRelativeTimeSpanString(i.getTriggerTime(), now.getTime(), android.text.format.DateUtils.DAY_IN_MILLIS).toString();
                break;
            }
            case "Music": {
                MediaController m = playing(getContext());
                MediaMetadata d = m == null ? null : m.getMetadata();
                CharSequence s = d == null ? null : d.getDescription().getTitle();
                PlaybackState q = m == null ? null : m.getPlaybackState();
                a = TextUtils.isEmpty(s) ? "Music" : s.toString();
                b = !Flavor.FULL ? "Open your player" : TextUtils.isEmpty(s) ? "Nothing playing" : q != null && q.getState() == PlaybackState.STATE_PLAYING ? "Playing" : "Paused";
                break;
            }
            case "Search": a = "Search"; b = "Ask the web"; break;
            default: a = charge + "%"; b = "Battery";
        }
        if (a.equals(top) && b.equals(low)) return;
        top = a; low = b;
        setContentDescription(kind + ", " + a + ", " + b);
        invalidate();
    }

    @Override public void setPressed(boolean on) { if (on != isPressed()) Ease.press(this, on, .96f); super.setPressed(on); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth() / U, h = getHeight() / U, s = small ? 34 : 40, fs = Math.min(1.1f, getResources().getConfiguration().fontScale), m = h / 2;
        back.fill = Style.high & 0xffffff | 0xe6000000;
        back.setBounds(0, 0, getWidth(), getHeight());
        back.draw(c);
        c.scale(U, U);
        Bitmap b = pkg == null ? null : Home.planetOf(pkg);
        /* The kept picture of a planet has room for its shadow round it. */
        if (b != null) { float r = s * 5 / 6; c.drawBitmap(b, new Rect(0, 0, b.getWidth(), b.getHeight()), new RectF(12 + s / 2 - r, m - r, 12 + s / 2 + r, m + r), p); }
        else {
            /* The app has no planet of its own, or there is no such app: the card's own symbol. */
            p.setColor(Style.ember);
            c.drawCircle(12 + s / 2, m, s / 2, p);
            p.setColor(-1);
            if (sign == null) { sign = getResources().getDrawable(Custom.sign(kind), null).mutate(); sign.setTint(-1); }
            float r = s * .29f;
            sign.setBounds(Math.round(12 + s / 2 - r), Math.round(m - r), Math.round(12 + s / 2 + r), Math.round(m + r));
            sign.draw(c);
        }
        float x = 12 + s + 10, room = w - x - 12;
        t.setTypeface(Style.firm);
        t.setTextSize(16 * fs);
        t.setColor(-1);
        float a = 16 * fs * 1.35f, z = 13 * fs * 1.35f, y = m - (a + z) / 2;
        c.drawText(TextUtils.ellipsize(top, t, room, TextUtils.TruncateAt.END).toString(), x, y + a / 2 - (t.ascent() + t.descent()) / 2, t);
        t.setTypeface(Style.plain);
        t.setTextSize(13 * fs);
        t.setColor(Style.muted);
        c.drawText(TextUtils.ellipsize(low, t, room, TextUtils.TruncateAt.END).toString(), x, y + a + z / 2 - (t.ascent() + t.descent()) / 2, t);
    }
}
