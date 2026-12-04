package bomberman.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Gambar power-up di lantai: lempeng melayang berwarna dengan ikon yang khas untuk tiap jenis. */
final class PowerUpPainter {
    private static final Color INK = new Color(0x1B1215);

    enum Kind { BOMB_UP, FIRE_UP, SPEED_UP, REMOTE, HEART }

    private PowerUpPainter() { }

    static void paint(Graphics2D g, Kind kind, int x, int y, int s) {
        Color base = switch (kind) {
            case BOMB_UP -> new Color(0x4361EE);
            case FIRE_UP -> new Color(0xFF7B2C);
            case SPEED_UP -> new Color(0x2DC653);
            case REMOTE -> new Color(0x9B5DE5);
            case HEART -> new Color(0xFF4D6D);
        };
        long t = System.currentTimeMillis();
        double bob = Math.sin(t / 260.0 + kind.ordinal()) * s * 0.035;
        double u = s / 48.0;
        Graphics2D c = (Graphics2D) g.create();
        try {
            c.translate(x + s / 2.0, y + s / 2.0 + bob);
            c.scale(u, u);
            // bayangan di lantai
            c.setColor(new Color(0, 0, 0, 70));
            c.fill(new Ellipse2D.Double(-15, 17 - bob / u, 30, 8));
            // cahaya berdenyut
            float glow = (float) (0.28 + 0.12 * Math.sin(t / 200.0));
            c.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), (int) (glow * 255)));
            c.fill(new Ellipse2D.Double(-24, -24, 48, 48));
            // lempeng
            RoundRectangle2D plate = new RoundRectangle2D.Double(-18, -18, 36, 36, 14, 14);
            c.setPaint(new GradientPaint(0, -18, base.brighter(), 0, 18, base.darker()));
            c.fill(plate);
            c.setColor(INK);
            c.setStroke(new BasicStroke(3f));
            c.draw(plate);
            c.setColor(new Color(255, 255, 255, 90));
            c.fill(new RoundRectangle2D.Double(-14, -15, 28, 8, 8, 8));
            icon(c, kind);
        } finally {
            c.dispose();
        }
    }

    private static void icon(Graphics2D g, Kind kind) {
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (kind) {
            case HEART -> {
                Path2D h = new Path2D.Double();
                double s = 22, x = -s / 2, y = -s / 2 + 1;
                h.moveTo(x + s / 2, y + s * 0.95);
                h.curveTo(x - s * 0.25, y + s * 0.45, x + s * 0.05, y - s * 0.20, x + s / 2, y + s * 0.25);
                h.curveTo(x + s * 0.95, y - s * 0.20, x + s * 1.25, y + s * 0.45, x + s / 2, y + s * 0.95);
                g.setColor(Color.WHITE);
                g.fill(h);
                g.setColor(INK);
                g.draw(h);
                g.setColor(new Color(0xFF4D6D));
                g.fill(new Ellipse2D.Double(-6, -5, 4, 4));
            }
            case BOMB_UP -> {
                g.translate(-2, 3);
                g.scale(0.5, 0.5);
                HudPainter.paintBombIcon(g, 0, 0, 0, 1.0, true);
                g.scale(2, 2);
                g.translate(2, -3);
                // lencana plus
                g.setColor(new Color(0xFFD166));
                g.fill(new Ellipse2D.Double(3, -14, 12, 12));
                g.setColor(INK);
                g.draw(new Ellipse2D.Double(3, -14, 12, 12));
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(6, -8, 12, -8));
                g.draw(new Line2D.Double(9, -11, 9, -5));
            }
            case FIRE_UP -> {
                Path2D f = new Path2D.Double();
                f.moveTo(0, -13);
                f.curveTo(3, -7, 11, -3, 9, 5);
                f.curveTo(8, 11, 3, 13, 0, 13);
                f.curveTo(-4, 13, -10, 10, -9, 3);
                f.curveTo(-8, -1, -4, -3, -4, -8);
                f.curveTo(-2, -6, -1, -5, 0, -13);
                g.setColor(new Color(0xFFD166));
                g.fill(f);
                g.setColor(INK);
                g.draw(f);
                Path2D in = new Path2D.Double();
                in.moveTo(0, -1);
                in.curveTo(3, 2, 5, 5, 3, 9);
                in.curveTo(1, 11, -4, 10, -4, 6);
                in.curveTo(-4, 3, -1, 2, 0, -1);
                g.setColor(Color.WHITE);
                g.fill(in);
            }
            case SPEED_UP -> {
                Path2D b = new Path2D.Double();
                b.moveTo(3, -14);
                b.lineTo(-8, 2);
                b.lineTo(-1, 2);
                b.lineTo(-4, 14);
                b.lineTo(9, -3);
                b.lineTo(2, -3);
                b.closePath();
                g.setColor(new Color(0xFFF3B0));
                g.fill(b);
                g.setColor(INK);
                g.draw(b);
            }
            case REMOTE -> {
                // gelombang sinyal
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new java.awt.geom.Arc2D.Double(-8, -15, 16, 16, 40, 100, java.awt.geom.Arc2D.OPEN));
                g.draw(new java.awt.geom.Arc2D.Double(-12, -19, 24, 24, 40, 100, java.awt.geom.Arc2D.OPEN));
                // antena
                g.setColor(INK);
                g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(-6, -2, -6, -8));
                g.setColor(new Color(0xFF4D6D));
                g.fill(new Ellipse2D.Double(-8.5, -11.5, 5, 5));
                // badan detonator
                RoundRectangle2D body = new RoundRectangle2D.Double(-10, -3, 20, 18, 6, 6);
                g.setColor(new Color(0x3C096C));
                g.fill(body);
                g.setColor(INK);
                g.setStroke(new BasicStroke(2f));
                g.draw(body);
                // tombol merah besar
                g.setColor(new Color(0x240046));
                g.fill(new Ellipse2D.Double(-6, 0, 12, 12));
                g.setPaint(new GradientPaint(0, 1, new Color(0xFF8FA3), 0, 11, new Color(0xE5173F)));
                g.fill(new Ellipse2D.Double(-5, 0, 10, 10));
                g.setColor(INK);
                g.setStroke(new BasicStroke(1.4f));
                g.draw(new Ellipse2D.Double(-5, 0, 10, 10));
            }
            default -> { }
        }
    }
}
