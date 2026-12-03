package bomberman.gui;

import bomberman.view.Sprite;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/** Menggambar animasi mati (berputar, mengecil, naik, bintang) dan muncul kembali (cahaya turun + cincin). */
final class EffectPainter {
    private final CartoonPainter sprites;

    EffectPainter(CartoonPainter sprites) {
        this.sprites = sprites;
    }

    void paint(Graphics2D g, Effect e, long now, int x, int y, int s) {
        double raw = e.progress(now);
        if (raw < 0) {
            return; // belum mulai (efek muncul menunggu animasi mati selesai sebagian)
        }
        double p = Math.min(1.0, raw);
        if (e.kind() == Effect.Kind.DEATH) {
            death(g, p, x, y, s);
        } else {
            spawn(g, p, x, y, s);
        }
    }

    private void death(Graphics2D g, double p, int x, int y, int s) {
        // kilatan merah di awal
        if (p < 0.25) {
            float a = (float) (0.55 * (1 - p / 0.25));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g.setColor(new Color(0xFF3B30));
            g.fill(new Ellipse2D.Double(x - s * 0.1, y + s * 0.2, s * 1.2, s * 0.8));
            g.setComposite(AlphaComposite.SrcOver);
        }
        // player berputar, mengecil, dan naik lalu memudar
        double scale = Math.max(0.05, 1 - p * 0.95);
        double angle = p * Math.PI * 5;
        double cx = x + s / 2.0;
        double cy = y + s * 0.55 - p * s * 0.7;
        AffineTransform old = g.getTransform();
        g.translate(cx, cy);
        g.rotate(angle);
        g.scale(scale, scale);
        g.translate(-s / 2.0, -s * 0.55);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, 1 - p * p)));
        sprites.drawSprite(g, Sprite.player(new bomberman.model.Position(0, 0)), 0, 0, s);
        g.setComposite(AlphaComposite.SrcOver);
        g.setTransform(old);

        // bintang yang menyebar
        int n = 8;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + 0.4;
            double dist = s * (0.15 + 0.75 * p);
            double sx = x + s / 2.0 + Math.cos(a) * dist;
            double sy = y + s * 0.5 + Math.sin(a) * dist * 0.7;
            star(g, sx, sy, s * 0.14 * (1 - p * 0.6), new Color(i % 2 == 0 ? 0xFFD166 : 0xFF6B1A),
                    (float) Math.max(0, 1 - p));
        }
        // asap bulat di akhir
        if (p > 0.55) {
            double q = (p - 0.55) / 0.45;
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (0.5 * (1 - q))));
            g.setColor(new Color(0xCFC6CC));
            double r = s * (0.25 + 0.35 * q);
            g.fill(new Ellipse2D.Double(x + s / 2.0 - r, y + s * 0.45 - r - q * s * 0.2, r * 2, r * 2));
            g.setComposite(AlphaComposite.SrcOver);
        }
    }

    private void spawn(Graphics2D g, double p, int x, int y, int s) {
        double cx = x + s / 2.0;
        float fade = (float) Math.max(0, 1 - p);
        // tiang cahaya turun dari atas
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.75f * fade));
        double w = s * (0.7 - 0.25 * p);
        g.setPaint(new GradientPaint(0, (float) (y - s * 1.2), new Color(255, 245, 160, 0),
                0, (float) (y + s * 0.7), new Color(255, 245, 160, 230)));
        g.fill(new Rectangle2D.Double(cx - w / 2, y - s * 1.2, w, s * 1.9));
        g.setComposite(AlphaComposite.SrcOver);
        // cincin yang melebar di lantai
        double r = s * (0.25 + 0.65 * p);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade));
        g.setStroke(new BasicStroke((float) Math.max(2.0, s / 10.0 * (1 - p * 0.6))));
        g.setColor(new Color(0xFFD166));
        g.draw(new Ellipse2D.Double(cx - r, y + s * 0.78 - r * 0.38, r * 2, r * 0.76));
        g.setColor(new Color(0xFFF3B0));
        double r2 = r * 0.6;
        g.draw(new Ellipse2D.Double(cx - r2, y + s * 0.78 - r2 * 0.38, r2 * 2, r2 * 0.76));
        g.setComposite(AlphaComposite.SrcOver);
        // percikan naik
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI * 2 / 6;
            double sx = cx + Math.cos(a) * s * 0.35 * (1 - p * 0.3);
            double sy = y + s * 0.8 - p * s * (0.5 + 0.1 * (i % 3));
            star(g, sx, sy, s * 0.09, new Color(0xFFF3B0), fade);
        }
    }

    private void star(Graphics2D g, double cx, double cy, double r, Color color, float alpha) {
        Path2D star = new Path2D.Double();
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4;
            double rad = i % 2 == 0 ? r : r * 0.4;
            double px = cx + Math.cos(ang) * rad;
            double py = cy + Math.sin(ang) * rad;
            if (i == 0) {
                star.moveTo(px, py);
            } else {
                star.lineTo(px, py);
            }
        }
        star.closePath();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        g.setColor(color);
        g.fill(star);
        g.setComposite(AlphaComposite.SrcOver);
    }
}
