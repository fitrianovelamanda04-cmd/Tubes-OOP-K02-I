package bomberman.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Gambar mini sebuah map dari grid karakternya (# D R . H P E C B X). Dipakai untuk preview
 * di layar Pilih Map dan untuk grid di Map Maker. Hanya menggambar; tidak membaca file.
 */
final class MapThumb {
    private static final Color INK = new Color(0x1B1215);
    static final Color FLOOR = new Color(0x3A2D30);
    static final Color FLOOR_ALT = new Color(0x34282B);

    private MapThumb() { }

    static void paint(Graphics2D g, List<String> lines, double x, double y, double cell) {
        for (int r = 0; r < lines.size(); r++) {
            String row = lines.get(r);
            for (int c = 0; c < row.length(); c++) {
                paintCell(g, row.charAt(c), x + c * cell, y + r * cell, cell, (r + c) % 2 == 0);
            }
        }
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.4f));
        int cols = lines.isEmpty() ? 0 : lines.get(0).length();
        g.draw(new Rectangle2D.Double(x, y, cols * cell, lines.size() * cell));
    }

    /** Satu petak. Simbol objek (P/E/C/B/X) digambar di atas lantai. */
    static void paintCell(Graphics2D g, char symbol, double x, double y, double s, boolean alt) {
        g.setColor(alt ? FLOOR : FLOOR_ALT);
        g.fill(new Rectangle2D.Double(x, y, s, s));
        double p = Math.max(1, s * 0.06);
        float stroke = (float) Math.max(1.2, s * 0.06);
        switch (symbol) {
            case '#' -> {
                block(g, x, y, s, new Color(0x6B5A5F), new Color(0x4A3B40));
            }
            case 'R' -> {
                block(g, x, y, s, new Color(0x9AA0AC), new Color(0x5D6470));
                g.setColor(INK);
                double rr = s * 0.09;
                for (double[] q : new double[][] {{0.25, 0.25}, {0.75, 0.25}, {0.25, 0.75}, {0.75, 0.75}}) {
                    g.fill(new Ellipse2D.Double(x + s * q[0] - rr, y + s * q[1] - rr, rr * 2, rr * 2));
                }
            }
            case 'D' -> {
                block(g, x, y, s, new Color(0xFFB347), new Color(0xE07A1F));
                g.setColor(new Color(0x9A4A10));
                g.setStroke(new BasicStroke(stroke * 0.8f));
                g.draw(new java.awt.geom.Line2D.Double(x + p * 2, y + s * 0.5, x + s - p * 2, y + s * 0.5));
            }
            case 'H' -> {
                // lava: kolam merah gelap dengan gelembung, beda jelas dari blok hancur (oranye kotak)
                g.setPaint(new GradientPaint((float) x, (float) y, new Color(0xE0391A), (float) x, (float) (y + s), new Color(0x8A1508)));
                g.fill(new Rectangle2D.Double(x, y, s, s));
                g.setColor(new Color(0xFFB347));
                g.fill(new Ellipse2D.Double(x + s * 0.18, y + s * 0.22, s * 0.26, s * 0.2));
                g.fill(new Ellipse2D.Double(x + s * 0.55, y + s * 0.58, s * 0.22, s * 0.16));
                g.setColor(new Color(255, 240, 190, 200));
                g.fill(new Ellipse2D.Double(x + s * 0.62, y + s * 0.2, s * 0.12, s * 0.1));
            }
            case 'P' -> {
                g.setColor(new Color(0xFF9F1C));
                g.fill(new Ellipse2D.Double(x + s * 0.2, y + s * 0.2, s * 0.6, s * 0.6));
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(x + s * 0.3, y + s * 0.22, s * 0.4, s * 0.22));
                outline(g, new Ellipse2D.Double(x + s * 0.2, y + s * 0.2, s * 0.6, s * 0.6), stroke);
            }
            case 'E' -> {
                Path2D crystal = new Path2D.Double();
                crystal.moveTo(x + s * 0.5, y + s * 0.15);
                crystal.lineTo(x + s * 0.8, y + s * 0.55);
                crystal.lineTo(x + s * 0.65, y + s * 0.85);
                crystal.lineTo(x + s * 0.35, y + s * 0.85);
                crystal.lineTo(x + s * 0.2, y + s * 0.55);
                crystal.closePath();
                g.setColor(new Color(0xB57BFF));
                g.fill(crystal);
                outline(g, crystal, stroke);
            }
            case 'C' -> {
                g.setColor(new Color(0x39FF6A));
                Ellipse2D body = new Ellipse2D.Double(x + s * 0.18, y + s * 0.3, s * 0.64, s * 0.5);
                g.fill(body);
                outline(g, body, stroke);
                g.setColor(INK);
                g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new java.awt.geom.QuadCurve2D.Double(x + s * 0.7, y + s * 0.35, x + s * 0.9, y + s * 0.05, x + s * 0.55, y + s * 0.12));
            }
            case 'B' -> {
                g.setColor(new Color(0xE63946));
                RoundRectangle2D boss = new RoundRectangle2D.Double(x + s * 0.12, y + s * 0.15, s * 0.76, s * 0.72, s * 0.3, s * 0.3);
                g.fill(boss);
                outline(g, boss, stroke);
                g.setColor(new Color(0xFFD166));
                g.fill(new Rectangle2D.Double(x + s * 0.28, y + s * 0.38, s * 0.14, s * 0.1));
                g.fill(new Rectangle2D.Double(x + s * 0.58, y + s * 0.38, s * 0.14, s * 0.1));
            }
            case 'X' -> {
                Ellipse2D ring = new Ellipse2D.Double(x + s * 0.16, y + s * 0.16, s * 0.68, s * 0.68);
                g.setColor(new Color(0x4CC3FF));
                g.fill(ring);
                g.setColor(new Color(0xE0F7FF));
                g.fill(new Ellipse2D.Double(x + s * 0.32, y + s * 0.32, s * 0.36, s * 0.36));
                outline(g, ring, stroke);
            }
            default -> { }
        }
    }

    private static void block(Graphics2D g, double x, double y, double s, Color top, Color side) {
        double p = Math.max(1, s * 0.05);
        RoundRectangle2D body = new RoundRectangle2D.Double(x + p, y + p, s - p * 2, s - p * 2, s * 0.2, s * 0.2);
        g.setColor(side);
        g.fill(body);
        g.setColor(top);
        g.fill(new RoundRectangle2D.Double(x + p, y + p, s - p * 2, (s - p * 2) * 0.72, s * 0.2, s * 0.2));
        outline(g, body, (float) Math.max(1.2, s * 0.05));
    }

    private static void outline(Graphics2D g, java.awt.Shape shape, float stroke) {
        g.setColor(INK);
        g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }
}
