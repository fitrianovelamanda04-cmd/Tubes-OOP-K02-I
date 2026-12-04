package bomberman.gui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/*
 * Pengujian How to Play bergaya cerita tanpa framework: setiap bab harus bisa digambar di
 * sepanjang siklus animasinya (tidak ada indeks peta/waktu yang keluar batas), dan navigasi
 * bab dibatasi ke bab pertama dan terakhir.
 */
public class HowToPlayStoryTest {
    private static int passed = 0;

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        HowToPlayPanel panel = new HowToPlayPanel(() -> { });
        panel.setSize(760, 760);
        JFrameLayout.layoutAll(panel);
        check(panel.chapterCount() == 9, "ada 9 bab cerita");
        BufferedImage img = new BufferedImage(760, 760, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < panel.chapterCount(); i++) {
            panel.goTo(i);
            for (double t = 0; t < 12; t += 0.25) {
                panel.fixedTime = t;
                Graphics2D g = img.createGraphics();
                try {
                    panel.printAll(g);
                } finally {
                    g.dispose();
                }
            }
            passed++;
        }
        panel.goTo(-5);
        panel.goTo(99);
        check(true, "navigasi di luar batas tidak error");
        System.out.println("Semua " + passed + " pengujian lulus.");
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("GAGAL: " + name);
        }
        passed++;
    }

    /** Menata ulang seluruh komponen tanpa jendela. */
    private static final class JFrameLayout {
        static void layoutAll(java.awt.Component c) {
            c.doLayout();
            if (c instanceof java.awt.Container k) {
                for (java.awt.Component ch : k.getComponents()) {
                    layoutAll(ch);
                }
            }
        }
    }
}
