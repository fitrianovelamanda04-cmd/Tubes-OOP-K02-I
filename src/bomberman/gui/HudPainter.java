package bomberman.gui;

import bomberman.view.HudInfo;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Menggambar HUD bergaya kartun: hati berkilau, plakat skor, pilihan bom bergambar, dan jam. */
final class HudPainter {
    private static final Color INK = new Color(0x1B1215);
    private static final Color PLATE = new Color(0x3B2A2E);
    private static final Color PLATE_LIGHT = new Color(0x5A4146);
    private static final Color GOLD = new Color(0xFFD166);
    private static final String[] BOMBS = {"NORMAL", "PUMPED", "REMOTE"};

    // HUD hanya berubah saat nyawa, skor, detik, atau pilihan bom berubah; hasilnya di-cache sebagai gambar.
    private java.awt.image.BufferedImage hudCache;
    private String hudKey = "";

    void paint(Graphics2D g, HudInfo hud, int left, int width, int height) {
        int total = left * 2 + width;
        boolean urgent = hud.timeLeftSeconds() <= 30;
        String key = hud.lives() + "|" + hud.score() + "|" + hud.timeLeftSeconds() + "|" + hud.selectedBomb()
                + "|" + hud.playerTwoLives() + "|" + hud.playerTwoBomb()
                + "|" + left + "|" + width + "|" + height + "|" + (urgent ? (System.currentTimeMillis() / 400) % 2 : 0);
        if (hudCache == null || !key.equals(hudKey) || hudCache.getWidth() != total || hudCache.getHeight() != height) {
            if (hudCache == null || hudCache.getWidth() != total || hudCache.getHeight() != height) {
                hudCache = new java.awt.image.BufferedImage(Math.max(1, total), Math.max(1, height), java.awt.image.BufferedImage.TYPE_INT_ARGB);
            }
            Graphics2D hg = hudCache.createGraphics();
            try {
                hg.setComposite(java.awt.AlphaComposite.Clear);
                hg.fillRect(0, 0, hudCache.getWidth(), hudCache.getHeight());
                hg.setComposite(java.awt.AlphaComposite.SrcOver);
                CartoonPainter.enableQuality(hg);
                paintUncached(hg, hud, left, width, height);
            } finally {
                hg.dispose();
            }
            hudKey = key;
        }
        g.drawImage(hudCache, 0, 0, null);
    }

    private void paintUncached(Graphics2D g, HudInfo hud, int left, int width, int height) {
        // pita latar dengan garis lava di bawah
        g.setPaint(new GradientPaint(0, 0, new Color(0x2A1D20), 0, height, new Color(0x1B1215)));
        g.fillRect(0, 0, left * 2 + width, height);
        g.setColor(new Color(0xFF6B1A));
        g.fillRect(0, height - 3, left * 2 + width, 3);

        int cy = height / 2 - 1;
        if (hud.isMultiplayer()) {
            paintMultiplayer(g, hud, left, width, cy);
            return;
        }
        int livesWidth = Math.max(3, hud.lives()) * 32 + 14;
        int right = left + width;
        int clockLeft = right - 112;
        int bombsLeft = clockLeft - 12 - (BOMBS.length * 44 + (BOMBS.length - 1) * 6);
        // skor berada di tengah ruang yang tersisa di antara nyawa dan pilihan bom
        int scoreCx = (left + livesWidth + bombsLeft) / 2;

        drawLives(g, hud.lives(), left, cy);
        drawScore(g, hud.score(), scoreCx, cy);
        drawClock(g, hud, right, cy);
        drawBombs(g, hud.selectedBomb(), clockLeft - 12, cy);
    }

    // ===== Mode 2 pemain =====
    // [P1: nyawa + bom] [skor] [jam] [P2: nyawa + bom]; warna label mengikuti baju pemain.

    private static final Color P1_COLOR = new Color(0xFF9F1C);
    private static final Color P2_COLOR = new Color(0x4CC3FF);

    private void paintMultiplayer(Graphics2D g, HudInfo hud, int left, int width, int cy) {
        int right = left + width;
        int p1w = playerPanelWidth(hud.lives());
        int p2w = playerPanelWidth(hud.playerTwoLives());
        drawPlayerPanel(g, "P1", P1_COLOR, hud.lives(), hud.selectedBomb(), left, cy);
        drawPlayerPanel(g, "P2", P2_COLOR, hud.playerTwoLives(), hud.playerTwoBomb(), right - p2w, cy);
        // skor dan jam berdampingan di tengah ruang yang tersisa
        int midLeft = left + p1w;
        int midRight = right - p2w;
        int pair = 116 + 8 + 112;
        int start = midLeft + Math.max(0, (midRight - midLeft - pair) / 2);
        drawScore(g, hud.score(), start + 58, cy);
        drawClock(g, hud, start + pair, cy);
    }

    private static int playerPanelWidth(int lives) {
        return 38 + Math.max(3, lives) * 21 + 40;
    }

    private void drawPlayerPanel(Graphics2D g, String label, Color color, int lives, String bomb, int x, int cy) {
        int slots = Math.max(3, lives);
        int w = playerPanelWidth(lives);
        plate(g, x, cy - 22, w, 44);
        g.setFont(Fonts.display(20));
        outlined(g, label, x + 8, cy + 8, color, INK);
        for (int i = 0; i < slots; i++) {
            heart(g, x + 38 + i * 21, cy - 9, 18, i < lives);
        }
        int type = java.util.Arrays.asList(BOMBS).indexOf(bomb);
        paintBombIcon(g, Math.max(0, type), x + w - 20, cy + 1, 0.85, true);
    }

    // ===== Nyawa =====

    private void drawLives(Graphics2D g, int lives, int x, int cy) {
        int slots = Math.max(3, lives);
        int step = 32;
        plate(g, x, cy - 22, slots * step + 14, 44);
        for (int i = 0; i < slots; i++) {
            heart(g, x + 10 + i * step, cy - 12, 26, i < lives);
        }
    }

    private void heart(Graphics2D g, int x, int y, int s, boolean full) {
        Path2D heart = new Path2D.Double();
        heart.moveTo(x + s / 2.0, y + s * 0.95);
        heart.curveTo(x - s * 0.25, y + s * 0.45, x + s * 0.05, y - s * 0.20, x + s / 2.0, y + s * 0.25);
        heart.curveTo(x + s * 0.95, y - s * 0.20, x + s * 1.25, y + s * 0.45, x + s / 2.0, y + s * 0.95);
        if (full) {
            g.setPaint(new GradientPaint(0, y, new Color(0xFF8FA3), 0, y + s, new Color(0xE5173F)));
        } else {
            g.setColor(new Color(0x2A1D20));
        }
        g.fill(heart);
        g.setColor(full ? INK : new Color(0x5A4146));
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(heart);
        if (full) {
            g.setColor(new Color(255, 255, 255, 190));
            g.fill(new Ellipse2D.Double(x + s * 0.14, y + s * 0.12, s * 0.2, s * 0.16));
        }
    }

    // ===== Skor =====

    private void drawScore(Graphics2D g, int score, int cx, int cy) {
        int w = 116;
        plate(g, cx - w / 2, cy - 22, w, 44);
        g.setFont(Fonts.display(11));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(new Color(0xC9A7AD));
        g.drawString("SKOR", cx - fm.stringWidth("SKOR") / 2, cy - 8);
        g.setFont(Fonts.display(24));
        String text = String.format("%05d", score);
        outlined(g, text, cx - g.getFontMetrics().stringWidth(text) / 2, cy + 15, GOLD, INK);
    }

    // ===== Jam =====

    /** @return x tepi kiri plakat jam */
    private int drawClock(Graphics2D g, HudInfo hud, int rightEdge, int cy) {
        int w = 112;
        int x = rightEdge - w;
        boolean urgent = hud.timeLeftSeconds() <= 30;
        boolean blink = urgent && (System.currentTimeMillis() / 400) % 2 == 0;
        plate(g, x, cy - 22, w, 44);
        // ikon jam
        double d = 26;
        double ix = x + 10, iy = cy - d / 2;
        g.setColor(blink ? new Color(0xFFB3B3) : Color.WHITE);
        g.fill(new Ellipse2D.Double(ix, iy, d, d));
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Ellipse2D.Double(ix, iy, d, d));
        g.draw(new Line2D.Double(ix + d / 2, iy + d / 2, ix + d / 2, iy + 5));
        g.draw(new Line2D.Double(ix + d / 2, iy + d / 2, ix + d - 6, iy + d / 2 + 2));
        g.setFont(Fonts.display(24));
        String t = hud.formattedTime();
        outlined(g, t, x + 44, cy + 9, urgent ? new Color(0xFF6B6B) : Color.WHITE, INK);
        return x;
    }

    // ===== Pilihan bom =====

    private void drawBombs(Graphics2D g, String selected, int rightEdge, int cy) {
        int slot = 44;
        int gap = 6;
        int total = BOMBS.length * slot + (BOMBS.length - 1) * gap;
        int x0 = rightEdge - total;
        for (int i = 0; i < BOMBS.length; i++) {
            int x = x0 + i * (slot + gap);
            boolean on = BOMBS[i].equals(selected);
            RoundRectangle2D box = new RoundRectangle2D.Double(x, cy - 22, slot, 44, 14, 14);
            g.setColor(on ? new Color(0x6B4A1D) : PLATE);
            g.fill(box);
            g.setColor(on ? GOLD : new Color(0x5A4146));
            g.setStroke(new BasicStroke(on ? 3f : 2f));
            g.draw(box);
            bombIcon(g, i, x + slot / 2, cy + 1, on);
            // nomor tombol
            g.setFont(Fonts.display(11));
            g.setColor(on ? GOLD : new Color(0xC9A7AD));
            g.drawString(String.valueOf(i + 1), x + 5, cy - 12);
        }
    }

    private void bombIcon(Graphics2D g, int type, int cx, int cy, boolean on) {
        paintBombIcon(g, type, cx, cy + 1, 1.0, on);
    }

    /**
     * Ikon bom. type 0 = Normal (bola hitam), 1 = Pumped (bom besar menyala dengan
     * ledakan di belakangnya), 2 = Remote (bom ungu dengan antena dan gelombang sinyal).
     * Area gambar sekitar 36 x 36 piksel pada skala 1.
     */
    static void paintBombIcon(Graphics2D g, int type, int cx, int cy, double scale, boolean on) {
        java.awt.geom.AffineTransform saved = g.getTransform();
        java.awt.Composite savedComposite = g.getComposite();
        g.translate(cx, cy);
        g.scale(scale, scale);
        if (!on) {
            g.setComposite(java.awt.AlphaComposite.SrcOver.derive(0.55f));
        }
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (type) {
            case 1 -> pumpedBomb(g);
            case 2 -> remoteBomb(g);
            default -> normalBomb(g);
        }
        g.setComposite(savedComposite);
        g.setTransform(saved);
    }

    private static void ball(Graphics2D g, double x, double y, double r, Color light, Color dark) {
        Ellipse2D body = new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
        g.setPaint(new java.awt.RadialGradientPaint(new java.awt.geom.Point2D.Double(x - r * 0.35, y - r * 0.4), (float) (r * 1.5),
                new float[] {0f, 1f}, new Color[] {light, dark}));
        g.fill(body);
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(body);
        g.setColor(new Color(255, 255, 255, 190));
        g.fill(new Ellipse2D.Double(x - r * 0.62, y - r * 0.62, r * 0.55, r * 0.4));
    }

    private static void fuse(Graphics2D g, double x, double y, double r, Color spark) {
        // sumbu melengkung dan percikan di ujungnya
        Path2D wick = new Path2D.Double();
        wick.moveTo(x + r * 0.35, y - r * 0.9);
        wick.quadTo(x + r * 0.8, y - r * 1.5, x + r * 1.3, y - r * 1.25);
        g.setColor(INK);
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(wick);
        g.setColor(new Color(0xD8B58A));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(wick);
        double sx = x + r * 1.3, sy = y - r * 1.25;
        g.setColor(spark);
        Path2D star = new Path2D.Double();
        for (int i = 0; i < 8; i++) {
            double rr = i % 2 == 0 ? 5 : 2;
            double ang = i * Math.PI / 4;
            double px = sx + Math.cos(ang) * rr, py = sy + Math.sin(ang) * rr;
            if (i == 0) {
                star.moveTo(px, py);
            } else {
                star.lineTo(px, py);
            }
        }
        star.closePath();
        g.fill(star);
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(sx - 1.2, sy - 1.2, 2.4, 2.4));
    }

    private static void normalBomb(Graphics2D g) {
        double r = 10;
        ball(g, 0, 4, r, new Color(0x8D99AE), new Color(0x2B2D42));
        g.setColor(INK);
        g.fill(new java.awt.geom.RoundRectangle2D.Double(-4, 4 - r - 3, 8, 5, 3, 3));
        fuse(g, 0, 4, r, new Color(0xFFD166));
    }

    private static void pumpedBomb(Graphics2D g) {
        // semburat ledakan di belakang: bom ini daya ledaknya paling besar
        Path2D burst = new Path2D.Double();
        for (int i = 0; i < 16; i++) {
            double rr = i % 2 == 0 ? 19 : 12.5;
            double ang = i * Math.PI / 8;
            double px = Math.cos(ang) * rr, py = 3 + Math.sin(ang) * rr;
            if (i == 0) {
                burst.moveTo(px, py);
            } else {
                burst.lineTo(px, py);
            }
        }
        burst.closePath();
        g.setPaint(new java.awt.RadialGradientPaint(new java.awt.geom.Point2D.Double(0, 3), 19f,
                new float[] {0f, 0.6f, 1f}, new Color[] {new Color(0xFFF1A8), new Color(0xFFB703), new Color(0xFF6B1A)}));
        g.fill(burst);
        g.setColor(INK);
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(burst);
        double r = 9.5;
        ball(g, 0, 4, r, new Color(0xFF6B6B), new Color(0x9D0208));
        // dua pita api di badan bom
        g.setColor(new Color(0xFFD166));
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D flame = new Path2D.Double();
        flame.moveTo(0, 11);
        flame.curveTo(-6, 7, -1, 4, -2, -1);
        flame.curveTo(1, 2, 3, 3, 3, 5.5);
        flame.curveTo(4.5, 4, 5, 2, 4, 0);
        flame.curveTo(8, 4, 6, 10, 0, 11);
        g.fill(flame);
        g.setColor(INK);
        g.setStroke(new BasicStroke(1.2f));
        g.draw(flame);
        g.setColor(INK);
        g.fill(new java.awt.geom.RoundRectangle2D.Double(-4, 4 - r - 3, 8, 5, 3, 3));
        fuse(g, 0, 4, r, new Color(0xFFFFFF));
    }

    private static void remoteBomb(Graphics2D g) {
        double r = 9.5;
        g.translate(0, 3);
        g.scale(0.88, 0.88);
        // gelombang sinyal di kiri dan kanan antena
        g.setColor(new Color(0xE0AAFF));
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 1; i <= 2; i++) {
            double rad = 4 + i * 4.5;
            g.draw(new java.awt.geom.Arc2D.Double(-rad, -12 - rad, rad * 2, rad * 2, 35, 110, java.awt.geom.Arc2D.OPEN));
            g.draw(new java.awt.geom.Arc2D.Double(-rad, -12 - rad, rad * 2, rad * 2, 215, 110, java.awt.geom.Arc2D.OPEN));
        }
        // antena
        g.setColor(INK);
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(0, 4 - r, 0, -12));
        g.setColor(new Color(0xCED4DA));
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(0, 4 - r, 0, -12));
        g.setColor(new Color(0xFF4D6D));
        g.fill(new Ellipse2D.Double(-3.5, -15.5, 7, 7));
        g.setColor(INK);
        g.setStroke(new BasicStroke(1.6f));
        g.draw(new Ellipse2D.Double(-3.5, -15.5, 7, 7));
        ball(g, 0, 5, r, new Color(0xC77DFF), new Color(0x4A1D96));
        // tombol detonator merah di badan bom
        g.setColor(new Color(0x240046));
        g.fill(new Ellipse2D.Double(-4.2, 2.2, 8.4, 8.4));
        g.setPaint(new GradientPaint(0, 3, new Color(0xFF8FA3), 0, 10, new Color(0xE5173F)));
        g.fill(new Ellipse2D.Double(-3, 3, 6, 6));
        g.setColor(INK);
        g.setStroke(new BasicStroke(1.2f));
        g.draw(new Ellipse2D.Double(-3, 3, 6, 6));
    }

    // ===== Boss =====

    /** Keterangan di bawah bar HP boss: status kebal/rentan beserta petunjuk apa yang harus dilakukan. */
    private static String bossTag(HudInfo hud, boolean vuln) {
        if (vuln) {
            return String.format("RENTAN! Bom sekarang  %.1f dtk", hud.bossVulnerableLeft());
        }
        bomberman.view.BossView v = hud.bossView();
        if (v == null) {
            return "KEBAL";
        }
        return switch (v.state()) {
            case "READY" -> "KEBAL: dekati Hades supaya menyerang";
            case "WARNING" -> "AWAS! Serangan akan datang";
            case "ATTACKING" -> "KEBAL: hindari area serangan";
            case "COOLDOWN" -> ("BeamAttack".equals(v.attack()) || "GroundSlam".equals(v.attack()))
                    ? "KEBAL: hanya Punch/Spin yang membuka celah" : "KEBAL: celah sudah tertutup";
            default -> "KEBAL";
        };
    }

    /** Bar darah boss di tengah atas map. Dikembalikan: y tepi bawah bar. */
    int paintBossBar(Graphics2D g, HudInfo hud, int centerX, int y, int mapWidth) {
        int w = Math.min(420, mapWidth - 40);
        int h = 24;
        int x = centerX - w / 2;
        int nameW = 74;
        RoundRectangle2D plate = new RoundRectangle2D.Double(x, y, w, h + 6, 18, 18);
        g.setColor(new Color(0x1B1215E0, true));
        g.fill(plate);
        g.setColor(new Color(0xFF3D3D));
        g.setStroke(new BasicStroke(2.6f));
        g.draw(plate);
        // tengkorak kecil sebagai penanda boss
        boolean vuln = hud.bossVulnerable();
        if (vuln) {
            // jendela rentan: bingkai emas berkedip
            boolean on = (System.currentTimeMillis() / 180) % 2 == 0;
            g.setColor(on ? GOLD : new Color(0xFF9F1C));
            g.setStroke(new BasicStroke(3.4f));
            g.draw(plate);
        }
        g.setFont(Fonts.display(14));
        g.setColor(vuln ? GOLD : new Color(0xFF6B6B));
        g.drawString("HADES", x + 12, y + 21);
        int bx = x + nameW + 14;
        int bw = w - nameW - 28;
        double frac = Math.max(0, Math.min(1.0, hud.bossHealth() / (double) hud.bossMaxHealth()));
        g.setColor(new Color(0x3B0A0A));
        g.fill(new RoundRectangle2D.Double(bx, y + 8, bw, 14, 10, 10));
        if (frac > 0) {
            Color lo = frac > 0.5 ? new Color(0xE5173F) : frac > 0.25 ? new Color(0xFF7B2C) : new Color(0xFFD166);
            RoundRectangle2D fill = new RoundRectangle2D.Double(bx, y + 8, Math.max(8, bw * frac), 14, 10, 10);
            g.setPaint(new GradientPaint(0, y + 8, lo.brighter(), 0, y + 22, lo.darker()));
            g.fill(fill);
            g.setColor(new Color(255, 255, 255, 110));
            g.fill(new RoundRectangle2D.Double(bx + 3, y + 10, Math.max(4, bw * frac - 6), 3, 3, 3));
        }
        g.setColor(INK);
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(bx, y + 8, bw, 14, 10, 10));
        g.setFont(Fonts.display(12));
        String hp = hud.bossHealth() + "/" + hud.bossMaxHealth();
        FontMetrics fm = g.getFontMetrics();
        outlined(g, hp, bx + bw / 2 - fm.stringWidth(hp) / 2, y + 20, Color.WHITE, INK);
        // keterangan kerentanan di bawah bar
        g.setFont(Fonts.display(12));
        String tag = bossTag(hud, vuln);
        int tw = g.getFontMetrics().stringWidth(tag);
        int ty = y + h + 6 + 16;
        RoundRectangle2D chip = new RoundRectangle2D.Double(centerX - tw / 2.0 - 10, ty - 14, tw + 20, 19, 12, 12);
        g.setColor(vuln ? new Color(0x6B4A1D) : new Color(0x2A1D20));
        g.fill(chip);
        g.setColor(vuln ? GOLD : new Color(0x7A6468));
        g.setStroke(new BasicStroke(2f));
        g.draw(chip);
        g.drawString(tag, centerX - tw / 2, ty);
        return ty + 8;
    }

    // ===== Bantu =====

    private void plate(Graphics2D g, int x, int y, int w, int h) {
        RoundRectangle2D shape = new RoundRectangle2D.Double(x, y, w, h, 16, 16);
        g.setPaint(new GradientPaint(0, y, PLATE_LIGHT, 0, y + h, PLATE));
        g.fill(shape);
        g.setColor(INK);
        g.setStroke(new BasicStroke(3f));
        g.draw(shape);
    }

    private static void outlined(Graphics2D g, String text, int x, int y, Color fill, Color outline) {
        g.setColor(outline);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                if (dx != 0 || dy != 0) {
                    g.drawString(text, x + dx, y + dy);
                }
            }
        }
        g.setColor(fill);
        g.drawString(text, x, y);
    }
}
