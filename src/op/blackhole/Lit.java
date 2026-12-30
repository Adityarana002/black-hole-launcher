package op.blackhole;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;

/** A surface of the design: a soft fill, and a hair-thin edge that catches the light of the hole, or of the finger that touches it. */
final class Lit extends Drawable {
    private final float U;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    /** Where the hole is, seen from this surface, in units. */
    float hx, hy, r;
    int fill = 0x10ffffff, tone;
    /** 0 to 1: how much of the warm switched-on glow shows, and how ready a card is to be cleared. */
    float on, arm;
    boolean dashed, top;
    private float tx = -1, ty;

    Lit(float U, float r, float hx, float hy) { this.U = U; this.r = r; this.hx = hx; this.hy = hy; }

    void touch(MotionEvent e) { if (e.getActionMasked() == MotionEvent.ACTION_DOWN && !dashed) { tx = e.getX(); ty = e.getY(); invalidateSelf(); } else if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) { if (tx >= 0) { tx = -1; invalidateSelf(); } } }

    @Override public void draw(Canvas c) {
        RectF b = new RectF(getBounds());
        float k = r * U, h = b.height();
        if (top) b.bottom += k * 2;
        c.save();
        c.translate(b.left, b.top);
        b.offsetTo(0, 0);
        p.setStyle(Paint.Style.FILL);
        p.setPathEffect(null);
        if (!dashed) {
            p.setShader(null);
            p.setColor(fill);
            c.drawRoundRect(b, k, k, p);
            if (tone != 0) {
                p.setColor(-1);
                RadialGradient g = new RadialGradient(0, 0, 100, Style.alpha(tone, .22f), tone & 0xffffff, Shader.TileMode.CLAMP);
                m.setScale(1.5f * U, 1.2f * U);
                m.postTranslate(34 * U, 38 * U);
                g.setLocalMatrix(m);
                p.setShader(g);
                c.drawRoundRect(b, k, k, p);
            }
            if (on > .01f) {
                p.setColor(-1);
                p.setShader(new RadialGradient(hx * U, hy * U, 230 * U, Style.mix(Style.ember, 0xff0a0706, .38f), Style.mix(Style.ember, 0xff0a0706, .8f), Shader.TileMode.CLAMP));
                p.setAlpha(Math.round(255 * Math.min(1, on)));
                c.drawRoundRect(b, k, k, p);
                p.setAlpha(255);
            }
            if (arm > .01f) { p.setShader(null); p.setColor(Style.alpha(Style.accent, .14f * arm)); c.drawRoundRect(b, k, k, p); }
        }
        float e = Math.max(1, U) / 2;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * e);
        if (dashed) { p.setShader(null); p.setColor(0x40ffffff); p.setPathEffect(new DashPathEffect(new float[]{3 * U, 3 * U}, 0)); }
        else {
            p.setColor(-1);
            p.setShader(tx >= 0 ? new RadialGradient(tx, ty, 130 * U, new int[]{-1, Style.accent, 0x1cffffff}, new float[]{.1f, .45f, 1}, Shader.TileMode.CLAMP)
                : new RadialGradient(hx * U, hy * U, 250 * U, new int[]{Style.mix(Style.accent, -1, .2f), Style.alpha(Style.accent, .42f), 0x1cffffff}, new float[]{.08f, .48f, 1}, Shader.TileMode.CLAMP));
        }
        b.inset(e, e);
        c.drawRoundRect(b, k - e, k - e, p);
        p.setShader(null);
        c.restore();
    }

    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
