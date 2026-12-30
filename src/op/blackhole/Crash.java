package op.blackhole;

import android.content.Context;
import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;

/** Remembers the last crash on the phone itself, so it can go into the feedback text if the user sends one. */
final class Crash {
    private static boolean on;

    static void watch(Context c) {
        if (on) return;
        on = true;
        File f = new File(c.getApplicationContext().getFilesDir(), "crash.txt");
        Thread.UncaughtExceptionHandler was = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try (PrintWriter w = new PrintWriter(f, "UTF-8")) { StringWriter s = new StringWriter(); e.printStackTrace(new PrintWriter(s)); String x = s.toString(); w.print(new java.util.Date() + "\n" + (x.length() > 2500 ? x.substring(0, 2500) : x)); } catch (Exception x) { /* nothing more to do */ }
            android.util.Log.e("BlackHole", "crash", e);
            /* When a Home app is reported as crashed, Android takes away its place as the default one and asks "Select a Home app".
             * So it just ends and Android opens it again at once. Only when it keeps crashing does Android get told, so the user is never stuck in a loop. */
            android.content.SharedPreferences p = Style.prefs(c.getApplicationContext());
            long now = System.currentTimeMillis(), first = p.getLong("crash at", 0);
            int n = now - first < 60000 && now >= first ? p.getInt("crashes", 0) + 1 : 1;
            p.edit().putLong("crash at", n == 1 ? now : first).putInt("crashes", n).commit();
            if (n > 4 && was != null) { was.uncaughtException(t, e); return; }
            android.os.Process.killProcess(android.os.Process.myPid());
            System.exit(10);
        });
    }

    static String read(Context c) {
        File f = new File(c.getFilesDir(), "crash.txt");
        if (!f.exists()) return "No crashes";
        try { return "Last crash: " + new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8"); } catch (java.io.IOException e) { return ""; }
    }
}
