package bomberman.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Set;

/**
 * Efek visual Hades: pose tiap serangan, aura rentan (emas) atau perisai kebal (biru redup),
 * peringatan (telegraph) di lantai, dan efek serangan yang mengenai area. Murni gambar.
 */
final class BossFx {
    private static final Color INK = new Color(0x1B1215);
    private static final Color GOLD = new Color(0xFFD166);

    /** true saat Hades digambar di adegan menu: tanpa perisai kebal. */
    static boolean menuMode;
    private static final double[] smooth = {0, 0, 0, 1, 1};
    private static double smoothT;

    private BossFx() { }

    private static double t() {
        return System.currentTimeMillis() / 1000.0;
    }

    // ========== Pose badan (ruang 100 x 100, pivot di kaki) ==========

    /** Menerapkan transformasi pose pada g (ruang lokal 100 x 100). */
    static void applyPose(Graphics2D g, BossPose p) {
        double tt = t();
        double ox = 0, oy = 0, rot = 0, sx = 1, sy = 1;
        double dx = p.dCol(), dy = p.dRow();
        double pr = p.progress();
        switch (p.state()) {
            case "WARNING" -> {
                double wind = Math.min(1.0, pr * 1.4);
                switch (p.attack()) {
                    case "HeavyPunch" -> { // menarik lengan ke belakang
                        ox = -dx * 6 * wind;
                        oy = -dy * 3 * wind;
                        rot = -dx * 0.12 * wind;
                        sy = 1 - 0.05 * wind;
                    }
                    case "SpinAttack" -> { // bergetar dan mulai berputar
                        rot = Math.sin(tt * 35) * 0.06 * wind;
                        sx = 1 + Math.sin(tt * 30) * 0.04 * wind;
                    }
                    case "BeamAttack" -> { // membusung mengisi daya
                        sy = 1 + 0.04 * wind;
                        sx = 1 - 0.03 * wind;
                        ox = Math.sin(tt * 40) * 0.8;
                    }
                    case "GroundSlam" -> { // melompat naik
                        oy = -12 * wind;
                        sy = 1 + 0.06 * wind;
                    }
                    default -> ox = Math.sin(tt * 40) * 0.8;
                }
            }
            case "ATTACKING" -> {
                double hit = Math.sin(Math.min(1.0, pr) * Math.PI);
                switch (p.attack()) {
                    case "HeavyPunch" -> { // menghantam ke depan
                        ox = dx * 12 * hit;
                        oy = dy * 6 * hit;
                        rot = dx * 0.18 * hit;
                        sx = 1 + 0.05 * hit;
                    }
                    case "SpinAttack" -> { // berputar cepat
                        sx = Math.max(0.35, Math.abs(Math.cos(tt * 26)));
                        ox = 0;
                    }
                    case "BeamAttack" -> { // menembak dan mundur sedikit
                        ox = Math.sin(tt * 55) * 1.4;
                        sy = 1 + 0.03 * Math.sin(tt * 40);
                    }
                    case "GroundSlam" -> { // jatuh menghentak
                        double slam = pr < 0.25 ? 1 - pr / 0.25 : 0;
                        oy = -12 * slam + 3 * (1 - slam);
                        sy = 0.9 + 0.1 * slam;
                        sx = 1.08 - 0.08 * slam;
                    }
                    default -> { }
                }
            }
            case "COOLDOWN" -> {
                if (p.vulnerable()) { // kelelahan: membungkuk dan oleng
                    rot = Math.sin(tt * 3.2) * 0.05 + dx * 0.05;
                    oy = 4 + Math.sin(tt * 6) * 0.8;
                    sy = 0.93;
                    sx = 1.04;
                } else { // pulih: tegak kembali
                    oy = 1.5;
                    sy = 0.98;
                }
            }
            default -> {
                oy = Math.sin(tt * 2.2) * 1.0;
            }
        }
        // haluskan perpindahan antarpose (konstanta waktu ~70 ms) supaya tidak terlihat meloncat
        double now = tt;
        double dt = Math.min(0.1, Math.max(0, now - smoothT));
        smoothT = now;
        if (dt > 0.09 || p.is("MENU")) {
            smooth[0] = ox; smooth[1] = oy; smooth[2] = rot; smooth[3] = sx; smooth[4] = sy;
        } else {
            double k = 1 - Math.exp(-dt / 0.07);
            smooth[0] += (ox - smooth[0]) * k;
            smooth[1] += (oy - smooth[1]) * k;
            smooth[2] += (rot - smooth[2]) * k;
            smooth[3] += (sx - smooth[3]) * k;
            smooth[4] += (sy - smooth[4]) * k;
        }
        g.translate(50 + smooth[0], 95 + smooth[1]);
        g.rotate(smooth[2]);
        g.scale(smooth[3], smooth[4]);
        g.translate(-50, -95);
    }

    // ========== Aura dan overlay badan ==========

    /** Digambar di belakang badan: aura emas saat rentan. */
    static void aura(Graphics2D g, BossPose p) {
        if (!p.vulnerable()) {
            return;
        }
        double tt = t();
        boolean ending = p.vulnerableLeft() < 1.0;
        double pulse = 0.65 + 0.35 * Math.sin(tt * (ending ? 22 : 9));
        int a = (int) (110 + 110 * pulse);
        if (GfxQuality.low) {
            g.setColor(new Color(255, 200, 60, (int) (a * 0.45)));
            g.fill(new Ellipse2D.Double(-8, -4, 116, 116));
            return;
        }
        g.setPaint(new RadialGradientPaint(new Point2D.Double(50, 55), 66f,
                new float[] {0f, 0.55f, 1f},
                new Color[] {new Color(255, 214, 102, Math.min(255, a)), new Color(255, 183, 3, (int) (a * 0.55)), new Color(255, 183, 3, 0)}));
        g.fill(new Ellipse2D.Double(-18, -12, 136, 130));
        // percikan emas naik
        g.setColor(new Color(255, 236, 160, 220));
        for (int i = 0; i < 6; i++) {
            double ph = (tt * 0.9 + i / 6.0) % 1.0;
            double px = 18 + ((i * 37) % 64) + Math.sin(ph * 6 + i) * 4;
            double py = 92 - ph * 80;
            double r = 2.2 * (1 - ph) + 0.6;
            g.fill(new Ellipse2D.Double(px - r, py - r, r * 2, r * 2));
        }
    }

    /** Digambar di depan badan (tanpa pose): perisai kebal, muatan sinar, bintang pusing, tanda seru. */
    static void overlay(Graphics2D g, BossPose p) {
        double tt = t();
        if (p.vulnerable()) {
            // bintang berputar di atas kepala + uap
            for (int i = 0; i < 3; i++) {
                double ang = tt * 3.5 + i * Math.PI * 2 / 3;
                double sx = 50 + Math.cos(ang) * 16;
                double sy = 2 + Math.sin(ang) * 4;
                star(g, sx, sy, 5.0, GOLD);
            }
            g.setColor(new Color(235, 235, 240, 150));
            for (int k = 0; k < 3; k++) {
                double ph = (tt * 0.8 + k / 3.0) % 1.0;
                double r = 3 + ph * 6;
                g.fill(new Ellipse2D.Double(34 + k * 16 - r, 36 - ph * 20 - r, r * 2, r * 2));
            }
        } else if (!menuMode && !p.is("MENU")) {
            shield(g, p);
        }
        if (p.is("WARNING")) {
            // gelembung tanda seru berkedip di atas kepala
            boolean on = (System.currentTimeMillis() / 110) % 2 == 0;
            double bx = 50, by = -10;
            g.setColor(on ? new Color(0xE5173F) : new Color(0xFFD166));
            g.fill(new Ellipse2D.Double(bx - 11, by - 11, 22, 22));
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.4f));
            g.draw(new Ellipse2D.Double(bx - 11, by - 11, 22, 22));
            g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Color.WHITE);
            g.draw(new Line2D.Double(bx, by - 6, bx, by + 1));
            g.fill(new Ellipse2D.Double(bx - 1.8, by + 4, 3.6, 3.6));
        }
        if ("BeamAttack".equals(p.attack()) && (p.is("WARNING") || p.is("ATTACKING"))) {
            double charge = p.is("WARNING") ? p.progress() : 1.0;
            double r = 5 + 13 * charge + (p.is("ATTACKING") ? Math.sin(tt * 50) * 2 : 0);
            g.setPaint(new RadialGradientPaint(new Point2D.Double(50, 52), (float) (r * 1.8),
                    new float[] {0f, 0.45f, 1f},
                    new Color[] {new Color(255, 255, 255, 255), new Color(120, 230, 255, 200), new Color(60, 190, 255, 0)}));
            g.fill(new Ellipse2D.Double(50 - r * 1.8, 52 - r * 1.8, r * 3.6, r * 3.6));
        }
        if ("SpinAttack".equals(p.attack()) && p.is("ATTACKING")) {
            // garis kecepatan melingkar
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < 3; i++) {
                double a0 = tt * 520 + i * 120;
                g.setColor(new Color(255, 160, 60, 170));
                g.draw(new Arc2D.Double(-6, 20, 112, 70, a0, 70, Arc2D.OPEN));
            }
        }
    }

    private static void shield(Graphics2D g, BossPose p) {
        double tt = t();
        double flicker = p.is("ATTACKING") || p.is("WARNING") ? 1.0 : 0.85;
        int fill = (int) (36 * flicker);
        if (GfxQuality.low) {
            g.setColor(new Color(150, 200, 255, fill));
        } else {
            g.setPaint(new RadialGradientPaint(new Point2D.Double(50, 55), 58f,
                    new float[] {0f, 0.75f, 1f},
                    new Color[] {new Color(120, 180, 255, 0), new Color(120, 180, 255, fill), new Color(170, 215, 255, fill + 40)}));
        }
        Ellipse2D bubble = new Ellipse2D.Double(2, -4, 96, 106);
        g.fill(bubble);
        g.setColor(new Color(170, 215, 255, 150));
        g.setStroke(new BasicStroke(2.4f));
        g.draw(bubble);
        // kilau bergerak di tepi perisai
        g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(235, 245, 255, 190));
        g.draw(new Arc2D.Double(8, 2, 84, 94, (tt * 70) % 360, 38, Arc2D.OPEN));
        g.setColor(new Color(235, 245, 255, 110));
        g.draw(new Arc2D.Double(8, 2, 84, 94, (tt * 70 + 180) % 360, 22, Arc2D.OPEN));
    }

    private static void star(Graphics2D g, double cx, double cy, double r, Color c) {
        Path2D st = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double rr = i % 2 == 0 ? r : r * 0.45;
            double ang = -Math.PI / 2 + i * Math.PI / 5;
            double px = cx + Math.cos(ang) * rr, py = cy + Math.sin(ang) * rr;
            if (i == 0) {
                st.moveTo(px, py);
            } else {
                st.lineTo(px, py);
            }
        }
        st.closePath();
        g.setColor(c);
        g.fill(st);
        g.setColor(INK);
        g.setStroke(new BasicStroke(1.2f));
        g.draw(st);
    }

    // ========== Efek di lantai ==========

    /** Peringatan satu petak: garis bahaya merah-kuning yang makin terang menjelang serangan. */
    static void warningTile(Graphics2D g, int x, int y, int s, double progress) {
        double tt = t();
        double rate = 6 + 14 * progress;
        boolean on = Math.sin(tt * rate) > -0.2;
        int base = (int) (70 + 90 * progress);
        g.setColor(new Color(229, 23, 63, on ? base : base / 2));
        g.fillRect(x, y, s, s);
        java.awt.Shape clip = g.getClip();
        g.clipRect(x, y, s, s);
        g.setColor(new Color(255, 209, 102, on ? 120 : 60));
        double off = (tt * 30) % (s / 3.0);
        for (double k = -s; k < s * 2; k += s / 3.0) {
            Path2D band = new Path2D.Double();
            band.moveTo(x + k + off, y + s);
            band.lineTo(x + k + off + s / 6.0, y + s);
            band.lineTo(x + k + off + s + s / 6.0, y);
            band.lineTo(x + k + off + s, y);
            band.closePath();
            g.fill(band);
        }
        g.setClip(clip);
        g.setColor(new Color(255, 70, 90, on ? 255 : 150));
        g.setStroke(new BasicStroke(Math.max(2f, s / 12f)));
        g.drawRect(x + 1, y + 1, s - 2, s - 2);
    }

    /**
     * Efek serangan pada satu petak.
     *
     * @param tiles seluruh petak area serangan (untuk mengetahui arah sinar)
     * @param row,col petak ini
     */
    static void attackTile(Graphics2D g, int x, int y, int s, String attack, double progress,
                           Set<Long> tiles, int row, int col) {
        double tt = t();
        double fade = progress > 0.75 ? Math.max(0.0, (1 - progress) / 0.25) : 1.0;
        java.awt.Shape clip = g.getClip();
        g.clipRect(x - 2, y - 2, s + 4, s + 4);
        switch (attack) {
            case "BeamAttack" -> {
                boolean horiz = tiles.contains(key(row, col - 1)) || tiles.contains(key(row, col + 1));
                boolean vert = tiles.contains(key(row - 1, col)) || tiles.contains(key(row + 1, col));
                double flick = 0.85 + 0.15 * Math.sin(tt * 60);
                g.setColor(new Color(60, 190, 255, (int) (110 * fade * flick)));
                g.fillRect(x, y, s, s);
                double th = s * (0.46 + 0.1 * Math.sin(tt * 40));
                Rectangle2D core = horiz || !vert
                        ? new Rectangle2D.Double(x - 1, y + (s - th) / 2, s + 2, th)
                        : new Rectangle2D.Double(x + (s - th) / 2, y - 1, th, s + 2);
                g.setColor(new Color(120, 230, 255, (int) (230 * fade)));
                g.fill(core);
                double ith = th * 0.45;
                Rectangle2D inner = horiz || !vert
                        ? new Rectangle2D.Double(x - 1, y + (s - ith) / 2, s + 2, ith)
                        : new Rectangle2D.Double(x + (s - ith) / 2, y - 1, ith, s + 2);
                g.setColor(new Color(255, 255, 255, (int) (255 * fade)));
                g.fill(inner);
            }
            case "SpinAttack" -> {
                g.setColor(new Color(255, 110, 20, (int) (120 * fade)));
                g.fillRect(x, y, s, s);
                g.setStroke(new BasicStroke(Math.max(3f, s / 9f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int i = 0; i < 2; i++) {
                    g.setColor(new Color(255, 210, 90, (int) (230 * fade)));
                    g.draw(new Arc2D.Double(x + s * 0.12, y + s * 0.12, s * 0.76, s * 0.76,
                            tt * 600 + i * 180, 100, Arc2D.OPEN));
                }
            }
            case "GroundSlam" -> {
                g.setColor(new Color(176, 120, 60, (int) (110 * fade)));
                g.fillRect(x, y, s, s);
                g.setStroke(new BasicStroke(Math.max(3f, s / 10f)));
                for (int i = 0; i < 2; i++) {
                    double ph = Math.min(1.0, progress * 1.6 + i * 0.25);
                    double r = s * (0.15 + 0.5 * ph);
                    g.setColor(new Color(255, 214, 140, (int) (220 * (1 - ph) * fade + 20)));
                    g.draw(new Ellipse2D.Double(x + s / 2.0 - r, y + s / 2.0 - r, r * 2, r * 2));
                }
                crack(g, x, y, s, fade);
            }
            default -> { // HeavyPunch (dan lainnya): hantaman
                g.setColor(new Color(229, 60, 20, (int) (150 * fade)));
                g.fillRect(x, y, s, s);
                crack(g, x, y, s, fade);
                double burst = Math.max(0.0, 1 - progress * 2.2);
                g.setColor(new Color(255, 245, 190, (int) (230 * burst)));
                double r = s * (0.25 + 0.35 * (1 - burst));
                g.fill(new Ellipse2D.Double(x + s / 2.0 - r, y + s / 2.0 - r, r * 2, r * 2));
            }
        }
        g.setClip(clip);
        g.setColor(new Color(255, 120, 60, (int) (220 * fade)));
        g.setStroke(new BasicStroke(Math.max(2f, s / 14f)));
        g.drawRect(x + 1, y + 1, s - 2, s - 2);
    }

    private static void crack(Graphics2D g, int x, int y, int s, double fade) {
        g.setColor(new Color(40, 20, 15, (int) (200 * fade)));
        g.setStroke(new BasicStroke(Math.max(1.6f, s / 22f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double cx = x + s / 2.0, cy = y + s / 2.0;
        g.draw(new Line2D.Double(cx, cy, cx - s * 0.32, cy - s * 0.22));
        g.draw(new Line2D.Double(cx, cy, cx + s * 0.30, cy - s * 0.30));
        g.draw(new Line2D.Double(cx, cy, cx + s * 0.18, cy + s * 0.34));
        g.draw(new Line2D.Double(cx, cy, cx - s * 0.26, cy + s * 0.28));
    }

    static long key(int row, int col) {
        return ((long) row << 32) ^ (col & 0xffffffffL);
    }
}
