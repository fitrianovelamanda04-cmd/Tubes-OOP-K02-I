package bomberman.gui;

import bomberman.model.Position;
import bomberman.view.AnsiColor;
import bomberman.view.Sprite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Adegan animasi di latar menu utama (siklus 19,5 detik), memakai painter karakter yang sama dengan game:
 * Deeper dikejar dua makhluk anomali, memasang bom penjebak, makhluk terlempar oleh ledakan, lalu Deeper
 * bersorak, sampai Hades muncul menghentak tanah dan balik mengejar Deeper. Latar digambar sekali ke cache.
 */
final class MenuScene {
    static final double LOOP_SECONDS = 19.5;

    private static final double T_STOP = 4.5;
    private static final double T_PLACE = 4.9;
    private static final double T_BOMB = 5.2;
    private static final double T_RUN2 = 5.4;
    private static final double T_BOOM = 6.6;
    private static final double T_RUN2_END = 7.4;
    private static final double T_CHEER = 7.7;
    private static final double T_HADES_IN = 9.1;
    private static final double T_WARN = 11.0;
    private static final double T_SLAM = 12.0;
    private static final double T_FLEE = 12.7;
    private static final double T_HADES_CHASE = 12.9;

    private final CharacterPainter characters = new CharacterPainter();
    private final CartoonPainter sprites = new CartoonPainter(Theme.VOLCANO_25D);
    private BufferedImage background;
    private int bgW = -1;
    private int bgH = -1;

    // ===== Latar statis (di-cache) =====

    private void ensureBackground(int w, int h, int ground, int s) {
        if (background != null && bgW == w && bgH == h) {
            return;
        }
        bgW = w;
        bgH = h;
        background = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = background.createGraphics();
        try {
            CartoonPainter.enableQuality(g);
            g.setPaint(new GradientPaint(0, 0, new Color(0x1A0E12), 0, ground, new Color(0x4A1E1A)));
            g.fillRect(0, 0, w, h);
            // cahaya gunung berapi di kejauhan
            g.setPaint(new RadialGradientPaint(new Point2D.Double(w * 0.5, ground), (float) (w * 0.6),
                    new float[] {0f, 1f}, new Color[] {new Color(255, 110, 30, 110), new Color(255, 110, 30, 0)}));
            g.fillRect(0, 0, w, h);
            // siluet gunung
            g.setColor(new Color(0x24121A));
            Path2D mount = new Path2D.Double();
            mount.moveTo(0, ground);
            double[] px = {0.0, 0.12, 0.22, 0.34, 0.5, 0.62, 0.74, 0.88, 1.0};
            double[] py = {0.62, 0.50, 0.58, 0.40, 0.30, 0.44, 0.36, 0.52, 0.58};
            for (int i = 0; i < px.length; i++) {
                mount.lineTo(w * px[i], ground * py[i] / 0.8 * 0.8 + ground * 0.06);
            }
            mount.lineTo(w, ground);
            mount.closePath();
            g.fill(mount);
            // kawah di puncak tertinggi
            g.setColor(new Color(255, 120, 40, 140));
            g.fill(new Ellipse2D.Double(w * 0.5 - 22, ground * 0.30 / 0.8 * 0.8 + ground * 0.06 - 3, 44, 8));
            // stalaktit di atas
            g.setColor(new Color(0x120A0E));
            for (int i = 0; i < 9; i++) {
                double cx = w * (0.06 + i * 0.115);
                double hh = h * (0.05 + 0.04 * ((i * 5) % 3));
                Path2D st = new Path2D.Double();
                st.moveTo(cx - 20, 0);
                st.lineTo(cx, hh);
                st.lineTo(cx + 20, 0);
                st.closePath();
                g.fill(st);
            }
            // lantai batu: sisi atas dan sisi depan
            int tile = Math.max(30, s * 3 / 4);
            int topH = (int) (s * 0.18);
            int frontH = (int) (s * 0.30);
            g.setColor(new Color(0x7A5A60));
            g.fillRect(0, ground, w, topH);
            g.setColor(new Color(0x3A2A2E));
            g.fillRect(0, ground + topH, w, frontH);
            g.setColor(new Color(0x1B1215));
            g.setStroke(new BasicStroke(3f));
            g.drawLine(0, ground, w, ground);
            g.drawLine(0, ground + topH, w, ground + topH);
            g.setStroke(new BasicStroke(2f));
            for (int x = 0; x < w; x += tile) {
                g.drawLine(x, ground, x, ground + topH + frontH);
            }
            // lava di bawah lantai
            int lavaY = ground + topH + frontH;
            g.setPaint(new GradientPaint(0, lavaY, new Color(0xFF8A1F), 0, h, new Color(0x7A1F0F)));
            g.fillRect(0, lavaY, w, h - lavaY);
            g.setPaint(new GradientPaint(0, lavaY, new Color(0, 0, 0, 120), 0, lavaY + 14, new Color(0, 0, 0, 0)));
            g.fillRect(0, lavaY, w, 14);
        } finally {
            g.dispose();
        }
    }

    // ===== Gambar adegan =====

    void paint(Graphics2D g, int w, int h, double time) {
        double T = time % LOOP_SECONDS;
        int s = Math.max(64, Math.min(110, (int) (h * 0.15)));
        int ground = (int) (h * 0.84);
        ensureBackground(w, h, ground, s);
        g.drawImage(background, 0, 0, null);
        drawLavaAndEmbers(g, w, h, ground, s, time);

        Graphics2D sg = (Graphics2D) g.create();
        try {
            // goyangan layar saat ledakan
            double shakeT = T - T_BOOM;
            if (shakeT >= 0 && shakeT < 0.4) {
                double k = 1 - shakeT / 0.4;
                sg.translate(Math.sin(T * 90) * 5 * k, Math.cos(T * 70) * 4 * k);
            }
            scene(sg, w, ground, s, T);
        } finally {
            sg.dispose();
        }
    }

    private void drawLavaAndEmbers(Graphics2D g, int w, int h, int ground, int s, double time) {
        int lavaY = ground + (int) (s * 0.48);
        // kilau gelembung lava yang bergeser pelan
        for (int i = 0; i < 14; i++) {
            double fx = ((i * 0.137 + time * 0.02 * (1 + i % 3)) % 1.0) * w;
            double fy = lavaY + 8 + ((i * 53) % Math.max(10, h - lavaY - 14));
            double r = 4 + (i % 4) * 2 + 1.5 * Math.sin(time * 2 + i);
            g.setColor(new Color(255, 225, 130, 150));
            g.fill(new Ellipse2D.Double(fx, fy, r * 2.4, r));
        }
        // percikan api naik dari lava
        for (int i = 0; i < 26; i++) {
            double ph = (time * (0.10 + 0.04 * (i % 5)) + i * 0.173) % 1.0;
            double ex = ((i * 0.239) % 1.0) * w + Math.sin(time + i) * 14;
            double ey = h - ph * (h * 0.85);
            double r = 2.6 * (1 - ph) + 0.6;
            g.setColor(new Color(255, 190 - (int) (ph * 90), 60, (int) (210 * (1 - ph))));
            g.fill(new Ellipse2D.Double(ex - r, ey - r, r * 2, r * 2));
        }
    }

    private static double lerp(double a, double b, double p) {
        return a + (b - a) * Math.max(0, Math.min(1, p));
    }

    private void scene(Graphics2D g, int w, int ground, int s, double T) {
        double x1 = w * 0.40;
        double x2 = w * 0.64;
        double xBomb = x1 - 0.9 * s;
        double feet = ground;

        // ---------- Deeper ----------
        double px;
        int fx = 1;
        boolean walking = false;
        double jump = 0;
        double walkStart = Double.NaN;
        double stopAt = Double.NaN;
        double place = -1;
        if (T < T_STOP) {
            px = lerp(-1.2 * s, x1, T / T_STOP);
            walking = true;
            walkStart = 0;
        } else if (T < T_RUN2) {
            px = x1;
            fx = -1;
            stopAt = T_STOP;
            if (T >= T_PLACE && T < T_PLACE + 0.32) {
                place = (T - T_PLACE) / 0.32;
            }
        } else if (T < T_RUN2_END) {
            px = lerp(x1, x2, (T - T_RUN2) / (T_RUN2_END - T_RUN2));
            walking = true;
            walkStart = T_RUN2;
        } else if (T < T_FLEE) {
            px = x2;
            stopAt = T_RUN2_END;
            fx = T >= T_HADES_IN ? 1 : 0;
            if (T >= T_CHEER && T < T_CHEER + 1.1) {
                double q = (T - T_CHEER) / 0.55;
                jump = Math.abs(Math.sin(Math.PI * q)) * 0.55 * s;
            }
            if (T >= T_SLAM && T < T_SLAM + 0.4) {
                jump = Math.sin(Math.PI * (T - T_SLAM) / 0.4) * 0.35 * s; // kaget melompat
            }
        } else {
            double endT = 17.0;
            px = lerp(x2, -1.6 * s, (T - T_FLEE) / (endT - T_FLEE));
            fx = -1;
            walking = T < endT;
            walkStart = T_FLEE;
        }
        double phase = walking ? (T - walkStart) * 13.0 : 0;
        double stretch = 0;
        if (walking && T - walkStart < 0.14) {
            stretch += 0.8 * (1 - (T - walkStart) / 0.14);
        }
        if (!walking && !Double.isNaN(stopAt) && T - stopAt < 0.22 && T >= stopAt) {
            double d = 1 - (T - stopAt) / 0.22;
            stretch -= 0.9 * d;
        }
        if (place >= 0) {
            stretch -= 0.9 * Math.sin(place * Math.PI);
        }
        if (jump > 0) {
            stretch += 0.3 * Math.min(1, jump / (0.4 * s));
        }
        int fy = (fx == 0) ? 1 : 0;
        PlayerAnim anim = new PlayerAnim(fx, fy, walking, phase, stretch, place);

        // ---------- Makhluk anomali ----------
        double vA = (x1 + 1.2 * s) / T_STOP;
        double m1;
        double m2;
        if (T < T_STOP) {
            m1 = px - 2.2 * s;
            m2 = px - 3.9 * s;
        } else {
            double e1 = x1 - 2.2 * s;
            double e2 = x1 - 3.9 * s;
            double pp = (T - T_STOP) / (T_BOOM - T_STOP);
            m1 = lerp(e1, xBomb - 0.35 * s, pp);
            m2 = lerp(e2, xBomb - 1.9 * s, pp);
        }

        // bayangan
        shadow(g, px, feet, s, 0.64, true);

        // bom penjebak
        if (T >= T_BOMB && T < T_BOOM) {
            double fuse = (T - T_BOMB) / (T_BOOM - T_BOMB);
            double drop = T < T_BOMB + 0.18 ? (1 - (T - T_BOMB) / 0.18) * 0.5 * s : 0;
            Graphics2D bg = (Graphics2D) g.create();
            bg.translate(0, -drop);
            sprites.drawSprite(bg, new Sprite(new Position(0, 0), 'u', AnsiColor.ORANGE, Sprite.LAYER_BOMB),
                    (int) xBomb, (int) (feet - 0.93 * s), s);
            bg.dispose();
            // ring peringatan membesar menjelang ledakan
            if (fuse > 0.55) {
                float a = (float) Math.min(1, (fuse - 0.55) / 0.45);
                g.setColor(new Color(255, 80, 60, (int) (90 * a)));
                g.fill(new Ellipse2D.Double(xBomb + 0.5 * s - 1.5 * s * a, feet - 0.3 * s, 3 * s * a, 0.34 * s));
            }
        }

        // makhluk (berlari atau terlempar)
        if (T < T_BOOM) {
            enemy(g, m1, feet, s, T, 0.0);
            enemy(g, m2, feet, s, T, 0.35);
        } else if (T < T_BOOM + 1.1) {
            fling(g, xBomb - 0.35 * s, feet, s, T - T_BOOM, -1.0, 1.0);
            fling(g, xBomb - 1.9 * s, feet, s, T - T_BOOM, -1.5, -1.0);
        }

        // Deeper (di depan makhluk)
        Graphics2D pg = (Graphics2D) g.create();
        pg.translate(0, -jump);
        characters.player(pg, (int) px, (int) (feet - 0.93 * s), s, anim);
        pg.dispose();

        // ledakan
        if (T >= T_BOOM && T < T_BOOM + 0.8) {
            explosion(g, xBomb + 0.5 * s, feet - 0.4 * s, s, (T - T_BOOM) / 0.8);
        }

        // ---------- Hades ----------
        if (T >= T_HADES_IN) {
            hades(g, w, feet, s, T, x2);
        }
    }

    private void shadow(Graphics2D g, double x, double feet, int s, double width, boolean on) {
        if (!on) {
            return;
        }
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new Ellipse2D.Double(x + s * (0.5 - width / 2), feet - s * 0.05, s * width, s * 0.14));
    }

    private void enemy(Graphics2D g, double x, double feet, int s, double T, double off) {
        double hop = Math.abs(Math.sin(T * 6 + off * 6)) * 0.012 * s;
        Graphics2D eg = (Graphics2D) g.create();
        eg.translate(x, feet - 0.915 * s - hop);
        characters.enemy(eg, 0, 0, s);
        eg.dispose();
    }

    /** Makhluk terlempar ledakan: parabola, berputar, lalu memudar. */
    private void fling(Graphics2D g, double x0, double feet, int s, double t, double dir, double spinDir) {
        double v0 = -s * 7.0;
        double gr = s * 16.0;
        double fx = x0 + dir * s * 2.2 * t;
        double fyy = feet - 0.93 * s + v0 * t + 0.5 * gr * t * t;
        float a = (float) Math.max(0, Math.min(1, (1.1 - t) / 0.4));
        Graphics2D fg = (Graphics2D) g.create();
        fg.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, a));
        fg.rotate(spinDir * t * 9, fx + s / 2.0, fyy + s / 2.0);
        characters.enemy(fg, (int) fx, (int) fyy, s);
        fg.dispose();
    }

    private void explosion(Graphics2D g, double cx, double cy, int s, double p) {
        double r = s * (0.5 + 2.3 * Math.sqrt(p));
        int a = (int) (230 * (1 - p));
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) r,
                new float[] {0f, 0.45f, 1f},
                new Color[] {new Color(255, 250, 200, Math.min(255, a + 25)), new Color(255, 150, 30, Math.min(255, (int) (a * 1.0) + 20)), new Color(210, 50, 10, 0)}));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        // percikan
        for (int i = 0; i < 14; i++) {
            double ang = i * Math.PI * 2 / 14 + 0.3 * (i % 3);
            double sp = s * (1.6 + 0.5 * (i % 4));
            double t = p * 0.8;
            double ex = cx + Math.cos(ang) * sp * t * 1.4;
            double ey = cy + Math.sin(ang) * sp * t * 1.4 + 0.5 * s * 6 * t * t;
            double rr = s * 0.07 * (1 - p) + 1;
            g.setColor(new Color(255, 220 - (i % 3) * 40, 80, (int) (230 * (1 - p))));
            g.fill(new Ellipse2D.Double(ex - rr, ey - rr, rr * 2, rr * 2));
        }
        // asap
        for (int i = 0; i < 4; i++) {
            double rr = s * (0.3 + 0.5 * p) * (1 + 0.2 * i);
            g.setColor(new Color(90, 76, 82, (int) (80 * Math.max(0, p - 0.3) / 0.7)));
            g.fill(new Ellipse2D.Double(cx - rr + (i - 1.5) * s * 0.4, cy - s * 0.5 * p * (1 + i * 0.4) - rr, rr * 2, rr * 2));
        }
    }

    private void hades(Graphics2D g, int w, double feet, int s, double T, double playerX) {
        int hs = (int) (s * 1.1);
        double hx;
        BossPose pose;
        double bob = 0;
        if (T < T_HADES_IN + 1.9) {          // masuk dari kanan
            hx = lerp(w + 1.5 * hs, w * 0.84, (T - T_HADES_IN) / 1.9);
            bob = (0.5 + 0.5 * Math.sin(T * 3.2)) * 0.022 * hs;
            pose = new BossPose("MENU", "", 0, -1, 0, false, 0, 1);
        } else if (T < T_WARN) {
            hx = w * 0.84;
            pose = new BossPose("MENU", "", 0, -1, 0, false, 0, 1);
        } else if (T < T_SLAM) {              // peringatan
            hx = w * 0.84;
            pose = new BossPose("WARNING", "GroundSlam", 0, -1, (T - T_WARN) / (T_SLAM - T_WARN), false, 0, 1);
        } else if (T < T_SLAM + 0.5) {        // menghentak
            hx = w * 0.84;
            pose = new BossPose("ATTACKING", "GroundSlam", 0, -1, (T - T_SLAM) / 0.5, false, 0, 1);
        } else if (T < T_HADES_CHASE) {
            hx = w * 0.84;
            pose = new BossPose("MENU", "", 0, -1, 0, false, 0, 1);
        } else {                              // mengejar ke kiri
            hx = lerp(w * 0.84, -2.2 * hs, (T - T_HADES_CHASE) / (LOOP_SECONDS - 0.2 - T_HADES_CHASE));
            bob = (0.5 + 0.5 * Math.sin(T * 3.2)) * 0.022 * hs;
            pose = new BossPose("MENU", "", 0, -1, 0, false, 0, 1);
        }
        g.setColor(new Color(0, 0, 0, 100));
        g.fill(new Ellipse2D.Double(hx - hs * 0.25, feet - hs * 0.05, hs * 1.5, hs * 0.2));
        Graphics2D hg = (Graphics2D) g.create();
        double shake = (T >= T_WARN && T < T_SLAM + 0.5) ? Math.sin(T * 60) * 1.5 : 0;
        hg.translate(hx + shake, feet - 0.95 * hs - bob);
        BossFx.menuMode = true;
        try {
            characters.boss(hg, 0, 0, hs, pose);
        } finally {
            BossFx.menuMode = false;
        }
        hg.dispose();
        // gelombang kejut menyebar ke kiri
        if (T >= T_SLAM && T < T_SLAM + 0.9) {
            double p = (T - T_SLAM) / 0.9;
            for (int i = 0; i < 3; i++) {
                double q = Math.max(0, p - i * 0.12);
                double rx = hs * (0.3 + 2.8 * q);
                int al = (int) (200 * (1 - q) * (q > 0 ? 1 : 0));
                g.setColor(new Color(255, 214, 140, Math.max(0, al)));
                g.setStroke(new BasicStroke(Math.max(2f, s / 18f)));
                g.draw(new Ellipse2D.Double(hx + hs * 0.5 - rx, feet - hs * 0.10, rx * 2, hs * 0.2));
            }
        }
    }
}
