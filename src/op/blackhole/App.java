package op.blackhole;

import android.content.ComponentName;
import android.graphics.Bitmap;

/** One app on the phone, and the planet that stands for it. */
final class App {
    String key, label;
    ComponentName name;
    /** Whose app it is when it is a work app or a second copy, or null for the phone's own. */
    android.os.UserHandle user;
    /** A work app: it has its own view in the drawer, where it is called by its plain name. */
    boolean work;
    /** Work is switched off, so it can't be opened now. */
    boolean paused;
    String plain;
    long stamp;
    Look look;
    /** The app's own logo without its background, ready to be carved. */
    Bitmap logo;
    /** The finished planet for the drawer. place says where it was lit for. */
    Bitmap planet;
    int place = -1;
}
