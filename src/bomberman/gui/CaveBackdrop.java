package bomberman.gui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Latar belakang bergerak untuk layar permainan (gua vulkanik): kabut yang melayang, bara yang naik,
 * kilau lava yang berdenyut, dan aliran lava di dasar. Murni kode (tanpa aset), bergantung hanya pada
 * waktu, jadi tidak menyimpan state yang berubah. Semua dihitung dari {@code t} (detik).
 */
final class CaveBackdrop {
    private static final int EMBERS = 38;
    private static final int EMBERS_LOW = 14;
    private static final int SPARKS = 12;
    private static final int FOGS = 4;

    private BufferedImage base;
    private int baseW = -1;
    private int baseH = -1;
    private BufferedImage[] fog;

    /** Latar di belakang peta (terlihat di tepi dan sekitar peta). */
    void paintBack(Graphics2D g, int w, int h, double t) {
        ensureBase(w, h);
        g.drawImage(base, 0, 0, null);

        // kilau lava dari bawah, berdenyut pelan
        float pulse = (float) (0.55 + 0.20 * Math.sin(t * 1.3) + 0.08 * Math.sin(t * 3.1 + 1.0));
        float radius = Math.min(Math.max(w, h) * 0.75f, h * 0.8f);
        g.setPaint(new RadialGradientPaint(w * 0.5f, h * 1.05f, radius, new float[] {0f, 0.5f, 1f},
                new Color[] {new Color(255, 110, 30, (int) (130 * pulse)),
                        new Color(200, 50, 15, (int) (60 * pulse)), new Color(120, 20, 10, 0)}));
        g.fillRect(0, h / 5, w, h - h / 5);

        drawFog(g, w, h, t);
        if (!GfxQuality.low) {
            drawLavaFlow(g, w, h, t);
        }
        drawEmbers(g, w, h, t);
    }

    /** Percikan kecil yang tipis di atas peta; sengaja pelan dan transparan agar grid tetap terbaca. */
    void paintSparks(Graphics2D g, int left, int top, int mapW, int mapH, int tile, double t) {
        if (GfxQuality.low || mapW <= 0) {
            return;
        }
        java.awt.Composite old = g.getComposite();
        for (int i = 0; i < SPARKS; i++) {
            double life = frac(t * (0.05 + 0.04 * rnd(i, 1)) + rnd(i, 2));
            double x = left + mapW * (rnd(i, 3) + 0.03 * Math.sin(t * 0.8 + i));
            double y = top + mapH * (1.0 - life);
            float a = (float) (Math.sin(life * Math.PI) * 0.45);
            double size = Math.max(1.5, tile * (0.045 + 0.03 * rnd(i, 4)));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, a))));
            g.setColor(new Color(255, 190 - (int) (80 * life), 70));
            g.fill(new Ellipse2D.Double(x - size / 2, y - size / 2, size, size));
        }
        g.setComposite(old);
    }

    private void ensureBase(int w, int h) {
        if (base != null && baseW == w && baseH == h) {
            return;
        }
        baseW = w;
        baseH = h;
        base = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_RGB);
        Graphics2D b = base.createGraphics();
        b.setPaint(new GradientPaint(0, 0, new Color(0x0C0606), 0, h, new Color(0x2A0E0A)));
        b.fillRect(0, 0, w, h);
        // siluet stalaktit samar di atas
        b.setColor(new Color(0, 0, 0, 90));
        for (int i = 0; i < 14; i++) {
            double x = w * (i + 0.5 + 0.35 * (rnd(i, 7) - 0.5)) / 14.0;
            double len = h * (0.05 + 0.10 * rnd(i, 8));
            double half = Math.max(8, w * (0.012 + 0.018 * rnd(i, 9)));
            b.fill(new java.awt.Polygon(new int[] {(int) (x - half), (int) (x + half), (int) x},
                    new int[] {0, 0, (int) len}, 3));
        }
        b.dispose();

        fog = new BufferedImage[FOGS];
        for (int i = 0; i < FOGS; i++) {
            int fw = Math.max(200, w / 2);
            int fh = Math.max(100, h / 4);
            BufferedImage img = new BufferedImage(fw, fh, BufferedImage.TYPE_INT_ARGB);
            Graphics2D fg = img.createGraphics();
            fg.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            Color core = i % 2 == 0 ? new Color(150, 70, 55, 85) : new Color(110, 90, 100, 70);
            fg.scale(1.0, (double) fh / fw);
            fg.setPaint(new RadialGradientPaint(fw / 2f, fw / 2f, fw / 2f,
                    new float[] {0f, 1f}, new Color[] {core, new Color(core.getRed(), core.getGreen(), core.getBlue(), 0)}));
            fg.fillRect(0, 0, fw, fw);
            fg.dispose();
            fog[i] = img;
        }
    }

    private void drawFog(Graphics2D g, int w, int h, double t) {
        int count = GfxQuality.low ? 2 : FOGS;
        java.awt.Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.9f));
        for (int i = 0; i < count; i++) {
            BufferedImage img = fog[i];
            double speed = (i % 2 == 0 ? 1 : -1) * (6 + 4 * i);
            double span = w + img.getWidth();
            double x = ((t * speed + i * 211) % span + span) % span - img.getWidth();
            double y = h * (0.12 + 0.22 * i) + Math.sin(t * 0.25 + i * 1.7) * h * 0.02;
            g.drawImage(img, (int) x, (int) y, null);
        }
        g.setComposite(old);
    }

    private void drawLavaFlow(Graphics2D g, int w, int h, double t) {
        int bandH = Math.max(14, h / 16);
        int y0 = h - bandH;
        java.awt.Shape oldClip = g.getClip();
        g.setClip(0, y0, w, bandH);
        g.setPaint(new GradientPaint(0, y0, new Color(0xB8300F), 0, h, new Color(0xFF7A1C)));
        g.fillRect(0, y0, w, bandH);
        for (int i = 0; i < 12; i++) {
            double speed = 14 + 22 * rnd(i, 11);
            double len = w * (0.05 + 0.09 * rnd(i, 12));
            double span = w + len;
            double x = ((t * speed + rnd(i, 13) * span) % span) - len;
            double y = y0 + bandH * (0.12 + 0.76 * rnd(i, 14));
            float a = (float) (0.35 + 0.25 * Math.sin(t * 1.7 + i));
            g.setColor(new Color(255, 214, 110, Math.round(255 * Math.max(0.1f, a))));
            g.fill(new RoundRectangle2D.Double(x, y, len, Math.max(2, bandH * 0.12), 6, 6));
        }
        g.setClip(oldClip);
        g.setPaint(new GradientPaint(0, y0 - 10, new Color(255, 120, 30, 0), 0, y0, new Color(255, 120, 30, 90)));
        g.fillRect(0, y0 - 10, w, 10);
    }

    private void drawEmbers(Graphics2D g, int w, int h, double t) {
        int n = GfxQuality.low ? EMBERS_LOW : EMBERS;
        java.awt.Composite old = g.getComposite();
        for (int i = 0; i < n; i++) {
            double life = frac(t * (0.04 + 0.07 * rnd(i, 21)) + rnd(i, 22));
            double x = w * rnd(i, 23) + Math.sin(t * (0.6 + rnd(i, 24)) + i) * w * 0.012;
            double y = h * (1.02 - 1.04 * life);
            float a = (float) Math.sin(life * Math.PI);
            double size = 1.6 + 3.2 * rnd(i, 25);
            if (!GfxQuality.low) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, a * 0.18f)));
                g.setColor(new Color(255, 120, 40));
                g.fill(new Ellipse2D.Double(x - size * 2, y - size * 2, size * 4, size * 4));
            }
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, a * 0.9f))));
            g.setColor(new Color(255, 215 - (int) (110 * life), 80 - (int) (40 * life)));
            g.fill(new Ellipse2D.Double(x - size / 2, y - size / 2, size, size));
        }
        g.setComposite(old);
    }

    private static double rnd(int i, int salt) {
        return frac(Math.sin(i * 12.9898 + salt * 78.233) * 43758.5453);
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }
}
