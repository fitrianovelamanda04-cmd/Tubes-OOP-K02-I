package bomberman.gui;

import java.io.File;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Musik latar menu. Memutar assets/music/menu.wav (WAV mono u-law, bisa dibaca JDK tanpa library tambahan)
 * berulang-ulang di thread sendiri, dengan fade in/out dan mute.
 * Semua kegagalan (file tidak ada, tidak ada perangkat audio, dsb.) ditelan: game tetap jalan tanpa suara.
 */
final class MusicPlayer {
    private static final File FILE = new File("assets/music/menu.wav");
    private static final double MENU_VOLUME = 0.55;

    private volatile boolean muted;
    private volatile double target;        // 0..1, volume yang dituju (fade dilakukan thread audio)
    private volatile boolean failed;
    private Thread thread;

    /** Mulai (atau lanjutkan) musik dengan fade in. Aman dipanggil berulang kali. */
    synchronized void fadeIn() {
        target = MENU_VOLUME;
        if (thread == null && !failed) {
            thread = new Thread(this::run, "menu-music");
            thread.setDaemon(true);
            thread.start();
        }
    }

    /** Memelankan musik sampai senyap (thread tetap hidup, tidak ada suara yang tertulis). */
    void fadeOut() {
        target = 0;
    }

    void toggleMute() {
        muted = !muted;
        Sfx.setMuted(muted);
    }

    boolean isMuted() {
        return muted;
    }

    /** True bila musik benar-benar bisa diputar (file dan perangkat audio ada). */
    boolean available() {
        return !failed && FILE.isFile();
    }

    private void run() {
        SourceDataLine line = null;
        try {
            byte[] pcm;
            AudioFormat fmt;
            try (AudioInputStream raw = AudioSystem.getAudioInputStream(FILE)) {
                AudioFormat src = raw.getFormat();
                fmt = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, src.getSampleRate(), 16, src.getChannels(),
                        src.getChannels() * 2, src.getSampleRate(), false);
                try (AudioInputStream dec = AudioSystem.getAudioInputStream(fmt, raw)) {
                    pcm = dec.readAllBytes();
                }
            }
            line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt, (int) (fmt.getFrameRate() * fmt.getFrameSize() * 0.25));
            line.start();
            int frame = fmt.getFrameSize();
            int chunk = frame * 1024;
            double gain = 0;
            double step = 1024 / (fmt.getFrameRate() * 1.2);   // fade penuh sekitar 1,2 detik
            byte[] buf = new byte[chunk];
            int pos = 0;
            while (!Thread.currentThread().isInterrupted()) {
                double goal = muted ? 0 : target;
                if (gain < goal) {
                    gain = Math.min(goal, gain + step);
                } else if (gain > goal) {
                    gain = Math.max(goal, gain - step);
                }
                int n = Math.min(chunk, pcm.length - pos);
                if (gain <= 0.0001 && goal == 0) {
                    // senyap: tulis nol supaya waktu jalan terus, tanpa membebani CPU
                    java.util.Arrays.fill(buf, 0, n, (byte) 0);
                } else {
                    for (int i = 0; i + 1 < n; i += 2) {
                        int v = (short) ((pcm[pos + i] & 0xFF) | (pcm[pos + i + 1] << 8));
                        v = (int) (v * gain);
                        buf[i] = (byte) v;
                        buf[i + 1] = (byte) (v >> 8);
                    }
                }
                line.write(buf, 0, n);
                pos += n;
                if (pos >= pcm.length) {
                    pos = 0;
                }
            }
        } catch (Throwable t) {
            failed = true;
        } finally {
            if (line != null) {
                try {
                    line.stop();
                    line.close();
                } catch (Throwable ignored) {
                    // abaikan
                }
            }
        }
    }
}
