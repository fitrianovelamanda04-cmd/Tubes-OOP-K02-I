package bomberman.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Logo "NANGOR BLAST" bertema tambang, bom, dan lava. Tiga gaya:
 * 1 = huruf batu 3D dengan huruf O berupa bom dan retakan lava,
 * 2 = dua baris: NANGOR batu, BLAST lava meleleh dengan ledakan di belakangnya,
 * 3 = papan tambang berpaku dengan garis bahaya kuning-hitam dan helm.
 * Bagian statis digambar sekali ke cache; yang beranimasi (percikan sumbu, cahaya) digambar langsung.
 */
final class LogoPainter {
    /** Gaya yang dipakai menu (1, 2, atau 3). */
    static final int STYLE = 2;

    private static final Color INK = new Color(0x1B1215);
    private static final double DESIGN_W = 760;
    // cukup tinggi untuk tetesan lava gaya 2 (sampai y ~267) supaya tidak terpotong di tepi bawah cache
    private static final double DESIGN_H = 274;

    private final Map<String, BufferedImage> cache = new HashMap<>();
    // posisi percikan sumbu pada ruang desain (diisi saat membuat cache)
    private final Map<Integer, Point2D> sparkAt = new HashMap<>();

    /** Tinggi logo (piksel) untuk lebar tertentu. */
    static int heightFor(int width) {
        return (int) Math.round(width * DESIGN_H / DESIGN_W);
    }

    /** Menggambar logo dengan tepi atas-kiri di (x, y) dan lebar width. */
    void paint(Graphics2D g, int x, int y, int width, int style, double t) {
        int h = heightFor(width);
        String key = style + ":" + width;
        BufferedImage img = cache.get(key);
        if (img == null) {
            img = new BufferedImage(Math.max(1, width), Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
            Graphics2D ig = img.createGraphics();
            try {
                CartoonPainter.enableQuality(ig);
                ig.scale(width / DESIGN_W, width / DESIGN_W);
                render(ig, style);
            } finally {
                ig.dispose();
            }
            cache.put(key, img);
        }
        double k = width / DESIGN_W;
        // cahaya api berdenyut di belakang
        Graphics2D g2 = (Graphics2D) g.create();
        float glow = (float) (0.55 + 0.25 * Math.sin(t * 2.6));
        g2.setPaint(new RadialGradientPaint(new Point2D.Double(x + width / 2.0, y + h * 0.55), (float) (width * 0.55),
                new float[] {0f, 1f}, new Color[] {new Color(255, 120, 30, (int) (130 * glow)), new Color(255, 120, 30, 0)}));
        g2.fillRect(x - width / 8, y - h / 3, width + width / 4, h + h * 2 / 3);
        g2.drawImage(img, x, y, null);
        // percikan di ujung sumbu bom
        Point2D sp = sparkAt.get(style);
        if (sp != null) {
            double sx = x + sp.getX() * k;
            double sy = y + sp.getY() * k;
            double pulse = 0.6 + 0.4 * Math.sin(t * 22);
            double r = 11 * k * (0.8 + 0.4 * pulse);
            g2.setPaint(new RadialGradientPaint(new Point2D.Double(sx, sy), (float) (r * 2.2),
                    new float[] {0f, 1f}, new Color[] {new Color(255, 230, 120, 230), new Color(255, 140, 30, 0)}));
            g2.fill(new Ellipse2D.Double(sx - r * 2.2, sy - r * 2.2, r * 4.4, r * 4.4));
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(sx - r * 0.35, sy - r * 0.35, r * 0.7, r * 0.7));
            for (int i = 0; i < 5; i++) {
                double ph = (t * 1.6 + i * 0.2) % 1.0;
                double ang = -Math.PI / 2 + (i - 2) * 0.55 + Math.sin(t * 3 + i) * 0.1;
                double d = r * (0.8 + 3.2 * ph);
                double rr = Math.max(0.6, 2.2 * k * (1 - ph));
                g2.setColor(new Color(255, 200 - (int) (ph * 100), 60, (int) (230 * (1 - ph))));
                g2.fill(new Ellipse2D.Double(sx + Math.cos(ang) * d - rr, sy + Math.sin(ang) * d - rr, rr * 2, rr * 2));
            }
        }
        g2.dispose();
    }

    // ========== Render per gaya ==========

    private void render(Graphics2D g, int style) {
        switch (style) {
            case 2 -> style2(g);
            case 3 -> style3(g);
            default -> style1(g);
        }
    }

    private static Shape textShape(String text, float size, double x, double y) {
        Font f = Fonts.display(size);
        FontRenderContext frc = new FontRenderContext(null, true, true);
        GlyphVector gv = f.createGlyphVector(frc, text);
        Shape s = gv.getOutline();
        return AffineTransform.getTranslateInstance(x, y).createTransformedShape(s);
    }

    private static double textWidth(String text, float size) {
        Font f = Fonts.display(size);
        FontRenderContext frc = new FontRenderContext(null, true, true);
        return f.createGlyphVector(frc, text).getLogicalBounds().getWidth();
    }

    /** Huruf tebal 3D: sisi samping bertingkat lalu muka bergradasi. */
    private static void extruded(Graphics2D g, Shape shape, int depth, Color sideTop, Color sideBottom,
                                 Color faceTop, Color faceBottom) {
        Rectangle2D b = shape.getBounds2D();
        g.setColor(INK);
        g.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Graphics2D o = (Graphics2D) g.create();
        o.translate(0, depth);
        o.draw(shape);
        o.dispose();
        g.draw(shape);
        for (int k = depth; k >= 1; k--) {
            Graphics2D e = (Graphics2D) g.create();
            e.translate(0, k);
            float f = k / (float) depth;
            e.setColor(mix(sideTop, sideBottom, f));
            e.fill(shape);
            e.dispose();
        }
        g.setPaint(new GradientPaint(0, (float) b.getMinY(), faceTop, 0, (float) b.getMaxY(), faceBottom));
        g.fill(shape);
        g.setColor(new Color(255, 255, 255, 90));
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Graphics2D hl = (Graphics2D) g.create();
        hl.clip(shape);
        hl.translate(0, 2.5);
        hl.draw(shape);
        hl.dispose();
        g.setColor(INK);
        g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }

    private static Color mix(Color a, Color b, float f) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * f),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * f),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * f));
    }

    private static void lavaCracks(Graphics2D g, Shape clipShape, long seed, double scale) {
        Graphics2D c = (Graphics2D) g.create();
        c.clip(clipShape);
        Rectangle2D b = clipShape.getBounds2D();
        java.util.Random r = new java.util.Random(seed);
        for (int pass = 0; pass < 2; pass++) {
            c.setStroke(new BasicStroke(pass == 0 ? 5.5f : 2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            c.setColor(pass == 0 ? new Color(255, 110, 20, 200) : new Color(255, 236, 150));
            r.setSeed(seed);
            for (int i = 0; i < 9; i++) {
                double x = b.getMinX() + r.nextDouble() * b.getWidth();
                double y = b.getMinY() + r.nextDouble() * b.getHeight();
                Path2D p = new Path2D.Double();
                p.moveTo(x, y);
                for (int k = 0; k < 3; k++) {
                    x += (r.nextDouble() - 0.5) * 34 * scale;
                    y += (r.nextDouble() - 0.2) * 28 * scale;
                    p.lineTo(x, y);
                }
                c.draw(p);
            }
        }
        c.dispose();
    }

    private void bomb(Graphics2D g, double cx, double cy, double r, int style) {
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new Ellipse2D.Double(cx - r * 0.9, cy + r * 0.85, r * 1.8, r * 0.3));
        // sisi bom untuk kesan 3D
        for (int k = 8; k >= 1; k--) {
            g.setColor(mix(new Color(0x5A5F6E), new Color(0x1B1F2B), k / 8f));
            g.fill(new Ellipse2D.Double(cx - r, cy - r + k, r * 2, r * 2));
        }
        Ellipse2D body = new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx - r * 0.35, cy - r * 0.4), (float) (r * 1.5),
                new float[] {0f, 1f}, new Color[] {new Color(0xB8C0D4), new Color(0x2B2D42)}));
        g.fill(body);
        g.setColor(INK);
        g.setStroke(new BasicStroke(5f));
        g.draw(body);
        g.setColor(new Color(255, 255, 255, 190));
        g.fill(new Ellipse2D.Double(cx - r * 0.62, cy - r * 0.66, r * 0.5, r * 0.34));
        // tengkorak kecil di badan bom
        g.setColor(new Color(255, 230, 190));
        g.fill(new Ellipse2D.Double(cx - r * 0.28, cy - r * 0.12, r * 0.56, r * 0.5));
        g.setColor(INK);
        g.fill(new Ellipse2D.Double(cx - r * 0.18, cy + r * 0.04, r * 0.14, r * 0.16));
        g.fill(new Ellipse2D.Double(cx + r * 0.04, cy + r * 0.04, r * 0.14, r * 0.16));
        // leher dan sumbu
        g.setColor(INK);
        g.fill(new RoundRectangle2D.Double(cx - r * 0.3, cy - r * 1.18, r * 0.6, r * 0.34, 8, 8));
        Path2D wick = new Path2D.Double();
        wick.moveTo(cx + r * 0.05, cy - r * 1.15);
        wick.quadTo(cx + r * 0.4, cy - r * 1.75, cx + r * 0.95, cy - r * 1.55);
        g.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(INK);
        g.draw(wick);
        g.setStroke(new BasicStroke(4.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0xD8B58A));
        g.draw(wick);
        sparkAt.put(style, new Point2D.Double(cx + r * 0.95, cy - r * 1.55));
    }

    // ----- Gaya 1: satu baris, huruf batu 3D, O = bom, retakan lava -----
    private void style1(Graphics2D g) {
        float size = 80;
        String left = "NANG";
        String right = "R BLAST";
        double wl = textWidth(left, size);
        double bombD = size * 0.78;
        double gap = 6;
        double wr = textWidth(right, size);
        double total = wl + gap + bombD + gap + wr;
        double x0 = (DESIGN_W - total) / 2;
        double base = 175;
        Shape sl = textShape(left, size, x0, base);
        Shape sr = textShape(right, size, x0 + wl + gap + bombD + gap, base);
        Path2D all = new Path2D.Double();
        all.append(sl, false);
        all.append(sr, false);
        Color sideTop = new Color(0xB5441A);
        Color sideBottom = new Color(0x5C1F0C);
        extruded(g, sl, 14, sideTop, sideBottom, new Color(0xFFD27A), new Color(0xF2791F));
        extruded(g, sr, 14, sideTop, sideBottom, new Color(0xFFD27A), new Color(0xF2791F));
        lavaCracks(g, sl, 7, 1.0);
        lavaCracks(g, sr, 11, 1.0);
        // retakan lava di sisi batu tidak ditumpuk lagi di tepi
        g.setColor(INK);
        g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(sl);
        g.draw(sr);
        double cx = x0 + wl + gap + bombD / 2;
        bomb(g, cx, base - size * 0.36, bombD / 2, 1);
        // garis bawah lava
        g.setPaint(new GradientPaint(0, (float) (base + 24), new Color(0xFFD166), 0, (float) (base + 36), new Color(0xFF3B1F)));
        g.fill(new RoundRectangle2D.Double(x0 + 20, base + 26, total - 40, 8, 8, 8));
    }

    // ----- Gaya 2: dua baris, BLAST lava meleleh -----
    private void style2(Graphics2D g) {
        // ledakan bergerigi di belakang BLAST
        Path2D burst = new Path2D.Double();
        double bx = DESIGN_W / 2, by = 150;
        for (int i = 0; i < 28; i++) {
            double rr = i % 2 == 0 ? 330 : 255;
            double ang = i * Math.PI / 14;
            double px = bx + Math.cos(ang) * rr;
            double py = by + Math.sin(ang) * rr * 0.36;
            if (i == 0) {
                burst.moveTo(px, py);
            } else {
                burst.lineTo(px, py);
            }
        }
        burst.closePath();
        g.setPaint(new GradientPaint(0, 60, new Color(0xFFE066), 0, 240, new Color(0xE5381A)));
        g.fill(burst);
        g.setColor(INK);
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(burst);

        // NANGOR: batu abu-abu
        float s1 = 66;
        double w1 = textWidth("NANGOR", s1);
        Shape top = textShape("NANGOR", s1, (DESIGN_W - w1) / 2, 92);
        extruded(g, top, 10, new Color(0x6B5A63), new Color(0x2A2026), new Color(0xE0D4DA), new Color(0x8D7B86));
        // BLAST: lava
        float s2 = 138;
        double w2 = textWidth("BLAST", s2);
        double x2 = (DESIGN_W - w2) / 2;
        Shape blast = textShape("BLAST", s2, x2, 214);
        extruded(g, blast, 14, new Color(0xB0230F), new Color(0x4A0E08), new Color(0xFFF08A), new Color(0xFF4A12));
        lavaCracks(g, blast, 21, 0.8);
        g.setColor(INK);
        g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(blast);
        // tetesan lava di bawah huruf
        double[] dx = {0.12, 0.31, 0.47, 0.66, 0.84};
        double[] dl = {18, 30, 14, 26, 20};
        for (int i = 0; i < dx.length; i++) {
            double px = x2 + w2 * dx[i];
            double py = 214 + 14;
            g.setPaint(new GradientPaint(0, (float) py, new Color(0xFF6B1A), 0, (float) (py + dl[i]), new Color(0xFFD166)));
            Path2D drop = new Path2D.Double();
            drop.moveTo(px - 5, py);
            drop.lineTo(px + 5, py);
            drop.curveTo(px + 6, py + dl[i] * 0.6, px + 7, py + dl[i], px, py + dl[i]);
            drop.curveTo(px - 7, py + dl[i], px - 6, py + dl[i] * 0.6, px - 5, py);
            g.fill(drop);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.4f));
            g.draw(drop);
        }
        // dua bom kecil di sisi
        bomb(g, x2 - 34, 176, 22, 2);
        bomb(g, x2 + w2 + 34, 176, 22, 3);
    }

    // ----- Gaya 3: papan tambang berpaku -----
    private void style3(Graphics2D g) {
        RoundRectangle2D plate = new RoundRectangle2D.Double(36, 46, DESIGN_W - 72, 176, 34, 34);
        g.setColor(new Color(0, 0, 0, 100));
        g.fill(new RoundRectangle2D.Double(36, 56, DESIGN_W - 72, 176, 34, 34));
        g.setPaint(new GradientPaint(0, 46, new Color(0x6B5C64), 0, 222, new Color(0x2E2429)));
        g.fill(plate);
        // garis bahaya kuning-hitam di tepi atas dan bawah
        Graphics2D c = (Graphics2D) g.create();
        c.clip(plate);
        for (int band = 0; band < 2; band++) {
            double yy = band == 0 ? 46 : 204;
            for (double x = 20; x < DESIGN_W; x += 34) {
                Path2D st = new Path2D.Double();
                st.moveTo(x, yy + 18);
                st.lineTo(x + 17, yy + 18);
                st.lineTo(x + 34, yy);
                st.lineTo(x + 17, yy);
                st.closePath();
                c.setColor(new Color(0xFFC300));
                c.fill(st);
            }
            c.setColor(INK);
            c.setStroke(new BasicStroke(3f));
            c.drawLine(36, (int) (band == 0 ? 64 : 204), (int) (DESIGN_W - 36), (int) (band == 0 ? 64 : 204));
        }
        c.dispose();
        g.setColor(INK);
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(plate);
        g.setColor(new Color(255, 255, 255, 60));
        g.setStroke(new BasicStroke(2.4f));
        g.draw(new RoundRectangle2D.Double(41, 51, DESIGN_W - 82, 166, 30, 30));
        // paku keling di sudut
        for (double[] p : new double[][] {{62, 92}, {DESIGN_W - 62, 92}, {62, 180}, {DESIGN_W - 62, 180}}) {
            g.setPaint(new GradientPaint((float) p[0], (float) p[1] - 7, new Color(0xD7DCE5), (float) p[0], (float) p[1] + 7, new Color(0x6C757D)));
            g.fill(new Ellipse2D.Double(p[0] - 8, p[1] - 8, 16, 16));
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.2f));
            g.draw(new Ellipse2D.Double(p[0] - 8, p[1] - 8, 16, 16));
        }
        // teks dua warna di dalam papan
        float size = 84;
        double wA = textWidth("NANGOR", size);
        double wB = textWidth("BLAST", size);
        double gap = 24;
        double x0 = (DESIGN_W - (wA + gap + wB)) / 2;
        Shape a = textShape("NANGOR", size, x0, 172);
        Shape b = textShape("BLAST", size, x0 + wA + gap, 172);
        extruded(g, a, 9, new Color(0x8A7A00), new Color(0x3A3000), new Color(0xFFF3A0), new Color(0xFFC300));
        extruded(g, b, 9, new Color(0xB5441A), new Color(0x5C1F0C), new Color(0xFFB36B), new Color(0xE5381A));
        // bom di atas tengah sebagai pengganti titik, plus helm
        bomb(g, DESIGN_W / 2, 52, 24, 3);
        // helm tambang kecil di kiri atas papan
        Path2D helm = new Path2D.Double();
        helm.moveTo(88, 52);
        helm.curveTo(88, 8, 148, 8, 148, 52);
        helm.closePath();
        g.setColor(new Color(0xFFD60A));
        g.fill(helm);
        g.setColor(INK);
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(helm);
        g.drawLine(80, 52, 156, 52);
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(111, 22, 14, 14));
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.6f));
        g.draw(new Ellipse2D.Double(111, 22, 14, 14));
    }
}
