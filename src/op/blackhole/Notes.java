package op.blackhole;

import android.app.KeyguardManager;
import android.app.Notification;
import android.content.Context;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Hears about notifications. It keeps nothing: the list is asked for fresh each time it is shown. */
public final class Notes extends NotificationListenerService {
    static Notes live;
    static Runnable changed;

    @Override public void onListenerConnected() { live = this; for (StatusBarNotification s : list()) seen.add(s.getKey()); tell(); }

    @Override public void onListenerDisconnected() { live = null; tell(); }

    @Override public void onDestroy() { super.onDestroy(); live = null; }

    private final java.util.Set<String> seen = new java.util.HashSet<>();

    @Override public void onNotificationPosted(StatusBarNotification n) {
        Home h = Home.live;
        boolean news = n.isClearable() && (n.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) == 0 && seen.add(n.getKey());
        if (news && h != null) h.comet(n.getPackageName());
        pops(n);
        tell();
    }

    private final java.util.Set<String> known = new java.util.HashSet<>();

    private void pops(StatusBarNotification n) {
        Notification x = n.getNotification();
        if (!known.add(n.getKey()) && (x.flags & Notification.FLAG_ONLY_ALERT_ONCE) != 0 || (x.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        Ranking r = new Ranking();
        if (getCurrentRanking().getRanking(n.getKey(), r) && r.getImportance() >= android.app.NotificationManager.IMPORTANCE_HIGH && r.matchesInterruptionFilter()) Bar.aside(n.getKey(), x.fullScreenIntent != null);
    }

    @Override public void onNotificationRemoved(StatusBarNotification n) { seen.remove(n.getKey()); known.remove(n.getKey()); Bar.gone(n.getKey()); tell(); }

    private static void tell() { Runnable r = changed; if (r != null) r.run(); Lock l = Lock.live; if (l != null) l.notes(); Home h = Home.live; if (h != null) h.notes(); Bar.tell(); }

    static List<StatusBarNotification> list() {
        List<StatusBarNotification> o = new ArrayList<>();
        Notes n = live;
        if (n == null) return o;
        StatusBarNotification[] all;
        try { all = n.getActiveNotifications(); } catch (RuntimeException e) { return o; }
        if (all == null) return o;
        List<String> order = new ArrayList<>();
        try { Collections.addAll(order, n.getCurrentRanking().getOrderedKeys()); } catch (RuntimeException e) { /* newest first will do */ }
        java.util.Set<String> kids = new java.util.HashSet<>();
        for (StatusBarNotification s : all) if ((s.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) == 0) kids.add(s.getGroupKey());
        for (StatusBarNotification s : all) {
            Notification x = s.getNotification();
            if ((x.flags & Notification.FLAG_GROUP_SUMMARY) != 0 && kids.contains(s.getGroupKey())) continue;
            if (title(s).isEmpty() && text(s, false).isEmpty()) continue;
            o.add(s);
        }
        o.sort((a, b) -> { int i = order.indexOf(a.getKey()), j = order.indexOf(b.getKey()); return i != j ? Integer.compare(i < 0 ? 999 : i, j < 0 ? 999 : j) : Long.compare(b.getPostTime(), a.getPostTime()); });
        return o;
    }

    /** The app's plain one-colour sign, in white. */
    static android.graphics.drawable.Drawable small(Context c, StatusBarNotification s) {
        try { android.graphics.drawable.Icon i = s.getNotification().getSmallIcon(); android.graphics.drawable.Drawable d = i == null ? null : i.loadDrawable(c); if (d != null) { d = d.mutate(); d.setTint(-1); } return d; } catch (RuntimeException | OutOfMemoryError e) { return null; }
    }

    /** The app's planet, or for parts of the phone that have none, their sign on a dark moon. */
    static android.graphics.drawable.Drawable face(Context c, StatusBarNotification s) {
        android.graphics.Bitmap b = Home.planetOf(s.getPackageName());
        if (b != null) return new android.graphics.drawable.BitmapDrawable(c.getResources(), android.graphics.Bitmap.createBitmap(b, b.getWidth() / 5, b.getHeight() / 5, b.getWidth() * 3 / 5, b.getHeight() * 3 / 5));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{0xff4a4340, 0xff1a1614});
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        android.graphics.drawable.Drawable d = small(c, s);
        if (d == null) { d = c.getResources().getDrawable(R.drawable.i_bell, null).mutate(); d.setTint(-1); }
        final android.graphics.drawable.Drawable in = d;
        return new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{g, in}) { @Override protected void onBoundsChange(android.graphics.Rect r) { g.setBounds(r); int e = r.width() / 4; in.setBounds(r.left + e, r.top + e, r.right - e, r.bottom - e); } };
    }

    /** The colour its card gets, from the planet. */
    static int tone(StatusBarNotification s) {
        android.graphics.Bitmap b = Home.planetOf(s.getPackageName());
        if (b == null) return s.getNotification().color != 0 ? s.getNotification().color : 0xff8a807a;
        android.graphics.Bitmap one = android.graphics.Bitmap.createScaledBitmap(android.graphics.Bitmap.createBitmap(b, b.getWidth() / 4, b.getHeight() / 4, b.getWidth() / 2, b.getHeight() / 2), 1, 1, true);
        float[] h = new float[3];
        android.graphics.Color.colorToHSV(one.getPixel(0, 0) | 0xff000000, h);
        h[2] = Math.max(.75f, h[2]);
        return android.graphics.Color.HSVToColor(h);
    }

    static String title(StatusBarNotification s) { CharSequence t = s.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE); return t == null ? "" : t.toString().trim(); }

    static String text(StatusBarNotification s, boolean all) {
        android.os.Bundle e = s.getNotification().extras;
        CharSequence t = all ? e.getCharSequence(Notification.EXTRA_BIG_TEXT) : null;
        if (t == null && all) { CharSequence[] l = e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES); if (l != null && l.length > 0) { StringBuilder b = new StringBuilder(); for (CharSequence c : l) b.append(b.length() > 0 ? "\n" : "").append(c); t = b; } }
        if (t == null) t = e.getCharSequence(Notification.EXTRA_TEXT);
        return t == null ? "" : t.toString().trim();
    }

    /** While the phone is locked with a PIN, pattern, password, finger or face, the words stay hidden. */
    static boolean hush(Context c, StatusBarNotification s) { KeyguardManager k = c.getSystemService(KeyguardManager.class); return k != null && k.isDeviceLocked() && s.getNotification().visibility != Notification.VISIBILITY_PUBLIC; }

    static String app(Context c, StatusBarNotification s) { try { android.content.pm.PackageManager p = c.getPackageManager(); return p.getApplicationLabel(p.getApplicationInfo(s.getPackageName(), 0)).toString(); } catch (android.content.pm.PackageManager.NameNotFoundException e) { return "App"; } }
}
