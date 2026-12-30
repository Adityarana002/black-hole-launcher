package op.blackhole;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** The small helper that may do what Android only lets the system do. Without it everything still works, only through Android's own pages. */
final class Hand {
    private static final Uri AT = Uri.parse("content://op.blackhole.hand");
    private static final Executor WORK = Executors.newSingleThreadExecutor();
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static long looked;
    private static boolean there;

    private Hand() { }

    /** It must be signed by the phone's own system. Wi-Fi passwords go through it, so an app that only took its name gets nothing. */
    static synchronized boolean here(Context c) {
        long t = SystemClock.uptimeMillis();
        if (looked == 0 || t - looked > 10000) { looked = t; there = Flavor.FULL && c.getPackageManager().checkSignatures("android", "op.blackhole.hand") == android.content.pm.PackageManager.SIGNATURE_MATCH; }
        return there;
    }

    /** then gets the answer on the main thread, or null when the helper didn't answer. */
    static void ask(Context c, String what, String a, Bundle in, Consumer<Bundle> then) {
        final Context app = c.getApplicationContext();
        WORK.execute(() -> {
            Bundle b = null;
            try { if (here(app)) b = app.getContentResolver().call(AT, what, a, in); } catch (RuntimeException e) { /* not there */ }
            final Bundle r = b;
            if (then != null) UI.post(() -> then.accept(r));
        });
    }

    static boolean ok(Bundle b) { return b != null && b.getBoolean("ok"); }
}
