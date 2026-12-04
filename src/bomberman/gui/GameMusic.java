package bomberman.gui;

import java.util.Random;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Musik latar saat bermain: loop prosedural bertema vulkanik (80 detik, A minor/Phrygian), dirender sekali
 * lewat kode saat pertama dipakai, jadi tidak ada file audio. Terdiri dari dua lapisan yang dicampur:
 * lapisan tenang (drone, pad, lonceng, taiko) dan lapisan tegang (kick, hat, bass, melodi) yang naik saat boss muncul.
 * Bila ada assets/music/game.wav, file itu dipakai sebagai gantinya (satu lapisan, tanpa intensitas).
 * Semua kegagalan ditelan.
 */
final class GameMusic {
    private static final float RATE = 22050f;
    private static final double BPM = 96;
    private static final double VOLUME = 0.42;

    private static volatile double target;       // 0..1, volume yang dituju
    private static volatile double intensity;    // 0..1, banyaknya lapisan tegang
    private static volatile boolean failed;
    private static Thread thread;

    private GameMusic() { }

    static synchronized void fadeIn() {
        target = 1;
        if (thread == null && !failed) {
            thread = new Thread(GameMusic::run, "game-music");
            thread.setDaemon(true);
            thread.start();
        }
    }

    static void fadeOut() {
        target = 0;
    }

    static void setIntensity(double v) {
        intensity = Math.max(0, Math.min(1, v));
    }

    private static void run() {
        SourceDataLine line = null;
        try {
            short[] calm;
            short[] tense = null;
            short[] file = Sfx.loadWav(new java.io.File("assets/music/game.wav"));
            if (file != null) {
                calm = file;
            } else {
                short[][] layers = render();
                calm = layers[0];
                tense = layers[1];
            }
            AudioFormat fmt = new AudioFormat(RATE, 16, 1, true, false);
            line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt, 2 * 4400);
            line.start();
            int chunk = 1024;
            byte[] out = new byte[chunk * 2];
            double gain = 0;
            double inten = 0;
            int pos = 0;
            while (!Thread.currentThread().isInterrupted()) {
                double goal = Sfx.isMuted() ? 0 : target * VOLUME;
                double step = chunk / (RATE * 1.0);
                gain += Math.max(-step * VOLUME, Math.min(step * VOLUME, goal - gain));
                inten += Math.max(-chunk / (RATE * 2.5), Math.min(chunk / (RATE * 2.5), intensity - inten));
                double gc = 1 - 0.3 * inten;
                for (int i = 0; i < chunk; i++) {
                    double v = calm[pos] * gc;
                    if (tense != null) {
                        v += tense[pos] * inten;
                    }
                    int s = (int) Math.max(-32768, Math.min(32767, v * gain));
                    out[2 * i] = (byte) s;
                    out[2 * i + 1] = (byte) (s >> 8);
                    pos++;
                    if (pos >= calm.length) {
                        pos = 0;
                    }
                }
                line.write(out, 0, out.length);
            }
        } catch (Throwable t) {
            failed = true;
        } finally {
            if (line != null) {
                try {
                    line.close();
                } catch (Throwable ignored) {
                    // abaikan
                }
            }
        }
    }

    // ===================== render prosedural =====================

    private static final double[] ROOTS = {55, 55, 43.65, 49, 55, 55, 43.65, 41.2};   // A A F G A A F E
    // nada akor (Hz) di oktaf tengah untuk tiap bar: A minor, A minor, F mayor, G mayor, ..., E mayor
    private static final double[][] CHORDS = {
        {220, 261.6, 329.6}, {220, 261.6, 329.6}, {174.6, 220, 261.6}, {196, 246.9, 293.7},
        {220, 261.6, 329.6}, {220, 261.6, 329.6}, {174.6, 220, 261.6}, {164.8, 207.7, 246.9}
    };
    private static final double[] SCALE = {220, 246.9, 261.6, 293.7, 329.6, 349.2, 392, 440, 493.9, 523.3, 587.3, 659.3};

    private static short[][] render() {
        double beat = 60.0 / BPM;
        int bars = 32;
        int total = (int) (bars * 4 * beat * RATE);
        double[] calm = new double[total];
        double[] tense = new double[total];
        Random rnd = new Random(2026);
        for (int bar = 0; bar < bars; bar++) {
            int ci = bar % 8;
            double t0 = bar * 4 * beat;
            double[] chord = CHORDS[ci];
            double root = ROOTS[ci];
            boolean prevSame = bar > 0 && ROOTS[(bar - 1) % 8] == root;
            // --- lapisan tenang ---
            put(calm, t0, lowpass(Sfx.tone(4 * beat + 0.4, root, root, 2, 0.15, 0.2, 0.004), 0.05), prevSame ? 0.28 : 0.4, total);
            put(calm, t0, Sfx.tone(4 * beat + 0.4, root, root, 0, 0.15, 0, 0), 0.4, total);
            for (double f : chord) {   // pad: segitiga bergeser tipis, naik pelan
                double[] pad = Sfx.tone(4 * beat + 0.8, f * 0.5, f * 0.5, 3, 0.1, 0.3, 0.003);
                swell(pad);
                put(calm, t0, pad, 0.07, total);
            }
            put(calm, t0, taiko(0.9), 0.55, total);
            put(calm, t0 + 2 * beat, taiko(0.6), 0.3, total);
            for (int e = 0; e < 8; e++) {      // lonceng arpeggio per 1/8 not
                double ft = chord[(e * 2 + bar) % 3] * ((e % 4 == 3) ? 2 : (e % 2 == 0 ? 1 : 2));
                double[] pl = Sfx.tone(0.9, ft * 2, ft * 2, 0, 4.5, 0, 0);
                double tt = t0 + e * beat / 2;
                put(calm, tt, pl, 0.07, total);
                put(calm, tt + beat * 0.75, pl, 0.03, total);     // gema
            }
            // --- lapisan tegang ---
            for (int b = 0; b < 4; b++) {
                double tb = t0 + b * beat;
                put(tense, tb, kick(), 0.8, total);
                if (b % 2 == 1) {
                    put(tense, tb, Sfx.noise(0.18, 0.55, 17, 90 + bar), 0.38, total);
                }
                for (int h = 0; h < 2; h++) {
                    put(tense, tb + h * beat / 2, highpass(Sfx.noise(0.05, 0.95, 70, 7), 0.5), h == 0 ? 0.1 : 0.16, total);
                }
            }
            for (int e = 0; e < 8; e++) {      // bass 1/8: akar, akar, oktaf, akar...
                double bf = root * 2 * ((e % 4 == 2) ? 2 : (e == 7 ? 1.5 : 1));
                put(tense, t0 + e * beat / 2, lowpass(Sfx.tone(beat * 0.5, bf, bf, 2, 9, 0, 0), 0.12), 0.38, total);
            }
            if (bar % 8 >= 2) {                 // melodi: frasa 8 not, dijaga di tangga nada minor
                int idx = 3 + rnd.nextInt(3);
                for (int e = 0; e < 8; e++) {
                    if (rnd.nextInt(5) == 0) {
                        continue;
                    }
                    idx = Math.max(0, Math.min(SCALE.length - 1, idx + rnd.nextInt(5) - 2));
                    double lf = SCALE[idx] * (ci == 7 ? 1.0 : 1.0);
                    put(tense, t0 + e * beat / 2, lowpass(Sfx.tone(beat * 0.9, lf, lf, 2, 3.5, 5.5, 0.012), 0.2), 0.16, total);
                }
            }
        }
        return new short[][] {normalize(calm, 0.8), normalize(tense, 0.8)};
    }

    private static double[] taiko(double dur) {
        double[] a = Sfx.tone(dur, 95, 44, 0, 7, 0, 0);
        double[] n = Sfx.noise(0.05, 0.3, 60, 5);
        for (int i = 0; i < n.length && i < a.length; i++) {
            a[i] += n[i] * 0.35;
        }
        return a;
    }

    private static double[] kick() {
        return Sfx.tone(0.25, 130, 42, 0, 14, 0, 0);
    }

    private static double[] lowpass(double[] x, double a) {
        double[] o = new double[x.length];
        double y = 0;
        for (int i = 0; i < x.length; i++) {
            y += a * (x[i] - y);
            o[i] = y;
        }
        return o;
    }

    private static double[] highpass(double[] x, double a) {
        double[] lp = lowpass(x, a);
        double[] o = new double[x.length];
        for (int i = 0; i < x.length; i++) {
            o[i] = x[i] - lp[i];
        }
        return o;
    }

    private static void swell(double[] x) {
        for (int i = 0; i < x.length; i++) {
            double p = (double) i / x.length;
            x[i] *= Math.sin(Math.PI * Math.min(1, p * 1.15)) ;
        }
    }

    /** Menjumlahkan ke buffer mulai detik t0, dengan sambungan melingkar supaya loop tidak ada sambungan terdengar. */
    private static void put(double[] dst, double t0, double[] src, double gain, int total) {
        int off = (int) (t0 * RATE);
        for (int i = 0; i < src.length; i++) {
            dst[(off + i) % total] += src[i] * gain;
        }
    }

    private static short[] normalize(double[] x, double level) {
        double peak = 1e-9;
        for (double v : x) {
            peak = Math.max(peak, Math.abs(v));
        }
        short[] o = new short[x.length];
        for (int i = 0; i < x.length; i++) {
            o[i] = (short) (x[i] / peak * level * 32767);
        }
        return o;
    }
}
