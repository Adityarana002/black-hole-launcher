package op.blackhole;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Short sounds made on the spot. Off until someone turns them on, and quiet whenever the phone is. */
final class Tones {
    private static final int RATE = 22050;
    private static final ExecutorService work = Executors.newSingleThreadExecutor();

    static boolean on(Context c) { return Style.prefs(c).getBoolean("sound", false); }

    /* Each sound is rows of: start, length, first pitch, last pitch, loudness, 0 round or 1 hollow. */
    static void tick(Context c) { play(c, .1f, new float[][]{{0, .055f, 1150, 520, .07f, 0}}); }
    static void whoosh(Context c, float d) { float k = d / .95f; play(c, .4f + .9f * k, new float[][]{{0, .9f * k, 460, 48, .13f, 1}, {.86f * k, .4f, 95, 34, .34f, 0}}); }
    static void pop(Context c) { play(c, .3f, new float[][]{{0, .2f, 140, 620, .1f, 0}}); }
    static void rumble(Context c, float l) { play(c, l, new float[][]{{0, l, 170, 32, .34f, 0}, {0, l * .8f, 60, 240, .07f, 1}}); }
    static void note(Context c) { play(c, .5f, new float[][]{{0, .3f, 520, 500, .09f, 0}, {.11f, .34f, 780, 760, .08f, 0}}); }

    static float[] mix(float len, float[][] rows) {
        float[] o = new float[Math.round((len + .1f) * RATE)];
        for (float[] r : rows) {
            int s = Math.round(r[0] * RATE), n = Math.round(r[1] * RATE);
            double ph = 0, up = Math.min(.02, r[1] * .2);
            for (int i = 0; i < n && s + i < o.length; i++) {
                double t = i / (double) RATE;
                ph += r[2] * Math.pow(r[3] / r[2], t / r[1]) / RATE;
                double g = t < up ? r[4] * t / up : r[4] * Math.pow(.0008 / r[4], (t - up) / (r[1] - up)), w = ph % 1;
                o[s + i] += g * (r[5] == 0 ? Math.sin(w * 2 * Math.PI) : 1 - 4 * Math.abs(Math.round(w - .25) - (w - .25)));
            }
        }
        return o;
    }

    private static void play(Context c, float len, float[][] rows) {
        if (!on(c)) return;
        Context x = c.getApplicationContext();
        work.execute(() -> {
            try {
                if (x.getSystemService(AudioManager.class).getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return;
                float[] f = mix(len, rows);
                short[] d = new short[f.length];
                for (int i = 0; i < d.length; i++) d[i] = (short) (32767 * Geo.clamp(f[i] * 1.6f, -1, 1));
                AudioTrack t = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(d.length * 2).build();
                t.write(d, 0, d.length);
                t.play();
                Thread.sleep((long) (len * 1000) + 150);
                t.release();
            } catch (InterruptedException | RuntimeException e) { /* silence is fine */ }
        });
    }
}
