package op.blackhole;

import android.accessibilityservice.AccessibilityService;
import android.app.NotificationManager;
import android.bluetooth.BluetoothAdapter;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;

/** Every quick setting: what it is called, whether it is on, and what a tap does. A tile that can't switch something itself opens Android's page for it. */
final class Switches {
    static final int OFF = 0, ON = 1, PAGE = 2, NONE = 3;
    static final class Tile { final String id, name, small, page; final int icon; Tile(String id, String name, String small, int icon, String page) { this.id = id; this.name = name; this.small = small; this.icon = icon; this.page = page; } }

    static final Tile[] ALL = {
        new Tile("wifi", "Wi-Fi", "Wi-Fi", R.drawable.i_wifi, "android.settings.panel.action.INTERNET_CONNECTIVITY"), new Tile("data", "Mobile data", "Data", R.drawable.i_data, "android.settings.NETWORK_OPERATOR_SETTINGS"),
        new Tile("bt", "Bluetooth", "Bluetooth", R.drawable.i_bt, Settings.ACTION_BLUETOOTH_SETTINGS), new Tile("torch", "Torch", "Torch", R.drawable.i_torch, null),
        new Tile("quiet", "Quiet", "Quiet", R.drawable.i_quiet, "android.settings.ZEN_MODE_SETTINGS"), new Tile("flight", "Flight", "Flight", R.drawable.i_flight, Settings.ACTION_AIRPLANE_MODE_SETTINGS),
        new Tile("place", "Location", "Location", R.drawable.i_place, Settings.ACTION_LOCATION_SOURCE_SETTINGS), new Tile("hotspot", "Hotspot", "Hotspot", R.drawable.i_hotspot, "android.settings.TETHER_SETTINGS"),
        new Tile("rotate", "Auto-rotate", "Rotate", R.drawable.i_rotate, Settings.ACTION_DISPLAY_SETTINGS), new Tile("saver", "Battery saver", "Saver", R.drawable.i_saver, Settings.ACTION_BATTERY_SAVER_SETTINGS),
        new Tile("night", "Night light", "Night", R.drawable.i_night, "android.settings.NIGHT_DISPLAY_SETTINGS"), new Tile("cast", "Cast", "Cast", R.drawable.i_cast, Settings.ACTION_CAST_SETTINGS),
        new Tile("buzz", "Vibrate", "Vibrate", R.drawable.i_vibrate, Settings.ACTION_SOUND_SETTINGS), new Tile("shot", "Screenshot", "Capture", R.drawable.i_photo, null),
        new Tile("lock", "Lock now", "Lock", R.drawable.i_lock, null), new Tile("power", "Power menu", "Power", R.drawable.i_power, null),
        new Tile("open", "Open apps", "Open apps", R.drawable.i_grid, null), new Tile("gear", "Settings", "Settings", R.drawable.i_gear, Settings.ACTION_SETTINGS),
        new Tile("panel", "Android's panel", "Android", R.drawable.i_tiles, null)};
    /** These could hide a stolen phone or give something away, so while it is locked they ask you to unlock first. */
    static final java.util.Set<String> GUARDED = new java.util.HashSet<>(java.util.Arrays.asList("wifi", "data", "flight", "place", "hotspot", "cast", "gear", "open", "bt", "panel"));

    private final Context c;
    private final CameraManager cam;
    private String lamp;
    /** The hotspot takes a few seconds, so until then the tile shows what you asked for. */
    private static int hot;
    private static long hotAt;
    private static boolean torch;
    private Runnable changed = () -> { };
    private final CameraManager.TorchCallback light = new CameraManager.TorchCallback() {
        @Override public void onTorchModeChanged(String id, boolean on) { if (id.equals(lamp)) { torch = on; changed.run(); } }
    };

    Switches(Context c) {
        /* Android 13's camera manager never lets go of the screen that asked for it, so the whole app asks, once. */
        c = c.getApplicationContext();
        this.c = c;
        cam = c.getSystemService(CameraManager.class);
        try { for (String id : cam.getCameraIdList()) { CameraCharacteristics k = cam.getCameraCharacteristics(id); if (Boolean.TRUE.equals(k.get(CameraCharacteristics.FLASH_INFO_AVAILABLE)) && (lamp == null || Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK).equals(k.get(CameraCharacteristics.LENS_FACING)))) lamp = id; } } catch (CameraAccessException | RuntimeException e) { lamp = null; }
    }

    void watch(Runnable r) { changed = r; try { cam.registerTorchCallback(light, new Handler(Looper.getMainLooper())); } catch (RuntimeException e) { /* no camera */ } }

    void rest() { changed = () -> { }; try { cam.unregisterTorchCallback(light); } catch (RuntimeException e) { /* never started */ } }

    static Tile find(String id) { for (Tile t : ALL) if (t.id.equals(id)) return t; return null; }

    private int secure(String k) { return Settings.Secure.getInt(c.getContentResolver(), k, 0); }

    private int global(String k) { return Settings.Global.getInt(c.getContentResolver(), k, 0); }

    int state(String id) {
        try {
            switch (id) {
                case "wifi": { int s = c.getApplicationContext().getSystemService(WifiManager.class).getWifiState(); return s == WifiManager.WIFI_STATE_ENABLED || s == WifiManager.WIFI_STATE_ENABLING ? ON : OFF; }
                case "bt": { BluetoothAdapter b = BluetoothAdapter.getDefaultAdapter(); if (b == null) return NONE; int s = b.getState(); return s == BluetoothAdapter.STATE_ON || s == BluetoothAdapter.STATE_TURNING_ON ? ON : OFF; }
                case "torch": return lamp == null ? NONE : torch ? ON : OFF;
                case "data": return global("airplane_mode_on") != 0 ? NONE : c.getSystemService(android.telephony.TelephonyManager.class).getSimState() == android.telephony.TelephonyManager.SIM_STATE_ABSENT ? NONE : global("mobile_data") != 0 ? ON : OFF;
                case "quiet": return c.getSystemService(NotificationManager.class).getCurrentInterruptionFilter() > NotificationManager.INTERRUPTION_FILTER_ALL ? ON : OFF;
                case "flight": return global("airplane_mode_on") != 0 ? ON : OFF;
                case "place": return secure("location_mode") != 0 ? ON : OFF;
                case "rotate": return Settings.System.getInt(c.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) != 0 ? ON : OFF;
                case "saver": return global("low_power") != 0 ? ON : OFF;
                case "night": return secure("night_display_activated") != 0 ? ON : OFF;
                case "buzz": return c.getSystemService(AudioManager.class).getRingerMode() == AudioManager.RINGER_MODE_VIBRATE ? ON : OFF;
                case "hotspot": { if (!Hand.here(c)) return PAGE; if (SystemClock.uptimeMillis() - hotAt < 4000) return hot; Intent i = c.registerReceiver(null, new android.content.IntentFilter("android.net.conn.TETHER_STATE_CHANGED")); java.util.List<String> l = i == null ? null : i.getStringArrayListExtra("tetherArray"); if (l != null) for (String s : l) if (s.matches("(wlan|ap|softap|swlan).*")) return ON; return OFF; }
                default: return PAGE;
            }
        } catch (RuntimeException e) { return PAGE; }
    }

    String words(String id, int s) {
        if (s == NONE) return id.equals("data") ? global("airplane_mode_on") != 0 ? "Not now" : "No SIM" : "Not here";
        if (s == PAGE) return "Open";
        if (id.equals("wifi") && s == ON) {
            try { ConnectivityManager m = c.getSystemService(ConnectivityManager.class); NetworkCapabilities n = m.getNetworkCapabilities(m.getActiveNetwork()); return n != null && n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "Connected" : "On"; } catch (RuntimeException e) { return "On"; }
        }
        if (id.equals("saver") && s == ON && !c.getSystemService(android.os.PowerManager.class).isPowerSaveMode()) return "After charging";
        return s == ON ? "On" : "Off";
    }

    /** Four small facts for the card of a tile, as pairs. Only what Android tells without asking where the phone is. */
    String[] facts(String id) {
        try {
            if (id.equals("wifi")) {
                WifiManager w = c.getSystemService(WifiManager.class);
                android.net.wifi.WifiInfo i = w.getConnectionInfo();
                if (i == null || i.getNetworkId() == -1 && i.getLinkSpeed() <= 0) return new String[0];
                int n = WifiManager.calculateSignalLevel(i.getRssi(), 4);
                String lock = "Not told";
                if (android.os.Build.VERSION.SDK_INT >= 31) switch (i.getCurrentSecurityType()) { case 0: lock = "None"; break; case 1: lock = "WEP, weak"; break; case 2: lock = "WPA2"; break; case 4: lock = "WPA3"; break; default: }
                return new String[]{"Signal", n > 2 ? "Strong" : n > 1 ? "Good" : "Weak", "Speed", i.getLinkSpeed() + " Mbps", "Security", lock, "Band", i.getFrequency() > 5900 ? "6 GHz" : i.getFrequency() > 4000 ? "5 GHz" : "2.4 GHz"};
            }
            if (id.equals("data")) {
                android.telephony.TelephonyManager t = c.getSystemService(android.telephony.TelephonyManager.class);
                int n = android.os.Build.VERSION.SDK_INT >= 28 && t.getSignalStrength() != null ? t.getSignalStrength().getLevel() : 0;
                return new String[]{"Signal", n > 2 ? "Strong" : n > 1 ? "Good" : "Weak", "Network", t.getNetworkOperatorName().isEmpty() ? "None" : t.getNetworkOperatorName(), "Country", t.getNetworkCountryIso().toUpperCase(java.util.Locale.ROOT), "Roaming", t.isNetworkRoaming() ? "On" : "Off"};
            }
        } catch (RuntimeException e) { /* not told here */ }
        return new String[0];
    }

    /** What has been paired before. */
    String[][] devices() {
        java.util.List<String[]> l = new java.util.ArrayList<>();
        try { for (android.bluetooth.BluetoothDevice d : BluetoothAdapter.getDefaultAdapter().getBondedDevices()) l.add(new String[]{d.getName() == null ? "Unnamed device" : d.getName(), "Paired"}); } catch (RuntimeException e) { /* not told here */ }
        return l.toArray(new String[0][]);
    }

    /** Gives true when it switched right here, and false when a page or a menu opens, so the panel should close. */
    boolean tap(String id, AccessibilityService s) {
        boolean on = state(id) == ON;
        ContentResolver r = c.getContentResolver();
        try {
            switch (id) {
                case "wifi": if (c.getApplicationContext().getSystemService(WifiManager.class).setWifiEnabled(!on)) return true; break;
                case "bt": { BluetoothAdapter b = BluetoothAdapter.getDefaultAdapter(); if (b != null && (on ? b.disable() : b.enable())) return true; break; }
                case "torch": if (lamp != null) cam.setTorchMode(lamp, !on); return true;
                case "quiet": { NotificationManager n = c.getSystemService(NotificationManager.class); if (!n.isNotificationPolicyAccessGranted()) { page(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS); return false; } n.setInterruptionFilter(on ? NotificationManager.INTERRUPTION_FILTER_ALL : NotificationManager.INTERRUPTION_FILTER_PRIORITY); return true; }
                case "flight": if (!Hand.here(c)) break; Hand.ask(c, "flight", on ? "off" : "on", null, null); return true;
                case "hotspot": if (!Hand.here(c)) break; hot = on ? OFF : ON; hotAt = SystemClock.uptimeMillis(); Hand.ask(c, "hotset", on ? "off" : "on", null, null); return true;
                case "data": if (!Hand.here(c)) break; Hand.ask(c, "data", on ? "off" : "on", null, null); return true;
                case "place": Settings.Secure.putInt(r, "location_mode", on ? 0 : 3); return true;
                case "rotate": if (!Settings.System.canWrite(c)) { page(Settings.ACTION_MANAGE_WRITE_SETTINGS); return false; } Settings.System.putInt(r, Settings.System.ACCELEROMETER_ROTATION, on ? 0 : 1); return true;
                case "saver": Settings.Global.putInt(r, "low_power", on ? 0 : 1); return true;
                case "night": Settings.Secure.putInt(r, "night_display_activated", on ? 0 : 1); return true;
                case "buzz": c.getSystemService(AudioManager.class).setRingerMode(on ? AudioManager.RINGER_MODE_NORMAL : AudioManager.RINGER_MODE_VIBRATE); return true;
                case "shot": new Handler(Looper.getMainLooper()).postDelayed(() -> { if (s != null) s.performGlobalAction(9); }, 550); return false;
                case "lock": if (s != null) s.performGlobalAction(8); return false;
                case "power": if (s != null) s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG); return false;
                case "panel": new Handler(Looper.getMainLooper()).postDelayed(() -> { if (s != null) s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS); }, 300); return false;
                case "open": c.startActivity(new Intent(c, Recent.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return false;
                default:
            }
        } catch (SecurityException e) { /* this phone wants it done on its own page */ } catch (RuntimeException | CameraAccessException e) { return true; }
        Tile t = find(id);
        if (t != null && t.page != null) page(t.page);
        return false;
    }

    void page(String action) {
        Intent i = new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (action.equals(Settings.ACTION_MANAGE_WRITE_SETTINGS)) i.setData(android.net.Uri.parse("package:" + c.getPackageName()));
        try { c.startActivity(i); } catch (RuntimeException e) { try { c.startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException f) { /* no settings app */ } }
    }

    /* The eye sees dark steps far better than bright ones, so the ring is not in a straight line with the lamp. The bottom is 10 of 255: lower turns this phone's screen off. */
    static final int FLOOR = 10;

    float bright() { int v = Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128); return (float) Math.pow(Geo.clamp((v - FLOOR) / (255f - FLOOR), 0, 1), 1 / 2.2); }

    boolean bright(float p) {
        if (!Settings.System.canWrite(c)) return false;
        ContentResolver r = c.getContentResolver();
        Settings.System.putInt(r, Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
        return Settings.System.putInt(r, Settings.System.SCREEN_BRIGHTNESS, FLOOR + Math.round((255 - FLOOR) * (float) Math.pow(Geo.clamp(p, 0, 1), 2.2)));
    }
}
