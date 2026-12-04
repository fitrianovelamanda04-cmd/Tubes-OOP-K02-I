package bomberman.gui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * Komponen UI bergaya tambang batu: tombol batu bertekstur (hover menyala lava, ditekan turun)
 * dan panel berbingkai batu dengan garis bahaya. Dipakai semua layar.
 */
final class UiKit {
    static final Color BG = new Color(0x1B1215);
    static final Color ACCENT = new Color(0xFFD60A);
    static final Color TEXT = new Color(0xEDF2F4);
    private static final Color INK = new Color(0x1B1215);

    enum Icon { NONE, PLAY, BOOK, DOOR, RESUME, RESTART, HOME, BACK, MAP, PENCIL }

    private UiKit() { }

    static JButton button(String text, Runnable action) {
        return button(text, guessIcon(text), action);
    }

    static JButton button(String text, Icon icon, Runnable action) {
        JButton b = new StoneButton(text, icon, tintFor(icon));
        b.addActionListener(e -> action.run());
        return b;
    }

    /** Warna aksen tombol menurut jenisnya: hijau lanjut, oranye ulang, abu-abu keluar. */
    private static Color tintFor(Icon icon) {
        return switch (icon) {
            case PLAY, RESUME -> new Color(0x3FBF5A);
            case RESTART -> new Color(0xFF8A1F);
            case BOOK -> new Color(0x4C9BE8);
            case MAP, PENCIL -> new Color(0x2EC4B6);
            case HOME, DOOR, BACK -> new Color(0x8A8F9A);
            default -> new Color(0xFF8A1F);
        };
    }

    private static Icon guessIcon(String text) {
        String t = text.toLowerCase();
        if (t.contains("restart")) return Icon.RESTART;
        if (t.contains("start")) return Icon.PLAY;
        if (t.contains("how")) return Icon.BOOK;
        if (t.contains("exit")) return Icon.DOOR;
        if (t.contains("resume")) return Icon.RESUME;
        if (t.contains("restart")) return Icon.RESTART;
        if (t.contains("menu")) return Icon.HOME;
        if (t.contains("kembali")) return Icon.BACK;
        if (t.contains("map maker") || t.contains("edit")) return Icon.PENCIL;
        if (t.contains("map")) return Icon.MAP;
        return Icon.NONE;
    }

    static JLabel label(String text, int style, int size, Color color) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(Fonts.display(size));
        l.setForeground(color);
        l.setAlignmentX(0.5f);
        return l;
    }

    // ===================== tekstur batu =====================

    private static BufferedImage stoneTex;

    /** Tekstur batu abu kecokelatan 128x128 yang bisa diulang (dibuat sekali). */
    private static BufferedImage stone() {
        if (stoneTex == null) {
            int n = 128;
            BufferedImage img = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
            Random r = new Random(7);
            for (int y = 0; y < n; y++) {
                for (int x = 0; x < n; x++) {
                    int v = 92 + r.nextInt(22);
                    img.setRGB(x, y, (v << 16) | ((v - 8) << 8) | (v - 14));
                }
            }
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            for (int i = 0; i < 26; i++) { // bercak gelap dan terang
                int cx = r.nextInt(n);
                int cy = r.nextInt(n);
                int rad = 8 + r.nextInt(18);
                boolean dark = r.nextBoolean();
                for (int ox = -n; ox <= n; ox += n) {
                    for (int oy = -n; oy <= n; oy += n) {
                        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx + ox, cy + oy), rad,
                                new float[] {0f, 1f},
                                new Color[] {dark ? new Color(30, 20, 20, 70) : new Color(255, 235, 210, 40), new Color(0, 0, 0, 0)}));
                        g.fill(new Ellipse2D.Double(cx + ox - rad, cy + oy - rad, rad * 2, rad * 2));
                    }
                }
            }
            g.setStroke(new BasicStroke(1.2f));
            g.setColor(new Color(30, 20, 20, 90));
            for (int i = 0; i < 9; i++) { // retakan halus
                Path2D p = new Path2D.Double();
                double x = r.nextInt(n);
                double y = r.nextInt(n);
                p.moveTo(x, y);
                for (int k = 0; k < 4; k++) {
                    x += r.nextInt(17) - 8;
                    y += r.nextInt(13) - 3;
                    p.lineTo(x, y);
                }
                g.draw(p);
            }
            g.dispose();
            stoneTex = img;
        }
        return stoneTex;
    }

    private static java.awt.TexturePaint stonePaint(double dx, double dy, float shade) {
        return new java.awt.TexturePaint(stone(), new java.awt.geom.Rectangle2D.Double(dx, dy, 128, 128));
    }

    private static void rivet(Graphics2D g, double x, double y, double r) {
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x - r * 0.3, y - r * 0.3), (float) r * 1.4f,
                new float[] {0f, 1f}, new Color[] {new Color(0xD9D2C8), new Color(0x4B4540)}));
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        g.setColor(new Color(0x1B1215));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
    }

    // ===================== panel bingkai batu =====================

    /** Panel berbingkai batu; pada showPop() muncul dengan geser + pudar singkat. */
    static final class StonePanel extends JPanel {
        private double pop = 1;
        private Timer popTimer;

        StonePanel() {
            setOpaque(false);
        }

        void showPop() {
            pop = 0;
            if (popTimer != null) {
                popTimer.stop();
            }
            long t0 = System.nanoTime();
            popTimer = new Timer(16, e -> {
                double p = Math.min(1, (System.nanoTime() - t0) / 280e6);
                pop = 1 - Math.pow(1 - p, 3);
                repaint();
                if (p >= 1) {
                    ((Timer) e.getSource()).stop();
                }
            });
            popTimer.start();
        }

        @Override
        public void paint(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            if (pop < 1) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0.02, pop)));
                g.translate(0, (1 - pop) * 26);
            }
            super.paint(g);
            g.dispose();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            CartoonPainter.enableQuality(g);
            paintFrame(g, 4, 4, getWidth() - 8, getHeight() - 8);
            g.dispose();
        }
    }

    /** Bingkai batu dengan bayangan, ceruk gelap di dalam, paku, dan pita bahaya di bagian atas. */
    static void paintFrame(Graphics2D g, int x, int y, int w, int h) {
        RoundRectangle2D outer = new RoundRectangle2D.Double(x, y, w, h, 30, 30);
        g.setColor(new Color(0, 0, 0, 120));
        g.fill(new RoundRectangle2D.Double(x + 3, y + 8, w, h, 30, 30));
        g.setPaint(stonePaint(x, y, 1f));
        g.fill(outer);
        g.setPaint(new GradientPaint(0, y, new Color(255, 230, 200, 70), 0, y + h, new Color(0, 0, 0, 90)));
        g.fill(outer);
        g.setColor(INK);
        g.setStroke(new BasicStroke(4f));
        g.draw(outer);
        // ceruk dalam
        RoundRectangle2D inner = new RoundRectangle2D.Double(x + 16, y + 22, w - 32, h - 38, 18, 18);
        g.setPaint(new GradientPaint(0, y + 22, new Color(0x2A1A1E), 0, y + h, new Color(0x3D2325)));
        g.fill(inner);
        g.setColor(new Color(255, 190, 120, 60));
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(x + 17, y + 23.5, w - 34, h - 40, 17, 17));
        g.setColor(INK);
        g.setStroke(new BasicStroke(3f));
        g.draw(inner);
        // pita bahaya di atas
        java.awt.Shape oldClip = g.getClip();
        g.clip(new RoundRectangle2D.Double(x + 18, y + 7, w - 36, 11, 6, 6));
        g.setColor(new Color(0xFFC21A));
        g.fillRect(x, y, w, 30);
        g.setColor(INK);
        for (int sx = x - 10; sx < x + w + 12; sx += 22) {
            Path2D st = new Path2D.Double();
            st.moveTo(sx, y + 20);
            st.lineTo(sx + 11, y + 20);
            st.lineTo(sx + 22, y + 4);
            st.lineTo(sx + 11, y + 4);
            st.closePath();
            g.fill(st);
        }
        g.setClip(oldClip);
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.4f));
        g.draw(new RoundRectangle2D.Double(x + 18, y + 7, w - 36, 11, 6, 6));
        rivet(g, x + 10, y + 12, 4.5);
        rivet(g, x + w - 10, y + 12, 4.5);
        rivet(g, x + 10, y + h - 12, 4.5);
        rivet(g, x + w - 10, y + h - 12, 4.5);
    }

    // ===================== tombol batu =====================

    private static final class StoneButton extends JButton {
        private final Icon icon;
        private final Color tint;
        private double hoverP;
        private boolean hover;
        private boolean down;
        private double flash;
        private final Timer anim;

        StoneButton(String text, Icon icon, Color tint) {
            super(text);
            this.icon = icon;
            this.tint = tint;
            setFont(Fonts.display(22));
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            // Tidak mengambil fokus keyboard supaya tombol game tetap diterima GamePanel.
            setFocusable(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(0.5f);
            setPreferredSize(new Dimension(256, 54));
            setMaximumSize(new Dimension(256, 54));
            anim = new Timer(16, e -> {
                double target = hover ? 1 : 0;
                hoverP += (target - hoverP) * 0.28;
                flash = Math.max(0, flash - 0.06);
                if (Math.abs(target - hoverP) < 0.01 && flash <= 0) {
                    hoverP = target;
                    ((Timer) e.getSource()).stop();
                }
                repaint();
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; anim.start(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; down = false; anim.start(); }
                @Override public void mousePressed(MouseEvent e) { Sfx.play(Sfx.Id.CLICK); down = true; flash = 1; anim.start(); repaint(); }
                @Override public void mouseReleased(MouseEvent e) { down = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            CartoonPainter.enableQuality(g);
            if (!isEnabled()) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
            }
            int w = getWidth();
            int h = getHeight();
            int depth = 6;
            double lift = down ? depth - 2 : -hoverP * 2;
            double bx = 3;
            double by = 3 + lift;
            double bw = w - 6;
            double bh = h - 6 - depth;
            // sisi depan (ketebalan batu)
            RoundRectangle2D face = new RoundRectangle2D.Double(bx, 3 + depth, bw, bh, 22, 22);
            g.setColor(new Color(0x3A2A2A));
            g.fill(face);
            g.setColor(INK);
            g.setStroke(new BasicStroke(3f));
            g.draw(face);
            // permukaan atas
            RoundRectangle2D top = new RoundRectangle2D.Double(bx, by, bw, bh, 22, 22);
            g.setPaint(stonePaint(bx, by, 1f));
            g.fill(top);
            // warna jenis tombol (hijau/oranye/abu-abu) meresap ke batu
            g.setPaint(new GradientPaint(0, (float) by, new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 95),
                    0, (float) (by + bh), new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 175)));
            g.fill(top);
            // panas lava saat hover
            g.setPaint(new GradientPaint(0, (float) by, new Color(255, 200, 120, (int) (30 + 80 * hoverP)),
                    0, (float) (by + bh), new Color(230, 80, 20, (int) (30 + 140 * hoverP))));
            g.fill(top);
            if (flash > 0) {
                g.setColor(new Color(255, 240, 200, (int) (150 * flash)));
                g.fill(top);
            }
            // kilau tepi atas
            g.setColor(new Color(255, 245, 225, (int) (90 + 70 * hoverP)));
            g.setStroke(new BasicStroke(2f));
            g.draw(new RoundRectangle2D.Double(bx + 3, by + 3, bw - 6, bh - 6, 18, 18));
            g.setColor(INK);
            g.setStroke(new BasicStroke(3.4f));
            g.draw(top);
            if (hoverP > 0.02) { // garis tepi menyala
                g.setColor(new Color(255, 190, 60, (int) (210 * hoverP)));
                g.setStroke(new BasicStroke(2f));
                g.draw(new RoundRectangle2D.Double(bx + 1.5, by + 1.5, bw - 3, bh - 3, 20, 20));
            }
            rivet(g, bx + 12, by + bh / 2, 3.4);
            rivet(g, bx + bw - 12, by + bh / 2, 3.4);
            // ikon + teks
            g.setFont(Fonts.display(Math.max(16, (int) (h * 0.42))));
            FontMetrics fm = g.getFontMetrics();
            String text = getText();
            int tw = fm.stringWidth(text);
            double ir = h * 0.21;
            int iconW = icon == Icon.NONE ? 0 : (int) (ir * 2.7);
            int total = iconW + tw;
            double tx = (w - total) / 2.0 + iconW;
            double ty = by + (bh - fm.getHeight()) / 2 + fm.getAscent();
            if (icon != Icon.NONE) {
                double bounce = Math.sin(hoverP * Math.PI) * -2;
                paintIcon(g, icon, (w - total) / 2.0 + ir * 1.1, by + bh / 2 + bounce, ir, hoverP);
            }
            g.setColor(new Color(0, 0, 0, 150));
            g.drawString(text, (float) tx + 2, (float) ty + 2.5f);
            g.setColor(hoverP > 0.5 ? new Color(0xFFF1B8) : Color.WHITE);
            g.drawString(text, (float) tx, (float) ty);
            g.dispose();
        }
    }

    /** Ikon kecil bergaya kartun: bentuk berwarna dengan garis tepi tinta. */
    static void paintIcon(Graphics2D g, Icon icon, double cx, double cy, double r, double hot) {
        Color fill = new Color(255, (int) (214 - 20 * hot), (int) (80 - 30 * hot));
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Shape s;
        switch (icon) {
            case PLAY, RESUME -> {
                Path2D p = new Path2D.Double();
                p.moveTo(cx - r * 0.6, cy - r);
                p.lineTo(cx + r * 0.95, cy);
                p.lineTo(cx - r * 0.6, cy + r);
                p.closePath();
                s = p;
            }
            case BOOK -> {
                Path2D p = new Path2D.Double();
                p.moveTo(cx - r, cy - r * 0.75);
                p.quadTo(cx - r * 0.5, cy - r * 0.95, cx, cy - r * 0.6);
                p.quadTo(cx + r * 0.5, cy - r * 0.95, cx + r, cy - r * 0.75);
                p.lineTo(cx + r, cy + r * 0.8);
                p.quadTo(cx + r * 0.5, cy + r * 0.55, cx, cy + r * 0.9);
                p.quadTo(cx - r * 0.5, cy + r * 0.55, cx - r, cy + r * 0.8);
                p.closePath();
                s = p;
            }
            case DOOR -> {
                Path2D p = new Path2D.Double();
                p.append(new RoundRectangle2D.Double(cx - r * 0.7, cy - r, r * 1.4, r * 2, r * 0.9, r * 0.5), false);
                s = p;
            }
            case RESTART -> {
                g.setColor(INK);
                g.setStroke(new BasicStroke(5.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new java.awt.geom.Arc2D.Double(cx - r * 0.85, cy - r * 0.85, r * 1.7, r * 1.7, 60, 270, java.awt.geom.Arc2D.OPEN));
                g.setColor(fill);
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new java.awt.geom.Arc2D.Double(cx - r * 0.85, cy - r * 0.85, r * 1.7, r * 1.7, 60, 270, java.awt.geom.Arc2D.OPEN));
                Path2D p = new Path2D.Double();
                p.moveTo(cx + r * 0.1, cy - r * 1.25);
                p.lineTo(cx + r * 0.95, cy - r * 0.75);
                p.lineTo(cx + r * 0.1, cy - r * 0.25);
                p.closePath();
                s = p;
            }
            case HOME -> {
                Path2D p = new Path2D.Double();
                p.moveTo(cx, cy - r);
                p.lineTo(cx + r, cy - r * 0.1);
                p.lineTo(cx + r * 0.7, cy - r * 0.1);
                p.lineTo(cx + r * 0.7, cy + r * 0.9);
                p.lineTo(cx - r * 0.7, cy + r * 0.9);
                p.lineTo(cx - r * 0.7, cy - r * 0.1);
                p.lineTo(cx - r, cy - r * 0.1);
                p.closePath();
                s = p;
            }
            case BACK -> {
                Path2D p = new Path2D.Double();
                p.moveTo(cx + r * 0.8, cy - r * 0.75);
                p.lineTo(cx - r * 0.9, cy);
                p.lineTo(cx + r * 0.8, cy + r * 0.75);
                p.closePath();
                s = p;
            }
            case MAP -> {
                // peta lipat tiga
                Path2D p = new Path2D.Double();
                p.moveTo(cx - r, cy - r * 0.7);
                p.lineTo(cx - r * 0.35, cy - r * 0.95);
                p.lineTo(cx + r * 0.35, cy - r * 0.7);
                p.lineTo(cx + r, cy - r * 0.95);
                p.lineTo(cx + r, cy + r * 0.7);
                p.lineTo(cx + r * 0.35, cy + r * 0.95);
                p.lineTo(cx - r * 0.35, cy + r * 0.7);
                p.lineTo(cx - r, cy + r * 0.95);
                p.closePath();
                g.setColor(fill);
                g.fill(p);
                g.setColor(INK);
                g.draw(p);
                g.draw(new java.awt.geom.Line2D.Double(cx - r * 0.35, cy - r * 0.95, cx - r * 0.35, cy + r * 0.7));
                g.draw(new java.awt.geom.Line2D.Double(cx + r * 0.35, cy - r * 0.7, cx + r * 0.35, cy + r * 0.95));
                return;
            }
            case PENCIL -> {
                Path2D p = new Path2D.Double();
                p.moveTo(cx + r * 0.55, cy - r * 1.0);
                p.lineTo(cx + r * 1.0, cy - r * 0.55);
                p.lineTo(cx - r * 0.45, cy + r * 0.9);
                p.lineTo(cx - r * 1.0, cy + r * 1.0);
                p.lineTo(cx - r * 0.9, cy + r * 0.45);
                p.closePath();
                s = p;
            }
            default -> {
                return;
            }
        }
        g.setColor(fill);
        g.fill(s);
        g.setColor(INK);
        g.draw(s);
        if (icon == Icon.DOOR) {
            g.fill(new Ellipse2D.Double(cx + r * 0.2, cy - 1.5, 3.2, 3.2));
        }
    }
}
