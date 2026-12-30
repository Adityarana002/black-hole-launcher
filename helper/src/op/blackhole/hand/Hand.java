package op.blackhole.hand;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Binder;
import android.os.Bundle;
import android.util.Log;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The few things Android only lets the system do. It listens to Black Hole and nobody else: the caller must be that app, signed with
 * that app's own key. There is no screen, nothing is stored, and passwords pass through without being written anywhere.
 */
public final class Hand extends ContentProvider {
    private static final String APP = "op.blackhole";
    private final Map<String, BluetoothDevice> near = new LinkedHashMap<>();
    private boolean hearing;

    @Override public boolean onCreate() { return true; }

    private void check() {
        Context c = getContext();
        PackageManager m = c.getPackageManager();
        String[] who = m.getPackagesForUid(Binder.getCallingUid());
        byte[] want = new byte[32];
        for (int i = 0; i < 32; i++) want[i] = (byte) Integer.parseInt(Key.CERT.substring(i * 2, i * 2 + 2), 16);
        if (who == null || who.length != 1 || !APP.equals(who[0]) || !m.hasSigningCertificate(APP, want, PackageManager.CERT_INPUT_SHA256)) throw new SecurityException("Only Black Hole may ask");
    }

    @Override public Bundle call(String what, String a, Bundle in) {
        check();
        long id = Binder.clearCallingIdentity();
        Bundle out = new Bundle();
        try { out.putBoolean("ok", run(what, a, in == null ? new Bundle() : in, out)); }
        catch (Throwable t) { Throwable r = t.getCause() != null ? t.getCause() : t; out.putBoolean("ok", false); out.putString("why", String.valueOf(r)); Log.w("BlackHoleHand", what + ": " + r); }
        finally { Binder.restoreCallingIdentity(id); }
        return out;
    }

    private static Object get(Object o, String m, Object... a) throws Exception {
        Class<?>[] t = new Class<?>[a.length];
        for (int i = 0; i < a.length; i++) t[i] = a[i] instanceof Boolean ? boolean.class : a[i] instanceof Integer ? int.class : a[i].getClass();
        return o.getClass().getMethod(m, t).invoke(o, a);
    }

    private boolean run(String what, String a, Bundle in, Bundle out) throws Exception {
        Context c = getContext();
        WifiManager w = c.getSystemService(WifiManager.class);
        switch (what) {
            case "hello": return true;
            case "close": return close(a);
            case "back": return back(a);
            case "flight": get(c.getSystemService(ConnectivityManager.class), "setAirplaneMode", "on".equals(a)); return true;
            case "data": get(c.getSystemService(android.telephony.TelephonyManager.class), "setDataEnabled", "on".equals(a)); return true;
            case "skin": return skin(c, "on".equals(a), in.getBoolean("swipes"));
            case "open": out.putStringArray("apps", apps()); return true;
            case "wifi": return wifi(w, out);
            case "scan": return w.startScan();
            case "join": return join(w, a, in.getString("pass"), in.getInt("lock"));
            case "forget": { for (WifiConfiguration k : w.getConfiguredNetworks()) if (a.equals(bare(k.SSID))) w.removeNetwork(k.networkId); return true; }
            case "hot": return hot(w, out);
            case "hotset": return hotset(c, "on".equals(a));
            case "hotname": return hotname(w, a, in.getString("pass"));
            case "bt": return bt(out);
            case "btscan": { BluetoothAdapter b = BluetoothAdapter.getDefaultAdapter(); hear(); if (a == null) { synchronized (near) { near.clear(); } if (b.isDiscovering()) b.cancelDiscovery(); return b.startDiscovery(); } return b.cancelDiscovery(); }
            case "btjoin": { BluetoothAdapter b = BluetoothAdapter.getDefaultAdapter(); BluetoothDevice d = b.getRemoteDevice(a); b.cancelDiscovery(); if (d.getBondState() != BluetoothDevice.BOND_BONDED) return d.createBond(); get(d, "connect"); return true; }
            case "btleave": get(BluetoothAdapter.getDefaultAdapter().getRemoteDevice(a), "disconnect"); return true;
            default: return false;
        }
    }

    /** The same as swiping an app away in Android's own list. Alarms and messages of the app keep working. */
    private boolean close(String pkg) throws Exception {
        if (pkg == null || pkg.equals(APP) || pkg.equals("android") || pkg.equals("com.android.systemui")) return false;
        Object m = Class.forName("android.app.ActivityTaskManager").getMethod("getInstance").invoke(null);
        List<?> l = (List<?>) m.getClass().getMethod("getRecentTasks", int.class, int.class, int.class).invoke(m, 100, 0, 0);
        boolean any = false;
        for (Object t : l) {
            Intent i = (Intent) t.getClass().getField("baseIntent").get(t);
            if (i == null || i.getComponent() == null || !pkg.equals(i.getComponent().getPackageName())) continue;
            any |= (Boolean) m.getClass().getMethod("removeTask", int.class).invoke(m, t.getClass().getField("taskId").getInt(t));
        }
        return any;
    }

    /** Brings an open app back on the screen where it was left, like Android's own list does. */
    private boolean back(String pkg) throws Exception {
        if (pkg == null) return false;
        Object m = Class.forName("android.app.ActivityTaskManager").getMethod("getInstance").invoke(null);
        for (Object t : (List<?>) m.getClass().getMethod("getRecentTasks", int.class, int.class, int.class).invoke(m, 30, 2, 0)) {
            Intent i = (Intent) t.getClass().getField("baseIntent").get(t);
            if (i == null || i.getComponent() == null || !pkg.equals(i.getComponent().getPackageName())) continue;
            Object s = Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
            Bundle how = android.app.ActivityOptions.makeCustomAnimation(getContext(), 0, 0).toBundle();
            int n = (Integer) Class.forName("android.app.IActivityTaskManager").getMethod("startActivityFromRecents", int.class, Bundle.class).invoke(s, t.getClass().getField("taskId").getInt(t), how);
            return n >= 0 && n < 100;
        }
        return false;
    }

    /** Makes Black Hole the home screen, or gives the phone back to Android's own launcher together with its swipes. */
    private boolean skin(Context c, boolean on, boolean swipes) throws Exception {
        String own = "com.android.launcher3";
        if (swipes) try { c.getPackageManager().setComponentEnabledSetting(new android.content.ComponentName(own, "com.android.quickstep.TouchInteractionService"), on ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED : PackageManager.COMPONENT_ENABLED_STATE_ENABLED, on ? 0 : PackageManager.DONT_KILL_APP); } catch (RuntimeException e) { Log.w("BlackHoleHand", "swipes: " + e); }
        android.app.role.RoleManager r = c.getSystemService(android.app.role.RoleManager.class);
        final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
        final boolean[] ok = {false};
        java.util.function.Consumer<Boolean> said = x -> { ok[0] = x; done.countDown(); };
        r.getClass().getMethod("addRoleHolderAsUser", String.class, String.class, int.class, android.os.UserHandle.class, java.util.concurrent.Executor.class, java.util.function.Consumer.class).invoke(r, android.app.role.RoleManager.ROLE_HOME, on ? APP : own, 0, android.os.Process.myUserHandle(), (java.util.concurrent.Executor) Runnable::run, said);
        done.await(6, java.util.concurrent.TimeUnit.SECONDS);
        return ok[0];
    }

    /** Which apps are open, the last one first. */
    private String[] apps() throws Exception {
        Object m = Class.forName("android.app.ActivityTaskManager").getMethod("getInstance").invoke(null);
        Set<String> l = new java.util.LinkedHashSet<>();
        for (Object t : (List<?>) m.getClass().getMethod("getRecentTasks", int.class, int.class, int.class).invoke(m, 30, 2, 0)) { Intent i = (Intent) t.getClass().getField("baseIntent").get(t); if (i != null && i.getComponent() != null) l.add(i.getComponent().getPackageName()); }
        return l.toArray(new String[0]);
    }

    private static String bare(String s) { return s != null && s.length() > 1 && s.startsWith("\"") && s.endsWith("\"") ? s.substring(1, s.length() - 1) : s; }

    /** 0 open, 1 password, 2 password (WPA3 only), 3 a company login, which needs Android's own page. */
    private static int lock(String k) { return k.contains("EAP") ? 3 : k.contains("PSK") || k.contains("WEP") ? 1 : k.contains("SAE") ? 2 : 0; }

    private boolean wifi(WifiManager w, Bundle out) {
        WifiInfo now = w.getConnectionInfo();
        String on = now != null && now.getNetworkId() != -1 ? bare(now.getSSID()) : null;
        boolean ready = now != null && now.getIpAddress() != 0;
        Set<String> kept = new HashSet<>();
        for (WifiConfiguration k : w.getConfiguredNetworks()) kept.add(bare(k.SSID));
        Map<String, ScanResult> best = new LinkedHashMap<>();
        List<ScanResult> all = new ArrayList<>(w.getScanResults());
        all.sort((x, y) -> y.level - x.level);
        for (ScanResult r : all) if (r.SSID != null && !r.SSID.isEmpty() && !best.containsKey(r.SSID)) best.put(r.SSID, r);
        List<String> names = new ArrayList<>();
        if (on != null) names.add(on);
        for (String n : best.keySet()) if (!n.equals(on) && kept.contains(n)) names.add(n);
        for (String n : best.keySet()) if (!n.equals(on) && !kept.contains(n)) names.add(n);
        int n = Math.min(24, names.size());
        int[] bars = new int[n], locks = new int[n];
        boolean[] known = new boolean[n];
        for (int i = 0; i < n; i++) {
            ScanResult r = best.get(names.get(i));
            bars[i] = WifiManager.calculateSignalLevel(r != null ? r.level : now.getRssi(), 4);
            locks[i] = r != null ? lock(r.capabilities) : 1;
            known[i] = kept.contains(names.get(i));
        }
        out.putStringArray("names", names.subList(0, n).toArray(new String[0]));
        out.putIntArray("bars", bars);
        out.putIntArray("locks", locks);
        out.putBooleanArray("known", known);
        out.putString("on", ready ? on : null);
        out.putString("joining", ready ? null : on);
        return true;
    }

    private boolean join(WifiManager w, String name, String pass, int lock) throws Exception {
        int id = -1;
        for (WifiConfiguration k : w.getConfiguredNetworks()) if (name.equals(bare(k.SSID))) id = k.networkId;
        if (pass != null || id == -1) {
            WifiConfiguration k = new WifiConfiguration();
            k.SSID = "\"" + name + "\"";
            if (lock == 0) k.setSecurityParams(WifiConfiguration.SECURITY_TYPE_OPEN);
            else { if (pass == null || pass.length() < 8) return false; k.setSecurityParams(lock == 2 ? WifiConfiguration.SECURITY_TYPE_SAE : WifiConfiguration.SECURITY_TYPE_PSK); k.preSharedKey = "\"" + pass + "\""; }
            int to = w.addNetwork(k);
            if (to != -1) id = to;
        }
        if (id == -1) return false;
        w.getClass().getMethod("connect", int.class, Class.forName("android.net.wifi.WifiManager$ActionListener")).invoke(w, id, null);
        return true;
    }

    private boolean hot(WifiManager w, Bundle out) throws Exception {
        int s = (Integer) get(w, "getWifiApState");
        out.putBoolean("on", s == 13);
        out.putBoolean("busy", s == 12 || s == 10);
        Object k = get(w, "getSoftApConfiguration");
        out.putString("name", (String) get(k, "getSsid"));
        out.putString("pass", (String) get(k, "getPassphrase"));
        return true;
    }

    private int turn;
    private boolean hadWifi;

    private boolean hotset(Context c, boolean on) throws Exception {
        turn++;
        WifiManager w = c.getSystemService(WifiManager.class);
        if (on) { hadWifi = android.provider.Settings.Global.getInt(c.getContentResolver(), "wifi_on", 0) != 0; share(c, turn, true); return true; }
        get(c.getSystemService("tethering"), "stopTethering", 0);
        /* Android gives Wi-Fi back by itself on most phones, but not on all. */
        if (hadWifi) new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> { if (!w.isWifiEnabled()) w.setWifiEnabled(true); }, 2500);
        hadWifi = false;
        return true;
    }

    /** Right after flight mode or a Wi-Fi switch the radio is still busy and the first try can fail, so it gets a second one. */
    private void share(Context c, int mine, boolean again) throws Exception {
        Object t = c.getSystemService("tethering");
        Class<?> back = Class.forName("android.net.TetheringManager$StartTetheringCallback");
        Object said = Proxy.newProxyInstance(back.getClassLoader(), new Class<?>[]{back}, (p, m, a) -> { if (m.getName().equals("onTetheringFailed")) {
                Log.w("BlackHoleHand", "hotspot failed " + a[0]);
                android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
                h.postDelayed(() -> { if (mine == turn && hadWifi) c.getSystemService(WifiManager.class).setWifiEnabled(true); }, 600);
                h.postDelayed(() -> {
                    if (mine != turn) return;
                    if (again) try { share(c, mine, false); return; } catch (Exception e) { Log.w("BlackHoleHand", "hotspot: " + e); }
                }, 6000);
            } return m.getName().equals("hashCode") ? (Object) 1 : m.getName().equals("equals") ? (Object) (p == a[0]) : null; });
        t.getClass().getMethod("startTethering", int.class, java.util.concurrent.Executor.class, back).invoke(t, 0, c.getMainExecutor(), said);
    }

    private boolean hotname(WifiManager w, String name, String pass) throws Exception {
        if (name == null || name.isEmpty() || name.getBytes("UTF-8").length > 32 || pass == null || pass.length() < 8 || pass.length() > 63) return false;
        Object old = get(w, "getSoftApConfiguration");
        Class<?> k = Class.forName("android.net.wifi.SoftApConfiguration$Builder");
        Object b = k.getConstructor(old.getClass()).newInstance(old);
        k.getMethod("setSsid", String.class).invoke(b, name);
        k.getMethod("setPassphrase", String.class, int.class).invoke(b, pass, 1);
        Object n = k.getMethod("build").invoke(b);
        return (Boolean) w.getClass().getMethod("setSoftApConfiguration", n.getClass()).invoke(w, n);
    }

    private void hear() {
        if (hearing) return;
        hearing = true;
        getContext().registerReceiver(new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE); if (d != null) synchronized (near) { near.put(d.getAddress(), d); } }
        }, new IntentFilter(BluetoothDevice.ACTION_FOUND));
    }

    private boolean bt(Bundle out) throws Exception {
        BluetoothAdapter b = BluetoothAdapter.getDefaultAdapter();
        List<BluetoothDevice> l = new ArrayList<>(b.getBondedDevices());
        int mine = l.size();
        synchronized (near) { for (BluetoothDevice d : near.values()) if (!l.contains(d) && d.getName() != null) l.add(d); }
        int n = Math.min(24, l.size());
        String[] names = new String[n], at = new String[n];
        int[] state = new int[n], charge = new int[n];
        for (int i = 0; i < n; i++) {
            BluetoothDevice d = l.get(i);
            names[i] = d.getName() == null ? "Unnamed device" : d.getName();
            at[i] = d.getAddress();
            /* 0 new, 1 pairing, 2 paired, 3 connected */
            state[i] = i < mine ? (Boolean) get(d, "isConnected") ? 3 : 2 : d.getBondState() == BluetoothDevice.BOND_BONDING ? 1 : 0;
            charge[i] = state[i] == 3 ? (Integer) get(d, "getBatteryLevel") : -1;
        }
        out.putStringArray("names", names);
        out.putStringArray("at", at);
        out.putIntArray("state", state);
        out.putIntArray("charge", charge);
        out.putBoolean("looking", b.isDiscovering());
        return true;
    }

    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
