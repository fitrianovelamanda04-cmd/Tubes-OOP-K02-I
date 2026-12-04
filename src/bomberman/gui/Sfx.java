package bomberman.gui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Efek suara yang disintesis lewat kode (tanpa file audio, tanpa library, tanpa masalah lisensi).
 * Semua suara dibuat sekali saat pertama dipakai, lalu dicampur (polyphony) oleh satu thread ke satu
 * SourceDataLine. Bila perangkat audio tidak ada, semua pemanggilan menjadi no-op.
 */
final class Sfx {
    enum Id {
        CLICK, PLACE_BOMB, KICK, EXPLODE, PICKUP, HEART, ENEMY_KILL, HURT, DEATH, WIN, GAME_OVER,
        BOSS_HIT, BOSS_DEFEAT, BOSS_WARN, BOSS_PUNCH, BOSS_SPIN, BOSS_BEAM, BOSS_SLAM,
        BOSS_ROAR, BOSS_VOICE_HIT, BOSS_VOICE_HIT2, BOSS_VOICE_ATTACK, BOSS_VOICE_DIE
    }

    private static final float RATE = 22050f;
    private static final Map<Id, long[]> LIMIT = new EnumMap<>(Id.class);
    private static final Map<Id, short[]> BANK = new EnumMap<>(Id.class);
    private static final List<Voice> VOICES = new ArrayList<>();
    private static final double MASTER = 0.55;
    private static final int MAX_VOICES = 14;

    private static volatile boolean muted;
    private static volatile boolean failed;
    private static Thread thread;

    private Sfx() { }

    private static final class Voice {
        final short[] data;
        final double gain;
        int pos;

        Voice(short[] data, double gain) {
            this.data = data;
            this.gain = gain;
        }
    }

    static boolean isMuted() {
        return muted;
    }

    static void setMuted(boolean m) {
        muted = m;
        if (m) {
            synchronized (VOICES) {
                VOICES.clear();
            }
        }
    }

    /** Memutar suara. Aman dipanggil dari thread mana pun; tidak pernah melempar exception. */
    static void play(Id id) {
        play(id, 1.0);
    }

    static void play(Id id, double volume) {
        if (muted || failed) {
            return;
        }
        try {
            long now = System.nanoTime();
            synchronized (VOICES) {
                long[] last = LIMIT.computeIfAbsent(id, k -> new long[] {0});
                if (now - last[0] < minGapNanos(id)) {
                    return;
                }
                last[0] = now;
                if (thread == null) {
                    thread = new Thread(Sfx::run, "sfx-mixer");
                    thread.setDaemon(true);
                    thread.start();
                }
                short[] data = BANK.get(id);
                if (data == null) {
                    data = make(id);
                    BANK.put(id, data);
                }
                if (VOICES.size() >= MAX_VOICES) {
                    VOICES.remove(0);
                }
                VOICES.add(new Voice(data, volume));
                VOICES.notifyAll();
            }
        } catch (Throwable t) {
            failed = true;
        }
    }

    private static long minGapNanos(Id id) {
        return switch (id) {
            case EXPLODE -> 90_000_000L;
            case CLICK, PLACE_BOMB, KICK, PICKUP -> 40_000_000L;
            case BOSS_ROAR, BOSS_VOICE_HIT, BOSS_VOICE_HIT2, BOSS_VOICE_ATTACK, BOSS_VOICE_DIE -> 300_000_000L;
            default -> 120_000_000L;
        };
    }

    private static void run() {
        SourceDataLine line = null;
        try {
            AudioFormat fmt = new AudioFormat(RATE, 16, 1, true, false);
            line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt, 2 * 1100);          // buffer sekitar 50 ms: jeda suara kecil
            line.start();
            int n = 441;                       // 20 ms per potongan
            byte[] out = new byte[n * 2];
            double[] mix = new double[n];
            while (true) {
                synchronized (VOICES) {
                    while (VOICES.isEmpty()) {
                        VOICES.wait();
                    }
                    java.util.Arrays.fill(mix, 0);
                    for (int v = VOICES.size() - 1; v >= 0; v--) {
                        Voice voice = VOICES.get(v);
                        int len = Math.min(n, voice.data.length - voice.pos);
                        for (int i = 0; i < len; i++) {
                            mix[i] += voice.data[voice.pos + i] * voice.gain;
                        }
                        voice.pos += len;
                        if (voice.pos >= voice.data.length) {
                            VOICES.remove(v);
                        }
                    }
                }
                for (int i = 0; i < n; i++) {
                    double x = mix[i] * MASTER / 32768.0;
                    x = Math.tanh(x * 1.4) / Math.tanh(1.4);     // pembatas lembut, tidak pecah saat banyak suara
                    int s = (int) (x * 32000);
                    out[2 * i] = (byte) s;
                    out[2 * i + 1] = (byte) (s >> 8);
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

    // ===================== sintesis =====================

    private static final double TAU = Math.PI * 2;

    private static short[] buf(double seconds) {
        return new short[(int) (seconds * RATE)];
    }

    private static void add(short[] b, double start, double[] samples, double gain) {
        int off = (int) (start * RATE);
        for (int i = 0; i < samples.length && off + i < b.length; i++) {
            int v = b[off + i] + (int) (samples[i] * gain * 32767);
            b[off + i] = (short) Math.max(-32768, Math.min(32767, v));
        }
    }

    private interface Osc {
        double at(double t, double phase);
    }

    /** Nada dengan frekuensi meluncur f0 -> f1, envelope eksponensial. wave: 0 sinus, 1 kotak, 2 gigi gergaji, 3 segitiga. */
    static double[] tone(double dur, double f0, double f1, int wave, double decay, double vibHz, double vibDepth) {
        int n = (int) (dur * RATE);
        double[] o = new double[n];
        double ph = 0;
        for (int i = 0; i < n; i++) {
            double t = i / RATE;
            double p = t / dur;
            double f = f0 + (f1 - f0) * p;
            f *= 1 + vibDepth * Math.sin(TAU * vibHz * t);
            ph += f / RATE;
            double fr = ph - Math.floor(ph);
            double s = switch (wave) {
                case 1 -> fr < 0.5 ? 1 : -1;
                case 2 -> 2 * fr - 1;
                case 3 -> 4 * Math.abs(fr - 0.5) - 1;
                default -> Math.sin(TAU * ph);
            };
            double env = Math.exp(-decay * t) * Math.min(1, t / 0.004) * Math.min(1, (dur - t) / 0.01);
            o[i] = s * env;
        }
        return o;
    }

    /** Derau berwarna: lowpass dengan koefisien a (kecil = gelap), envelope eksponensial. */
    static double[] noise(double dur, double a, double decay, long seed) {
        Random r = new Random(seed);
        int n = (int) (dur * RATE);
        double[] o = new double[n];
        double y = 0;
        for (int i = 0; i < n; i++) {
            double t = i / RATE;
            y += a * ((r.nextDouble() * 2 - 1) - y);
            o[i] = y * Math.exp(-decay * t) * Math.min(1, t / 0.002) * Math.min(1, (dur - t) / 0.01);
        }
        return o;
    }

    /** Bila ada assets/sfx/<nama>.wav, file itu dipakai menggantikan hasil sintesis. */
    private static short[] override(Id id) {
        String name = id.name().toLowerCase();
        short[] r = loadWav(new java.io.File("assets/sfx/" + name + ".wav"));
        if (r == null && id == Id.BOSS_VOICE_HIT2) {
            r = loadWav(new java.io.File("assets/sfx/boss_voice_hit.wav"));
        }
        return r;
    }

    /** Membaca WAV apa pun yang dikenali JDK, menjadi mono 16-bit 22,05 kHz (resample linear). Null bila gagal. */
    static short[] loadWav(java.io.File f) {
        if (!f.isFile()) {
            return null;
        }
        try (javax.sound.sampled.AudioInputStream raw = AudioSystem.getAudioInputStream(f)) {
            AudioFormat src = raw.getFormat();
            AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, src.getSampleRate(), 16,
                    src.getChannels(), src.getChannels() * 2, src.getSampleRate(), false);
            byte[] bytes;
            try (javax.sound.sampled.AudioInputStream dec = AudioSystem.getAudioInputStream(pcm, raw)) {
                bytes = dec.readAllBytes();
            }
            int ch = src.getChannels();
            int frames = bytes.length / (2 * ch);
            double[] mono = new double[frames];
            for (int i = 0; i < frames; i++) {
                double s = 0;
                for (int c = 0; c < ch; c++) {
                    int o = (i * ch + c) * 2;
                    s += (short) ((bytes[o] & 0xFF) | (bytes[o + 1] << 8));
                }
                mono[i] = s / ch;
            }
            int outLen = (int) (frames * (double) RATE / src.getSampleRate());
            short[] out = new short[outLen];
            for (int i = 0; i < outLen; i++) {
                double pos = i * src.getSampleRate() / RATE;
                int i0 = (int) pos;
                int i1 = Math.min(frames - 1, i0 + 1);
                double fr = pos - i0;
                out[i] = (short) (mono[Math.min(i0, frames - 1)] * (1 - fr) + mono[i1] * fr);
            }
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    // ===== suara vokal monster (sintesis sumber-filter) =====

    /**
     * Geraman: deretan pulsa gigi gergaji bernada turun, dibentuk dua resonator formant yang bergeser
     * (mengubah vokal "ooh" menjadi "ahh"), ditambah napas (noise), lalu didistorsi ringan.
     */
    private static double[] growl(double dur, double f0, double f1, double fa1, double fb1, double fa2, double fb2,
                                  double breath, double drive, double wobbleHz, double wobbleDepth, double swell, long seed) {
        Random r = new Random(seed);
        int n = (int) (dur * RATE);
        double[] o = new double[n];
        double ph = 0;
        double low1 = 0, band1 = 0, low2 = 0, band2 = 0;
        double jitter = 1;
        double lp1 = 0, lp2 = 0;
        for (int i = 0; i < n; i++) {
            double t = i / RATE;
            double p = t / dur;
            if (i % 110 == 0) {
                jitter = 1 + (r.nextDouble() - 0.5) * 0.07;           // geter pita: terdengar parau, bukan nada murni
            }
            double f = (f0 + (f1 - f0) * p) * jitter * (1 + wobbleDepth * Math.sin(TAU * wobbleHz * t));
            ph += f / RATE;
            double fr = ph - Math.floor(ph);
            double src = (2 * fr - 1) * 0.9 + (r.nextDouble() * 2 - 1) * breath * 0.4;
            double c1 = fa1 + (fb1 - fa1) * p;
            double c2 = fa2 + (fb2 - fa2) * p;
            double k1 = 2 * Math.sin(Math.PI * c1 / RATE);
            double k2 = 2 * Math.sin(Math.PI * c2 / RATE);
            double hi1 = src - low1 - 0.22 * band1;
            band1 += k1 * hi1;
            low1 += k1 * band1;
            double hi2 = src - low2 - 0.22 * band2;
            band2 += k2 * hi2;
            low2 += k2 * band2;
            double y = band1 * 0.9 + band2 * 0.55;
            y = Math.tanh(y * drive * 0.7) / Math.tanh(drive * 0.7);
            lp1 += 0.5 * (y - lp1);                           // buang desis di atas ~1,7 kHz supaya terdengar berat, bukan berisik
            lp2 += 0.5 * (lp1 - lp2);
            y = lp2 * 1.6;
            double env = Math.min(1, t / 0.03) * Math.min(1, (dur - t) / 0.12)
                    * (1 - swell + swell * Math.sin(Math.PI * Math.min(1, p * 1.3)));
            o[i] = y * env;
        }
        return o;
    }

    private static short[] makeVoice(Id id) {
        short[] b;
        switch (id) {
            case BOSS_ROAR -> {
                b = buf(1.7);
                add(b, 0, growl(1.65, 78, 52, 420, 720, 850, 1250, 0.25, 3.2, 22, 0.05, 0.55, 41), 0.9);
                add(b, 0, tone(1.4, 55, 38, 0, 2.4, 0, 0), 0.35);
            }
            case BOSS_VOICE_HIT -> {
                b = buf(0.6);
                add(b, 0, growl(0.55, 150, 72, 720, 480, 1250, 900, 0.3, 3.4, 18, 0.06, 0.25, 42), 0.95);
            }
            case BOSS_VOICE_HIT2 -> {
                b = buf(0.5);
                add(b, 0, growl(0.45, 118, 58, 520, 680, 1000, 1100, 0.35, 3.0, 14, 0.07, 0.2, 43), 0.95);
            }
            case BOSS_VOICE_ATTACK -> {
                b = buf(0.8);
                add(b, 0, growl(0.75, 92, 128, 760, 900, 1250, 1550, 0.3, 3.6, 20, 0.05, 0.4, 44), 0.9);
            }
            default -> {   // BOSS_VOICE_DIE
                b = buf(2.2);
                add(b, 0, growl(2.1, 125, 34, 760, 300, 1300, 560, 0.3, 3.0, 6, 0.09, 0.35, 45), 0.9);
                add(b, 0.05, noise(0.6, 0.12, 4, 46), 0.25);
            }
        }
        return b;
    }

    private static short[] make(Id id) {
        short[] ov = override(id);
        if (ov != null) {
            return normalize(ov);
        }
        switch (id) {
            case BOSS_ROAR, BOSS_VOICE_HIT, BOSS_VOICE_HIT2, BOSS_VOICE_ATTACK, BOSS_VOICE_DIE -> {
                return normalize(makeVoice(id));
            }
            default -> {
                return normalize(makeEffect(id));
            }
        }
    }

    private static short[] normalize(short[] b) {
        int peak = 1;
        for (short s : b) {
            peak = Math.max(peak, Math.abs(s));
        }
        if (peak > 26000) {                       // jaga agar tidak ada potongan yang pecah
            double k = 26000.0 / peak;
            for (int i = 0; i < b.length; i++) {
                b[i] = (short) (b[i] * k);
            }
        }
        return b;
    }

    private static short[] makeEffect(Id id) {
        short[] b;
        switch (id) {
            case CLICK -> {
                b = buf(0.06);
                add(b, 0, tone(0.05, 1500, 1100, 0, 55, 0, 0), 0.5);
            }
            case PLACE_BOMB -> {
                b = buf(0.16);
                add(b, 0, tone(0.14, 260, 110, 0, 22, 0, 0), 0.85);
                add(b, 0, noise(0.04, 0.4, 70, 3), 0.25);
            }
            case KICK -> {
                // "duk" pendek lalu desis meluncur: bom ditendang
                b = buf(0.32);
                add(b, 0, tone(0.08, 180, 90, 0, 40, 0, 0), 0.9);
                add(b, 0, noise(0.03, 0.6, 90, 21), 0.35);
                add(b, 0.04, noise(0.26, 0.25, 9, 22), 0.22);
            }
            case EXPLODE -> {
                b = buf(1.0);
                add(b, 0, noise(0.95, 0.18, 4.2, 11), 1.0);
                add(b, 0, tone(0.7, 90, 32, 0, 5, 0, 0), 0.9);
                add(b, 0, noise(0.12, 0.8, 30, 12), 0.5);
            }
            case PICKUP -> {
                b = buf(0.3);
                add(b, 0, tone(0.1, 660, 660, 3, 8, 0, 0), 0.55);
                add(b, 0.08, tone(0.2, 990, 1040, 3, 10, 0, 0), 0.55);
            }
            case HEART -> {
                b = buf(0.5);
                double[] f = {523, 659, 784};
                for (int i = 0; i < 3; i++) {
                    add(b, i * 0.09, tone(0.22, f[i], f[i], 3, 7, 0, 0), 0.5);
                }
            }
            case ENEMY_KILL -> {
                b = buf(0.22);
                add(b, 0, tone(0.18, 380, 1000, 0, 14, 0, 0), 0.6);
                add(b, 0, noise(0.05, 0.6, 50, 5), 0.3);
            }
            case HURT -> {
                b = buf(0.4);
                add(b, 0, tone(0.3, 200, 80, 1, 9, 0, 0), 0.45);
                add(b, 0, noise(0.12, 0.5, 25, 6), 0.55);
            }
            case DEATH -> {
                b = buf(1.1);
                add(b, 0, tone(1.0, 520, 70, 2, 2.2, 7, 0.04), 0.45);
                add(b, 0, tone(1.0, 262, 35, 0, 2.5, 0, 0), 0.5);
                add(b, 0, noise(0.25, 0.3, 14, 7), 0.4);
            }
            case WIN -> {
                b = buf(1.5);
                double[] f = {523.25, 659.25, 783.99, 1046.5};
                for (int i = 0; i < 4; i++) {
                    double d = i == 3 ? 0.9 : 0.2;
                    add(b, i * 0.16, tone(d, f[i], f[i], 3, i == 3 ? 3 : 6, 5, 0.006), 0.5);
                    add(b, i * 0.16, tone(d, f[i] * 2, f[i] * 2, 0, i == 3 ? 4 : 8, 0, 0), 0.18);
                }
            }
            case GAME_OVER -> {
                b = buf(1.7);
                double[] f = {392, 349.2, 311.1, 261.6};
                for (int i = 0; i < 4; i++) {
                    double d = i == 3 ? 0.95 : 0.3;
                    add(b, i * 0.28, tone(d, f[i], f[i] * (i == 3 ? 0.9 : 1), 2, i == 3 ? 3 : 7, 5, 0.01), 0.32);
                    add(b, i * 0.28, tone(d, f[i] / 2, f[i] / 2, 0, i == 3 ? 3 : 7, 0, 0), 0.35);
                }
            }
            case BOSS_HIT -> {
                b = buf(0.55);
                double[] f = {520, 783, 1170, 1650};
                for (int i = 0; i < f.length; i++) {
                    add(b, 0, tone(0.5, f[i], f[i], 0, 8 + i * 4, 0, 0), 0.32 / (1 + i * 0.4));
                }
                add(b, 0, noise(0.06, 0.7, 45, 8), 0.5);
                add(b, 0, tone(0.15, 140, 70, 0, 18, 0, 0), 0.5);
            }
            case BOSS_DEFEAT -> {
                b = buf(1.8);
                add(b, 0, noise(1.5, 0.15, 2.4, 21), 1.0);
                add(b, 0, tone(1.2, 110, 28, 0, 2.8, 0, 0), 0.9);
                add(b, 0.35, tone(0.9, 220, 880, 3, 2.5, 0, 0), 0.3);
                double[] f = {523.25, 659.25, 783.99, 1046.5};
                for (int i = 0; i < 4; i++) {
                    add(b, 0.8 + i * 0.12, tone(0.5, f[i], f[i], 3, 5, 5, 0.006), 0.35);
                }
            }
            case BOSS_WARN -> {
                b = buf(0.4);
                add(b, 0, tone(0.11, 880, 880, 1, 10, 0, 0), 0.22);
                add(b, 0.16, tone(0.11, 880, 880, 1, 10, 0, 0), 0.22);
            }
            case BOSS_PUNCH -> {
                b = buf(0.45);
                add(b, 0, noise(0.2, 0.5, 14, 31), 0.5);
                add(b, 0.1, tone(0.3, 120, 45, 0, 9, 0, 0), 1.0);
                add(b, 0.1, noise(0.1, 0.35, 28, 32), 0.7);
            }
            case BOSS_SPIN -> {
                b = buf(0.9);
                add(b, 0, tone(0.85, 180, 620, 2, 1.2, 14, 0.18), 0.35);
                add(b, 0, noise(0.85, 0.35, 1.5, 33), 0.35);
            }
            case BOSS_BEAM -> {
                b = buf(1.0);
                add(b, 0, tone(0.9, 700, 1500, 0, 1.4, 0, 0), 0.4);
                add(b, 0, tone(0.9, 350, 750, 2, 1.4, 30, 0.05), 0.3);
                add(b, 0.05, noise(0.8, 0.5, 2, 34), 0.18);
            }
            case BOSS_SLAM -> {
                b = buf(0.9);
                add(b, 0, tone(0.7, 75, 30, 0, 4.5, 0, 0), 1.0);
                add(b, 0, noise(0.8, 0.12, 3.5, 35), 0.9);
                add(b, 0, noise(0.08, 0.8, 40, 36), 0.6);
            }
            default -> b = buf(0.05);
        }
        return b;
    }
}