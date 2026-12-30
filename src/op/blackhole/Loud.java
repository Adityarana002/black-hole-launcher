package op.blackhole;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

/** The volume slider at the right edge. A button under it fetches the ring and the alarm volume. In a call, or while an app uses the camera, the keys stay with Android and the app. */
final class Loud extends View {
    private static final int[] WHICH = {AudioManager.STREAM_MUSIC, AudioManager.STREAM_RING, AudioManager.STREAM_ALARM};
    private static final int[] SIGN = {R.drawable.i_volume, R.drawable.i_bell, R.drawable.i_alarm};
    private static final int WIDE = 56 * 3 + 16 + 12 + 24, HIGH = 236;
    private final Shade shade;
    private final WindowManager wm;
    private final AudioManager am;
    private final float U;
    private final Geo geo;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable[] icon = new Drawable[5];
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final float[] v = new float[3];
    private final Path cut = new Path();
    private boolean up, wide, camera, small = true;
    private float in, inV, out, outV;
    private int held = -1, hold;
    private float y0, v0;
    private long last;
    private final Runnable away = this::hush;
    private final CameraManager.AvailabilityCallback eye = new CameraManager.AvailabilityCallback() {
        private final java.util.Set<String> busy = new java.util.HashSet<>();
        @Override public void onCameraAvailable(String id) { busy.remove(id); camera = !busy.isEmpty(); }
        @Override public void onCameraUnavailable(String id) { busy.add(id); camera = true; }
    };

    Loud(Shade s, WindowManager wm, Geo geo, float U) {
        super(s);
        shade = s; this.wm = wm; this.geo = geo; this.U = U;
        am = s.getSystemService(AudioManager.class);
        int[] r = {SIGN[0], SIGN[1], SIGN[2], R.drawable.i_mute, R.drawable.i_sliders};
        for (int i = 0; i < 5; i++) icon[i] = s.getResources().getDrawable(r[i], null).mutate();
        setContentDescription("Volume");
        try { if (s.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) s.getSystemService(CameraManager.class).registerAvailabilityCallback(eye, ui); } catch (RuntimeException e) { /* then the camera isn't noticed */ }
    }

    void stop() { ui.removeCallbacksAndMessages(null); try { shade.getSystemService(CameraManager.class).unregisterAvailabilityCallback(eye); } catch (RuntimeException e) { /* was never on */ } gone(); }

    /** True when the key was ours. */
    boolean key(KeyEvent e, boolean awake) {
        int k = e.getKeyCode();
        if (k != KeyEvent.KEYCODE_VOLUME_UP && k != KeyEvent.KEYCODE_VOLUME_DOWN) return false;
        int d = k == KeyEvent.KEYCODE_VOLUME_UP ? 1 : -1;
        if (e.getAction() == KeyEvent.ACTION_UP) { boolean mine = hold != 0; hold = 0; ui.removeCallbacks(again); return mine; }
        if (!awake || camera || am.getMode() != AudioManager.MODE_NORMAL) return false;
        hold = d;
        turn(d);
        ui.removeCallbacks(again);
        ui.postDelayed(again, 420);
        return true;
    }

    /** Android sends a held key only once to us, so the repeats are ours to make. */
    private final Runnable again = new Runnable() { @Override public void run() { if (hold == 0) return; turn(hold); ui.postDelayed(this, 70); } };

    private void turn(int d) {
        try { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, d > 0 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, 0); } catch (RuntimeException e) { /* not allowed now */ }
        show();
    }

    private void read() { for (int i = 0; i < 3; i++) if (i != held) { int m = Math.max(1, am.getStreamMaxVolume(WHICH[i])); v[i] = am.getStreamVolume(WHICH[i]) / (float) m; } }

    private void show() {
        read();
        if (!isAttachedToWindow()) {
            in = inV = out = outV = 0; wide = false; small = true;
            try { wm.addView(this, place()); } catch (RuntimeException e) { return; }
        }
        up = true;
        stay();
        invalidate();
    }

    private void stay() { ui.removeCallbacks(away); ui.postDelayed(away, 2600); }

    private void hush() { if (held >= 0) { stay(); return; } up = false; wide = false; invalidate(); }

    private void gone() { if (isAttachedToWindow()) try { wm.removeViewImmediate(this); } catch (RuntimeException e) { /* already gone */ } }

    /** Only as wide as what shows, so the app beside it can still be touched. */
    private WindowManager.LayoutParams place() {
        WindowManager.LayoutParams q = shade.window(Math.round((HIGH + 24) * U), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH);
        q.width = Math.round((small ? 56 + 24 : WIDE) * U);
        q.gravity = Gravity.TOP | Gravity.RIGHT;
        q.y = Math.round((geo.cy - 115 - 12) * U);
        return q;
    }

    private boolean spring(float dt) {
        float a = up ? 1 : 0, b = wide ? 1 : 0;
        for (int i = 0; i < 4; i++) { float d = dt / 4; inV += ((a - in) * 260 - inV * 26) * d; in += inV * d; outV += ((b - out) * 260 - outV * 26) * d; out += outV * d; }
        if (Math.abs(a - in) < .003f && Math.abs(inV) < .03f) { in = a; inV = 0; }
        if (Math.abs(b - out) < .003f && Math.abs(outV) < .03f) { out = b; outV = 0; }
        return in != a || out != b;
    }

    @Override protected void onDraw(Canvas c) {
        long now = System.nanoTime();
        float dt = last == 0 ? .016f : Geo.clamp((now - last) / 1e9f, 0, .05f) * Style.pace;
        last = now;
        boolean more = spring(dt);
        c.scale(U, U);
        c.translate(getWidth() / U - 12 - 56 + (1 - in) * 24, 12);
        float a = Geo.clamp(in, 0, 1);
        for (int i = 2; i >= 0; i--) { float o = i == 0 ? 1 : Geo.clamp(out, 0, 1); if (o < .01f) continue; slider(c, i, -64 * i * (i == 0 ? 0 : out), a * o); }
        RectF b = new RectF(0, HIGH - 48, 56, HIGH);
        box(c, b, 24, a);
        sign(c, icon[4], 28, HIGH - 24, 20, -1, a);
        if (more) invalidate();
        else { last = 0; if (!up) post(() -> { if (!up) gone(); }); else if (!wide && !small) post(() -> { if (!wide && isAttachedToWindow()) { small = true; wm.updateViewLayout(this, place()); } }); }
    }

    private void box(Canvas c, RectF b, float r, float a) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Style.alpha(Style.high, .92f * a));
        c.drawRoundRect(b, r, r, p);
        edge(c, b, r, a);
    }

    private void edge(Canvas c, RectF b, float r, float a) { p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(.5f); p.setColor(Style.alpha(-1, .14f * a)); c.drawRoundRect(b, r, r, p); p.setStyle(Paint.Style.FILL); }

    private void sign(Canvas c, Drawable d, float x, float y, float s, int col, float a) { d.setTint(col); d.setAlpha(Math.round(255 * a)); c.save(); c.translate(x - s / 2, y - s / 2); c.scale(s / 96, s / 96); d.setBounds(0, 0, 96, 96); d.draw(c); c.restore(); }

    private void slider(Canvas c, int i, float x, float a) {
        RectF b = new RectF(x, 0, x + 56, 180);
        box(c, b, 28, a);
        c.save();
        cut.reset();
        cut.addRoundRect(b, 28, 28, Path.Direction.CW);
        c.clipPath(cut);
        float top = 180 * (1 - v[i]);
        if (v[i] > 0) {
            p.setShader(new LinearGradient(0, 180, 0, top, new int[]{Style.mix(Style.ember, 0xff0a0706, .78f), Style.ember, Style.accent, Style.mix(Style.accent, -1, .78f)}, new float[]{0, .48f, .82f, 1}, Shader.TileMode.CLAMP));
            p.setAlpha(Math.round(255 * a));
            c.drawRect(x, top, x + 56, 180, p);
            p.setAlpha(255);
        }
        c.restore();
        edge(c, b, 28, a);
        /* The sign sits at the foot. Where the bright end of the bar is behind it, it turns dark. */
        sign(c, icon[i == 0 && v[i] == 0 ? 3 : i], x + 28, 153, 22, v[i] > .12f && v[i] < .34f ? Style.onAccent : -1, a);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_OUTSIDE) { if (up) hush(); return false; }
        float x = (getWidth() - e.getX()) / U - 12, y = e.getY() / U - 12;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!up) return false;
                stay();
                if (y > HIGH - 52) { if (x < 60) { performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP); if (!wide && small) { small = false; try { wm.updateViewLayout(this, place()); } catch (RuntimeException q) { return true; } } wide = !wide; invalidate(); } return true; }
                held = Math.round((x - 28) / 64);
                if (held < 0 || held > 2 || held > 0 && !wide) { held = -1; return true; }
                y0 = y; v0 = v[held];
                return true;
            case MotionEvent.ACTION_MOVE:
                if (held < 0) return true;
                stay();
                v[held] = Geo.clamp(v0 + (y0 - y) / 180, 0, 1);
                int m = am.getStreamMaxVolume(WHICH[held]), n = Math.round(v[held] * m);
                if (n != am.getStreamVolume(WHICH[held])) try { am.setStreamVolume(WHICH[held], n, 0); performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK); } catch (RuntimeException q) { /* Quiet is on, and Android guards the ringer then */ }
                invalidate();
                return true;
            default: held = -1; read(); stay(); invalidate(); return true;
        }
    }
}
