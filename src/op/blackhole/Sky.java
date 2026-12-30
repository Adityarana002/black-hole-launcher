package op.blackhole;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;
import static android.opengl.GLES30.*;

/** The hole, the stars, the ring and the planets. It only draws when something moved. */
final class Sky extends GLSurfaceView implements GLSurfaceView.Renderer {
    private static final int MAP = 384, STARS = 520, DUST = 150, CELLS = 32;
    private static final float[] PALE = {1, .941f, .894f};
    private static final float[] DARK = {.204f, .11f, .07f};
    /** Turned on with: adb shell setprop log.tag.BlackHole DEBUG */
    static final boolean DEBUG = Log.isLoggable("BlackHole", Log.DEBUG);

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Object lock = new Object();
    private Scene fill = new Scene(), ready = new Scene(), show = new Scene();
    private boolean fresh;
    private final Geo geo;
    private Runnable first;

    private static final class Prog { int id; final Map<String, Integer> at = new HashMap<>(); int u(String n) { Integer i = at.get(n); if (i == null) at.put(n, i = glGetUniformLocation(id, n)); return i; } }
    private Prog hole, quad, stars, strip, surface, planet, paper, cloud, veil;
    private int paperTex, cloudTex, veilTex, look = -1, inside = -1, veiled = -1;
    private Bitmap papered;
    private int quadBuf, starBuf, dynBuf, fb, holeTex, logoTex, surfTex, maxPoint;
    private int width, height;
    private float U;
    private float lastTime = -1, lastCharge = -1, lastGlow = -1;
    private final FloatBuffer dyn = ByteBuffer.allocateDirect(4 * 4096).order(ByteOrder.nativeOrder()).asFloatBuffer();
    private final float[] pts = new float[3 * 80], dust = new float[4 * DUST], o4 = new float[4], tmp = new float[16];
    private final App[] cells = new App[CELLS];
    private final long[] used = new long[CELLS];
    private final boolean[] logoIn = new boolean[CELLS];
    private int pictured = -1;
    private long tick;
    private boolean broken;
    /** True once this phone has failed to draw the hole. Home shows a still picture and plain icons then. */
    static volatile boolean lost;
    private Runnable sorry;

    /** The hole as a picture, for the panels and the background apps, which have no graphics of their own. */
    static Bitmap still;
    static int stillLook = -1;

    private void picture() {
        int n = 420;
        int[] t = new int[1];
        glGenTextures(1, t, 0);
        glActiveTexture(GL_TEXTURE7);
        glBindTexture(GL_TEXTURE_2D, t[0]);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, n, n, 0, GL_RGBA, GL_UNSIGNED_BYTE, null);
        into(t[0]);
        glViewport(0, 0, n, n);
        glClearColor(0, 0, 0, 0);
        glClear(GL_COLOR_BUFFER_BIT);
        square();
        glUseProgram(quad.id);
        glUniform4f(quad.u("H"), 1.3f, 1.3f, 2, 0); glUniform2f(quad.u("V"), 1.3f, 1.3f);
        glUniform1f(quad.u("glow"), 1); glUniform1f(quad.u("peek"), .5f); glUniform1f(quad.u("fade"), 1); glUniform3fv(quad.u("K[0]"), 3, Style.k, 0);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        ByteBuffer d = ByteBuffer.allocateDirect(n * n * 4).order(ByteOrder.nativeOrder());
        glReadPixels(0, 0, n, n, GL_RGBA, GL_UNSIGNED_BYTE, d);
        glDeleteTextures(1, t, 0);
        d.position(0);
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        b.copyPixelsFromBuffer(d);
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.setScale(1, -1);
        Bitmap f = Bitmap.createBitmap(b, 0, 0, n, n, m, false);
        int v = Style.version;
        ui.post(() -> { still = f; stillLook = v; });
    }

    private static final class Bake { boolean plain; App app; int place, size; Consumer<Bitmap> done; }
    private final ArrayDeque<Bake> bakes = new ArrayDeque<>();

    Sky(Context c, Geo geo) {
        super(c);
        this.geo = geo;
        setEGLContextClientVersion(3);
        /* A phone whose graphics are too old, or that has no such screen, gets whatever it can do instead of a crash. onSurfaceCreated then says it can't draw the hole. */
        setEGLConfigChooser((egl, d) -> {
            for (int[] want : new int[][]{{8, 0x40}, {8, 4}, {5, 0x40}, {5, 4}}) {
                EGLConfig[] all = new EGLConfig[64];
                int[] n = {0};
                int[] ask = {0x3024, want[0], 0x3023, want[0], 0x3022, want[0], 0x3040, want[1], 0x3038};
                if (!egl.eglChooseConfig(d, ask, all, 64, n) || n[0] < 1) continue;
                /* The plainest one: no depth, no stencil, no see-through part where there is a choice. */
                EGLConfig best = null;
                int least = Integer.MAX_VALUE;
                int[] v = {0};
                for (int i = 0; i < Math.min(64, n[0]); i++) {
                    int sum = 0;
                    for (int k : new int[]{0x3024, 0x3021, 0x3025, 0x3026, 0x3031}) sum += egl.eglGetConfigAttrib(d, all[i], k, v) ? v[0] : 99;
                    if (sum < least) { least = sum; best = all[i]; }
                }
                return best;
            }
            throw new IllegalArgumentException("no screen to draw on");
        });
        setEGLContextFactory(new EGLContextFactory() {
            @Override public javax.microedition.khronos.egl.EGLContext createContext(javax.microedition.khronos.egl.EGL10 egl, javax.microedition.khronos.egl.EGLDisplay d, EGLConfig f) {
                for (int v = 3; ; v--) {
                    javax.microedition.khronos.egl.EGLContext c = egl.eglCreateContext(d, f, javax.microedition.khronos.egl.EGL10.EGL_NO_CONTEXT, new int[]{0x3098, v, 0x3038});
                    if (v == 2 || c != null && c != javax.microedition.khronos.egl.EGL10.EGL_NO_CONTEXT) return c;
                }
            }
            @Override public void destroyContext(javax.microedition.khronos.egl.EGL10 egl, javax.microedition.khronos.egl.EGLDisplay d, javax.microedition.khronos.egl.EGLContext c) { egl.eglDestroyContext(d, c); }
        });
        setPreserveEGLContextOnPause(true);
        setRenderer(this);
        setRenderMode(RENDERMODE_WHEN_DIRTY);
        Random r = new Random(7);
        for (int i = 0; i < DUST; i++) { dust[i * 4] = r.nextFloat() * Geo.TAU; dust[i * 4 + 1] = 1 + (r.nextFloat() - .5f) * (r.nextFloat() < .7f ? .13f : .34f); dust[i * 4 + 2] = (r.nextFloat() - .5f) * 9; dust[i * 4 + 3] = .4f + r.nextFloat() * .9f; }
    }

    /** Called once, when the first frame is on the screen. */
    void whenShown(Runnable r) { first = r; }

    /** Called when this phone can't draw the hole. */
    void whenLost(Runnable r) { sorry = r; }

    Scene next() { fill.clear(); return fill; }

    void send() {
        synchronized (lock) { Scene s = ready; ready = fill; fill = s; fresh = true; }
        requestRender();
    }

    /** This frame is not worth drawing. */
    void skip() { fill.clear(); }

    /** Draws an app's planet for the drawer into a picture. */
    void bake(App a, int place, int size, Consumer<Bitmap> done) { bake(a, place, size, false, done); }

    /** plain: without its ring, for the small pictures beside a name. */
    void bake(App a, int place, int size, boolean plain, Consumer<Bitmap> done) {
        Bake b = new Bake();
        b.plain = plain;
        b.app = a; b.place = place; b.size = size; b.done = done;
        synchronized (bakes) { bakes.add(b); }
        requestRender();
    }

    private String text(String f) throws IOException { return new String(bytes(f), "UTF-8"); }

    private byte[] bytes(String f) throws IOException {
        try (InputStream i = getContext().getAssets().open(f)) { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[65536]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); return o.toByteArray(); }
    }

    private Prog prog(String v, String f) throws IOException {
        Prog p = new Prog();
        p.id = glCreateProgram();
        int[] ok = new int[1];
        String[] src = {v, f};
        for (int i = 0; i < 2; i++) {
            int s = glCreateShader(i == 0 ? GL_VERTEX_SHADER : GL_FRAGMENT_SHADER);
            glShaderSource(s, text(src[i]));
            glCompileShader(s);
            glGetShaderiv(s, GL_COMPILE_STATUS, ok, 0);
            if (ok[0] == 0) throw new IOException(src[i] + ": " + glGetShaderInfoLog(s));
            glAttachShader(p.id, s);
            glDeleteShader(s);
        }
        glLinkProgram(p.id);
        glGetProgramiv(p.id, GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) throw new IOException(f + ": " + glGetProgramInfoLog(p.id));
        return p;
    }

    private int tex(int unit, int w, int h, int in, int type, ByteBuffer d, int filter, int wrap) {
        int[] t = new int[1];
        glGenTextures(1, t, 0);
        glActiveTexture(GL_TEXTURE0 + unit);
        glBindTexture(GL_TEXTURE_2D, t[0]);
        glTexImage2D(GL_TEXTURE_2D, 0, in, w, h, 0, GL_RGBA, type, d);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrap);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap);
        return t[0];
    }

    private void into(int t) { glBindFramebuffer(GL_FRAMEBUFFER, fb); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t, 0); }

    private void square() { glBindBuffer(GL_ARRAY_BUFFER, quadBuf); glEnableVertexAttribArray(0); glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, 0); }

    /* Texture places: 0 and 1 the bent light, 2 noise, 3 the hole, 4 the other sky, 5 planet surfaces, 6 logos. */
    @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        try {
            broken = false;
            String v = glGetString(GL_VERSION);
            if (v == null || v.startsWith("OpenGL ES 2") || v.startsWith("OpenGL ES-C")) throw new IOException("it only has " + v);
            int[] b = new int[3];
            glGenBuffers(3, b, 0);
            quadBuf = b[0]; starBuf = b[1]; dynBuf = b[2];
            glBindBuffer(GL_ARRAY_BUFFER, quadBuf);
            glBufferData(GL_ARRAY_BUFFER, 32, floats(new float[]{-1, -1, 1, -1, -1, 1, 1, 1}), GL_STATIC_DRAW);
            float[] s = new float[STARS * 4];
            Random r = new Random(11);
            for (int i = 0; i < STARS; i++) { s[i * 4] = r.nextFloat() * 360; s[i * 4 + 1] = r.nextFloat() * geo.real; s[i * 4 + 2] = .6f + r.nextFloat() * 1.1f; float k = r.nextFloat(); s[i * 4 + 3] = .12f + .75f * k * k * k; }
            glBindBuffer(GL_ARRAY_BUFFER, starBuf);
            glBufferData(GL_ARRAY_BUFFER, s.length * 4, floats(s), GL_STATIC_DRAW);
            glGenFramebuffers(1, b, 0);
            fb = b[0];
            hole = prog("full.vert", "hole.frag");
            quad = prog("quad.vert", "show.frag");
            stars = prog("stars.vert", "stars.frag");
            strip = prog("strip.vert", "strip.frag");
            surface = prog("full.vert", "surface.frag");
            planet = prog("planet.vert", "planet.frag");
            paper = prog("full.vert", "paper.frag");
            papered = null;
            byte[] l = bytes("light.bin");
            ByteBuffer m = ByteBuffer.allocateDirect(l.length / 2).order(ByteOrder.nativeOrder());
            m.put(l, 0, l.length / 2).position(0);
            tex(0, MAP, MAP, GL_RGBA16F, GL_HALF_FLOAT, m, GL_NEAREST, GL_CLAMP_TO_EDGE);
            m.clear();
            m.put(l, l.length / 2, l.length / 2).position(0);
            tex(1, MAP, MAP, GL_RGBA16F, GL_HALF_FLOAT, m, GL_NEAREST, GL_CLAMP_TO_EDGE);
            int noise = tex(2, 256, 256, GL_RGBA8, GL_UNSIGNED_BYTE, null, GL_LINEAR, GL_REPEAT);
            holeTex = tex(3, MAP, MAP, GL_RGBA8, GL_UNSIGNED_BYTE, null, GL_LINEAR, GL_CLAMP_TO_EDGE);
            cloudTex = tex(4, 256, 256, GL_RGBA8, GL_UNSIGNED_BYTE, null, GL_LINEAR, GL_CLAMP_TO_EDGE);
            surfTex = tex(5, 1024, 1024, GL_RGBA8, GL_UNSIGNED_BYTE, null, GL_LINEAR, GL_CLAMP_TO_EDGE);
            logoTex = tex(6, 1024, 1024, GL_RGBA8, GL_UNSIGNED_BYTE, null, GL_LINEAR, GL_CLAMP_TO_EDGE);
            into(logoTex);
            glClearColor(0, 0, 0, 0);
            glClear(GL_COLOR_BUFFER_BIT);
            glActiveTexture(GL_TEXTURE6);
            glGenerateMipmap(GL_TEXTURE_2D);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
            veilTex = tex(9, 180, 400, GL_RGBA8, GL_UNSIGNED_BYTE, null, GL_LINEAR, GL_CLAMP_TO_EDGE);
            veil = prog("full.vert", "sheet.frag");
            glUseProgram(veil.id);
            glUniform1i(veil.u("P"), 9);
            inside = veiled = -1;
            paperTex = tex(8, 1, 1, GL_RGBA8, GL_UNSIGNED_BYTE, null, GL_LINEAR, GL_CLAMP_TO_EDGE);
            glUseProgram(paper.id);
            glUniform1i(paper.u("P"), 8);
            Arrays.fill(cells, null);
            glDisable(GL_BLEND);
            glDisable(GL_DITHER);
            square();
            Prog n = prog("full.vert", "noise.frag");
            cloud = prog("full.vert", "cloud.frag");
            into(noise);
            glViewport(0, 0, 256, 256);
            glUseProgram(n.id);
            glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
            glUseProgram(cloud.id);
            glUniform1i(cloud.u("N"), 2);
            glDeleteProgram(n.id);
            glUseProgram(hole.id);
            glUniform1i(hole.u("A"), 0); glUniform1i(hole.u("B"), 1); glUniform1i(hole.u("N"), 2);
            glUseProgram(quad.id);
            glUniform1i(quad.u("S"), 3); glUniform1i(quad.u("Q"), 4);
            glUseProgram(planet.id);
            glUniform1i(planet.u("A"), 6); glUniform1i(planet.u("B"), 5); glUniform1i(planet.u("N"), 2);
            lastTime = -1;
            pictured = stillLook;
        } catch (IOException e) { broken = lost = true; Log.e("BlackHole", "This phone can't draw the hole: " + e.getMessage()); if (sorry != null) ui.post(sorry); }
    }

    private static FloatBuffer floats(float[] f) { FloatBuffer b = ByteBuffer.allocateDirect(f.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); b.put(f).position(0); return b; }

    @Override public void onSurfaceChanged(GL10 gl, int w, int h) { width = w; height = h; U = w / 360f; }

    private long t0, sum, worst, frames;

    @Override public void onDrawFrame(GL10 gl) {
        synchronized (lock) { if (fresh) { Scene s = show; show = ready; ready = s; fresh = false; } }
        if (broken || width == 0) {
            glClearColor(0, 0, 0, 1);
            glClear(GL_COLOR_BUFFER_BIT);
            if (broken && first != null) { Runnable f = first; first = null; ui.post(f); }
            return;
        }
        long start = DEBUG ? System.nanoTime() : 0;
        Scene s = show;
        tick++;
        glDisable(GL_BLEND);
        for (int i = 0; i < s.nBalls; i++) cell(s.balls[i].app);
        Bake b;
        synchronized (bakes) { b = bakes.poll(); }
        if (b != null) bakeNow(b);
        square();
        if (s.time != lastTime || s.charge != lastCharge || s.glow != lastGlow || look != Style.version) {
            look = Style.version;
            lastTime = s.time; lastCharge = s.charge; lastGlow = s.glow;
            into(holeTex);
            glViewport(0, 0, MAP, MAP);
            glUseProgram(hole.id);
            glUniform1f(hole.u("T"), s.time); glUniform1f(hole.u("charge"), s.charge); glUniform1f(hole.u("glow"), s.glow); glUniform3fv(hole.u("K[0]"), 3, Style.k, 0);
            glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        }
        /* Through the hole you always see the other universe. */
        if (inside != Style.uni) { inside = Style.uni; cloud(cloudTex, 256, 256, 90, 90, 135, 355, 1 - inside); }
        if ((s.neb > .005f || s.thru > 0) && veiled != (int) s.veil) { veiled = (int) s.veil; cloud(veilTex, 180, 400, 360, geo.real, 0, 0, veiled); }
        if (pictured != Style.version && s.glow > .5f) { pictured = Style.version; picture(); }
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glViewport(0, 0, width, height);
        glClearColor(.012f, .008f, .008f, 1);
        glClear(GL_COLOR_BUFFER_BIT);
        glEnable(GL_BLEND);
        glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
        float half = geo.real / 2;
        Bitmap wall = Style.wall;
        if (wall != null && !wall.isRecycled()) {
            if (papered != wall) { papered = wall; glActiveTexture(GL_TEXTURE8); glBindTexture(GL_TEXTURE_2D, paperTex); GLUtils.texImage2D(GL_TEXTURE_2D, 0, wall, 0); glGenerateMipmap(GL_TEXTURE_2D); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); }
            glDisable(GL_BLEND);
            glUseProgram(paper.id);
            glUniform4f(paper.u("H"), s.x, s.y, s.z, 0); glUniform2f(paper.u("V"), 180, half); glUniform4f(paper.u("S"), Style.dim[0], Style.dim[1], s.calm, 0); glUniform2f(paper.u("C"), geo.vh / 2, geo.cy + 185 * geo.hs); glUniform4fv(paper.u("W[0]"), 3, s.waves, 0);
            glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
            glEnable(GL_BLEND);
        } else if (s.sky > .01f) {
            glUseProgram(stars.id);
            glUniform4f(stars.u("H"), s.x, s.y, s.z, 0);
            glUniform2f(stars.u("V"), 180, half);
            glUniform4fv(stars.u("W[0]"), 3, s.waves, 0);
            glUniform1f(stars.u("U"), U); glUniform1f(stars.u("par"), Geo.mod((int) (s.angle * 9000), 360000) / 1000f); glUniform1f(stars.u("sky"), s.sky);
            glUniform3f(stars.u("C"), 1, .95f, .9f); glUniform1f(stars.u("solid"), 0);
            glBindBuffer(GL_ARRAY_BUFFER, starBuf);
            glVertexAttribPointer(0, 4, GL_FLOAT, false, 0, 0);
            glDrawArrays(GL_POINTS, 0, STARS);
        }
        square();
        if (s.neb > .005f) veil(s.neb, 0);
        glUseProgram(quad.id);
        glUniform4f(quad.u("H"), s.x, s.y, s.z, 0);
        glUniform2f(quad.u("V"), 180, half);
        glUniform1f(quad.u("glow"), s.glow); glUniform1f(quad.u("peek"), s.peek); glUniform1f(quad.u("fade"), 1); glUniform3fv(quad.u("K[0]"), 3, Style.k, 0);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        if (s.thru > 0) veil(s.peek * s.thru, s.thru);
        if (s.ring > .01f || s.nTails > 0) lines(s, half);
        if (s.nDots > 0) { pts(half); glUniform3fv(stars.u("C"), 1, Style.acc, 0); glUniform1f(stars.u("solid"), 1); points(s.dots, s.nDots); }
        Arrays.sort(s.balls, 0, s.nBalls, (x, y) -> Float.compare(x.z, y.z));
        square();
        glUseProgram(planet.id);
        glUniform3f(planet.u("V"), 180, half, 1);
        glUniform1f(planet.u("px"), 1.1f / U);
        for (int i = 0; i < s.nBalls; i++) { Scene.Ball b2 = s.balls[i]; if (b2.moons > 0) moons(b2, half, true); ball(b2, geo.cy); if (b2.moons > 0) moons(b2, half, false); }
        if (first != null) { Runnable f = first; first = null; ui.post(f); }
        boolean more;
        synchronized (bakes) { more = !bakes.isEmpty(); }
        if (more) requestRender();
        if (DEBUG) {
            long now = System.nanoTime(), d = now - start;
            sum += d; worst = Math.max(worst, d); frames++;
            if (t0 == 0) t0 = now;
            if (now - t0 > 1000000000L) { Log.d("BlackHole", String.format(java.util.Locale.US, "draw %d frames in %.2f s, each %.1f ms, slowest %.1f ms, gl %d", frames, (now - t0) / 1e9, sum / 1e6 / frames, worst / 1e6, glGetError())); t0 = now; sum = worst = frames = 0; }
        }
    }

    /** Finds or makes room for an app's surface and logo. */
    private int cell(App a) {
        if (a == null) return 0;
        int old = 0;
        for (int i = 0; i < CELLS; i++) {
            if (cells[i] == a) { used[i] = tick; if (!logoIn[i] && a.logo != null) logo(i, a); return i; }
            if (used[i] < used[old]) old = i;
        }
        cells[old] = a;
        used[old] = tick;
        square();
        glDisable(GL_BLEND);
        into(surfTex);
        glViewport((old % 4) * 256, (old >> 2) * 128, 256, 128);
        glUseProgram(surface.id);
        Look l = a.look;
        glUniform3fv(surface.u("c0"), 1, l.c0, 0); glUniform3fv(surface.u("c1"), 1, l.c1, 0); glUniform3fv(surface.u("c2"), 1, l.c2, 0);
        glUniform2f(surface.u("M"), l.kind, l.seed);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        logo(old, a);
        return old;
    }

    private void logo(int i, App a) {
        logoIn[i] = a.logo != null;
        Bitmap b = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888);
        if (a.logo != null) new Canvas(b).drawBitmap(a.logo, (128 - a.logo.getWidth()) / 2f, (128 - a.logo.getHeight()) / 2f, null);
        glActiveTexture(GL_TEXTURE6);
        glBindTexture(GL_TEXTURE_2D, logoTex);
        GLUtils.texSubImage2D(GL_TEXTURE_2D, 0, (i % 8) * 128, (i >> 3) * 128, b);
        glGenerateMipmap(GL_TEXTURE_2D);
        b.recycle();
    }

    private void ball(Scene.Ball b, float cy) {
        if (b.app == null || b.alpha < .01f || b.r < .5f) return;
        int i = cell(b.app);
        Look l = b.app.look;
        float lx = 180 - b.x, ly = cy - b.y, m = Math.max(1, (float) Math.hypot(lx, ly)), f = b.front > 0 ? b.front : .62f, w = Math.min(1, m / 60), n = (float) Math.hypot(w, f);
        glUniform4f(planet.u("C"), b.x, b.y, b.r, b.alpha);
        glUniform3f(planet.u("Q"), b.tilt, b.sx, b.sy);
        glUniform3fv(planet.u("c1"), 1, l.c1, 0); glUniform3fv(planet.u("c2"), 1, l.c2, 0); glUniform3fv(planet.u("c3"), 1, l.c3, 0);
        glUniform3f(planet.u("L"), lx / m * w / n, ly / m * w / n, f / n);
        glUniform4f(planet.u("M"), i % 4, i >> 2, (b.turn + l.seed) % Geo.TAU, l.ring ? 1 : 0);
        glUniform4f(planet.u("I"), i % 8, i >> 3, b.app.logo == null ? 0 : b.icon, b.dim);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
    }

    private void bakeNow(Bake k) {
        int n = k.size;
        int[] t = new int[1];
        glGenTextures(1, t, 0);
        glActiveTexture(GL_TEXTURE7);
        glBindTexture(GL_TEXTURE_2D, t[0]);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, n, n, 0, GL_RGBA, GL_UNSIGNED_BYTE, null);
        cell(k.app);
        square();
        into(t[0]);
        glViewport(0, 0, n, n);
        glClearColor(0, 0, 0, 0);
        glClear(GL_COLOR_BUFFER_BIT);
        glUseProgram(planet.id);
        glUniform3f(planet.u("V"), 42, 42, -1);
        glUniform1f(planet.u("px"), 1.1f / U);
        /* Lit as if it already sat in its place, with the hole in the middle of the screen. */
        int i = cell(k.app);
        Look l = k.app.look;
        float lx = 180 - geo.cellX(k.place), ly = geo.cy - geo.cellY(k.place), m = (float) Math.hypot(lx, ly), q = (float) Math.hypot(1, .62);
        glUniform4f(planet.u("C"), 42, 42, 21, 1);
        glUniform3f(planet.u("Q"), 0, 1, 1);
        glUniform3fv(planet.u("c1"), 1, l.c1, 0); glUniform3fv(planet.u("c2"), 1, l.c2, 0); glUniform3fv(planet.u("c3"), 1, l.c3, 0);
        glUniform3f(planet.u("L"), lx / m / q, ly / m / q, .62f / q);
        glUniform4f(planet.u("M"), i % 4, i >> 2, l.seed % Geo.TAU, l.ring && !k.plain ? 1 : 0);
        glUniform4f(planet.u("I"), i % 8, i >> 3, k.app.logo == null ? 0 : 1, 1);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        ByteBuffer d = ByteBuffer.allocateDirect(n * n * 4).order(ByteOrder.nativeOrder());
        glReadPixels(0, 0, n, n, GL_RGBA, GL_UNSIGNED_BYTE, d);
        glDeleteTextures(1, t, 0);
        d.position(0);
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        b.copyPixelsFromBuffer(d);
        ui.post(() -> k.done.accept(b));
    }

    private void lines(Scene s, float half) {
        float ss = Geo.ringScale(s.z), kk = Geo.bend(s.z, s.len);
        glUseProgram(strip.id);
        glUniform2f(strip.u("V"), 180, half);
        glBindBuffer(GL_ARRAY_BUFFER, dynBuf);
        if (s.ring > .01f) {
            boolean on = s.ringOn > .5f;
            glUniform3fv(strip.u("C"), 1, on ? Style.acc : s.dark ? DARK : PALE, 0);
            for (int i = 0; i <= 72; i++) { geo.ring(i * Geo.TAU / 72, 1, ss, kk, o4); Geo.ripple(s.waves, o4); pts[i * 3] = o4[0]; pts[i * 3 + 1] = o4[1]; }
            ribbon(73, i -> { float d = ((float) Math.sin(i * Geo.TAU / 72) + 1) / 2; tmp[0] = (on ? 1.3f : .6f) + d * 1.1f; tmp[1] = s.ring * (on ? .45f + .5f * d : (.09f + .34f * d * d) * (Style.wall != null ? 2 : 1)); });
        }
        if (s.nTails > 0) {
            glUniform3fv(strip.u("C"), 1, Style.acc, 0);
            for (int t = 0; t < s.nTails; t++) {
                Scene.Tail a = s.tails[t];
                float deep = 0;
                for (int j = 0; j < 23; j++) { geo.spiral(a.x, a.y, Math.max(0, a.m - j * .014f), o4); if (j == 0) deep = o4[3]; pts[j * 3] = o4[0]; pts[j * 3 + 1] = o4[1]; }
                final float e = deep;
                ribbon(23, j -> { float k = 1 - j / 22f; tmp[0] = k * (1 - e) * 4 + .6f; tmp[1] = .75f * k * Math.min(1, e * 3); });
            }
        }
        if (s.ring > .01f) {
            glUseProgram(stars.id);
            glUniform4f(stars.u("H"), 180, -9000, 0, 0);
            glUniform2f(stars.u("V"), 180, half);
            glUniform4fv(stars.u("W[0]"), 3, new float[12], 0);
            glUniform1f(stars.u("U"), U * 2); glUniform1f(stars.u("par"), 0); glUniform1f(stars.u("sky"), s.ring);
            glUniform1f(stars.u("solid"), s.dark ? 1 : 0);
            if (s.dark) glUniform3f(stars.u("C"), .29f, .165f, .11f); else { float[] c = Style.acc; glUniform3f(stars.u("C"), 1 + (c[0] - 1) * .6f, 1 + (c[1] - 1) * .6f, 1 + (c[2] - 1) * .6f); }
            dyn.clear();
            for (int i = 0; i < DUST; i++) {
                float a = dust[i * 4] + s.angle, d = ((float) Math.sin(a) + 1) / 2;
                geo.ring(a, dust[i * 4 + 1], ss, kk, o4);
                Geo.ripple(s.waves, o4);
                if (o4[0] < 1 || o4[0] > 359) continue;
                dyn.put(o4[0]).put(o4[1] + dust[i * 4 + 2] * o4[2] * ss).put(dust[i * 4 + 3] * (.5f + .75f * d) * 1.25f).put(.1f + .6f * d);
            }
            int n = dyn.position() / 4;
            dyn.flip();
            glBufferData(GL_ARRAY_BUFFER, dyn.limit() * 4, dyn, GL_STREAM_DRAW);
            glVertexAttribPointer(0, 4, GL_FLOAT, false, 0, 0);
            glDrawArrays(GL_POINTS, 0, n);
        }
    }

    private void cloud(int t, int w, int h, float sx, float sy, float ox, float oy, float u) {
        square();
        glDisable(GL_BLEND);
        into(t);
        glViewport(0, 0, w, h);
        glUseProgram(cloud.id);
        glUniform4f(cloud.u("R"), sx, sy, ox, oy);
        glUniform1f(cloud.u("u"), u);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
    }

    private void veil(float a, float on) { glUseProgram(veil.id); glUniform1f(veil.u("a"), a); glUniform1f(veil.u("on"), on); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4); }

    /** Gets ready to draw round points that nothing bends. */
    private void pts(float half) {
        glUseProgram(stars.id);
        glUniform4f(stars.u("H"), 180, -9000, 0, 0);
        glUniform2f(stars.u("V"), 180, half);
        glUniform4fv(stars.u("W[0]"), 3, new float[12], 0);
        glUniform1f(stars.u("U"), U * 2); glUniform1f(stars.u("par"), 0); glUniform1f(stars.u("sky"), 1);
    }

    private void points(float[] d, int n) {
        dyn.clear();
        dyn.put(d, 0, n * 4).flip();
        glBindBuffer(GL_ARRAY_BUFFER, dynBuf);
        glBufferData(GL_ARRAY_BUFFER, dyn.limit() * 4, dyn, GL_STREAM_DRAW);
        glVertexAttribPointer(0, 4, GL_FLOAT, false, 0, 0);
        glDrawArrays(GL_POINTS, 0, n);
    }

    private final float[] moon = new float[12];

    /** One small moon for each new message, going round its app. */
    private void moons(Scene.Ball b, float half, boolean behind) {
        int n = 0;
        for (int j = 0; j < Math.min(3, b.moons); j++) {
            double a = b.moon + j * 2.2, sn = Math.sin(a);
            if (sn < 0 != behind) continue;
            moon[n * 4] = b.x + (float) Math.cos(a) * b.r * 1.5f; moon[n * 4 + 1] = b.y + (float) sn * b.r * 1.24f - b.r * .05f; moon[n * 4 + 2] = Math.max(2.4f, b.r * .13f) * (1 + .2f * (float) sn); moon[n * 4 + 3] = b.alpha; n++;
        }
        if (n == 0) return;
        pts(half);
        float[] c = Style.acc;
        glUniform3f(stars.u("C"), 1 + (c[0] - 1) * .45f, 1 + (c[1] - 1) * .45f, 1 + (c[2] - 1) * .45f);
        for (int i = 0; i < n; i++) { moon[i * 4 + 2] *= 2.2f; moon[i * 4 + 3] *= .3f; }
        glUniform1f(stars.u("solid"), 0);
        points(moon, n);
        for (int i = 0; i < n; i++) { moon[i * 4 + 2] /= 1.9f; moon[i * 4 + 3] /= .3f; }
        glUniform1f(stars.u("solid"), 1);
        points(moon, n);
        square();
        glUseProgram(planet.id);
    }

    private interface Pen { void at(int i); }

    /** A soft-edged line through pts: bright in the middle, clear at both sides. */
    private void ribbon(int n, Pen pen) {
        dyn.clear();
        for (int side = -1; side < 2; side += 2) for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1) * 3, b = Math.min(n - 1, i + 1) * 3;
            float dx = pts[b] - pts[a], dy = pts[b + 1] - pts[a + 1], l = Math.max(1e-3f, (float) Math.hypot(dx, dy));
            pen.at(i);
            float w = side * (tmp[0] * .5f + .55f), x = pts[i * 3], y = pts[i * 3 + 1];
            dyn.put(x).put(y).put(tmp[1]).put(x - dy / l * w).put(y + dx / l * w).put(0);
        }
        dyn.flip();
        glBufferData(GL_ARRAY_BUFFER, dyn.limit() * 4, dyn, GL_STREAM_DRAW);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 0, 0);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, n * 2);
        glDrawArrays(GL_TRIANGLE_STRIP, n * 2, n * 2);
    }
}
