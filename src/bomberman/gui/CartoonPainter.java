package bomberman.gui;

import bomberman.model.environment.LavaTile;
import bomberman.model.map.Block;
import bomberman.model.map.DestructibleBlock;
import bomberman.model.map.IndestructibleBlock;
import bomberman.model.map.ReinforcedBlock;
import bomberman.model.map.Tile;
import bomberman.view.Sprite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Menggambar semua tile dan sprite dengan gaya kartun cerah (bentuk membulat, garis tepi tebal,
 * mata besar). Semua gambar dibuat lewat kode (Java2D), jadi tidak butuh file gambar.
 * Kalau ada PNG di assets/, PNG dipakai lebih dulu (lihat SpriteAtlas).
 */
final class CartoonPainter {
    static final Color OUTLINE = new Color(0x2B2D42);

    private final SpriteAtlas atlas = new SpriteAtlas();
    private final Theme theme;
    private final CharacterPainter characters = new CharacterPainter();

    CartoonPainter() {
        this(Theme.JELLY);
    }

    CartoonPainter(Theme theme) {
        this.theme = theme;
    }

    // ===== Tile =====

    void drawTile(Graphics2D g, Tile tile, int r, int c, int x, int y, int s) {
        if (tile instanceof LavaTile lava) {
            drawFloor(g, r, c, x, y, s);
            drawLava(g, lava.state(), x, y, s);
            return;
        }
        if (tile instanceof Block block && block.isActive()) {
            drawFloor(g, r, c, x, y, s);
            if (tile instanceof IndestructibleBlock) {
                drawWall(g, x, y, s);
            } else if (tile instanceof DestructibleBlock) {
                drawCrate(g, x, y, s);
            } else if (tile instanceof ReinforcedBlock) {
                drawReinforced(g, x, y, s);
            }
            return;
        }
        drawFloor(g, r, c, x, y, s);
    }

    void drawExit(Graphics2D g, int x, int y, int s) {
        if (drawImage(g, "exit", x, y, s)) {
            return;
        }
        int pad = s / 8;
        g.setColor(new Color(0x4CC9F0));
        g.fill(new Ellipse2D.Double(x + pad, y + pad, s - 2 * pad, s - 2 * pad));
        g.setColor(new Color(0xCAF0F8));
        g.fill(new Ellipse2D.Double(x + 2.5 * pad, y + 2.5 * pad, s - 5 * pad, s - 5 * pad));
        g.setColor(new Color(0x4361EE));
        g.fill(new Ellipse2D.Double(x + 3.8 * pad, y + 3.8 * pad, s - 7.6 * pad, s - 7.6 * pad));
        outline(g, new Ellipse2D.Double(x + pad, y + pad, s - 2 * pad, s - 2 * pad), s);
    }

    private void drawFloor(Graphics2D g, int r, int c, int x, int y, int s) {
        if (drawImage(g, "floor", x, y, s)) {
            return;
        }
        g.setColor(((r + c) & 1) == 0 ? theme.floorA() : theme.floorB());
        g.fillRect(x, y, s, s);
    }

    private void drawWall(Graphics2D g, int x, int y, int s) {
        if (drawImage(g, "wall", x, y, s)) {
            return;
        }
        int p = Math.max(2, s / 14);
        RoundRectangle2D body = new RoundRectangle2D.Double(x + p, y + p, s - 2 * p, s - 2 * p, s / 4.0, s / 4.0);
        g.setColor(theme.wall());
        g.fill(body);
        g.setColor(theme.wallTop());
        g.fill(new RoundRectangle2D.Double(x + 2 * p, y + 2 * p, s - 4 * p, (s - 4 * p) / 2.5, s / 5.0, s / 5.0));
        outline(g, body, s);
    }

    private void drawCrate(Graphics2D g, int x, int y, int s) {
        if (drawImage(g, "block-destructible", x, y, s)) {
            return;
        }
        int p = Math.max(2, s / 14);
        RoundRectangle2D body = new RoundRectangle2D.Double(x + p, y + p, s - 2 * p, s - 2 * p, s / 6.0, s / 6.0);
        g.setColor(theme.crate());
        g.fill(body);
        g.setColor(theme.crateLine());
        g.setStroke(new BasicStroke(Math.max(2f, s / 14f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(x + 2 * p, y + s / 2, x + s - 2 * p, y + s / 2);
        g.drawLine(x + s / 2, y + 2 * p, x + s / 2, y + s - 2 * p);
        outline(g, body, s);
    }

    private void drawReinforced(Graphics2D g, int x, int y, int s) {
        if (drawImage(g, "block-reinforced", x, y, s)) {
            return;
        }
        int p = Math.max(2, s / 14);
        RoundRectangle2D body = new RoundRectangle2D.Double(x + p, y + p, s - 2 * p, s - 2 * p, s / 6.0, s / 6.0);
        g.setColor(theme.reinforced());
        g.fill(body);
        g.setColor(new Color(0xCAF0F8));
        double rivet = s / 9.0;
        for (int i = 0; i < 4; i++) {
            double cx = (i % 2 == 0) ? x + 2.5 * p : x + s - 2.5 * p - rivet;
            double cy = (i < 2) ? y + 2.5 * p : y + s - 2.5 * p - rivet;
            g.fill(new Ellipse2D.Double(cx, cy, rivet, rivet));
        }
        g.setColor(new Color(0x3A0CA3));
        g.setStroke(new BasicStroke(Math.max(2f, s / 12f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(x + s / 3, y + s / 2, x + 2 * s / 3, y + s / 2);
        outline(g, body, s);
    }

    private void drawLava(Graphics2D g, LavaTile.State state, int x, int y, int s) {
        String image = switch (state) {
            case DORMANT -> "lava-dormant";
            case WARNING -> "lava-warning";
            case ERUPTING -> "lava-erupting";
        };
        if (drawImage(g, image, x, y, s)) {
            return;
        }
        int p = Math.max(2, s / 14);
        RoundRectangle2D body = new RoundRectangle2D.Double(x + p, y + p, s - 2 * p, s - 2 * p, s / 3.0, s / 3.0);
        Color base = switch (state) {
            case DORMANT -> theme.lavaDormant();
            case WARNING -> theme.lavaWarning();
            case ERUPTING -> theme.lavaErupting();
        };
        g.setColor(base);
        g.fill(body);
        g.setStroke(new BasicStroke(Math.max(2f, s / 14f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(state == LavaTile.State.DORMANT ? theme.lavaCrack() : new Color(0xFFF3B0));
        g.drawLine(x + s / 4, y + s / 3, x + s / 2, y + s / 2);
        g.drawLine(x + s / 2, y + s / 2, x + 3 * s / 4, y + s / 3);
        g.drawLine(x + s / 2, y + s / 2, x + s / 2, y + 3 * s / 4);
        if (state == LavaTile.State.WARNING) {
            drawBadge(g, "!", x, y, s, new Color(0xD00000), Color.WHITE);
        } else if (state == LavaTile.State.ERUPTING) {
            g.setColor(new Color(255, 214, 10, 200));
            g.fill(new Ellipse2D.Double(x + s * 0.3, y + s * 0.2, s * 0.4, s * 0.4));
        }
        outline(g, body, s);
    }

    // ===== Sprite =====

    void drawSprite(Graphics2D g, Sprite sprite, int x, int y, int s) {
        switch (sprite.symbol()) {
            case 'P', 'Q' -> drawPlayer(g, x, y, s, false);
            case '2', '@' -> drawPlayer(g, x, y, s, true);
            case 'E' -> drawEnemy(g, x, y, s);
            case 'C' -> drawChaseEnemy(g, x, y, s);
            case 'B' -> drawBoss(g, x, y, s);
            case 'o' -> drawBomb(g, x, y, s);
            case 'u' -> drawTypedBomb(g, 1, x, y, s);
            case 'm' -> drawTypedBomb(g, 2, x, y, s);
            case '*', 'x' -> drawExplosion(g, x, y, s);
            case '!' -> drawWarning(g, x, y, s);
            case '+' -> drawPowerUp(g, "pu-bomb-up", PowerUpPainter.Kind.BOMB_UP, x, y, s);
            case 'f' -> drawPowerUp(g, "pu-fire-up", PowerUpPainter.Kind.FIRE_UP, x, y, s);
            case 's' -> drawPowerUp(g, "pu-speed-up", PowerUpPainter.Kind.SPEED_UP, x, y, s);
            case 'r' -> drawPowerUp(g, "pu-remote", PowerUpPainter.Kind.REMOTE, x, y, s);
            case 'h' -> drawHeartPowerUp(g, x, y, s);
            default -> drawBadge(g, String.valueOf(sprite.symbol()), x, y, s, Color.GRAY, Color.WHITE);
        }
    }

    private void drawPlayer(Graphics2D g, int x, int y, int s, boolean secondPlayer) {
        if (drawImage(g, "player", x, y, s)) {
            return;
        }
        if (theme.oblique()) {
            Graphics2D c = (Graphics2D) g.create();
            characters.player(c, x, y, s, playerAnim, secondPlayer);
            c.dispose();
            return;
        }
        if (secondPlayer) {
            blob(g, x, y, s, new Color(0x4CC3FF), new Color(0x1F6FD6));
        } else {
            blob(g, x, y, s, theme.playerTop(), theme.playerBottom());
        }
        eyes(g, x, y, s, false);
        // senyum
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(Math.max(1.5f, s / 22f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(x + (int) (s * 0.38), y + (int) (s * 0.52), (int) (s * 0.24), (int) (s * 0.16), 200, 140);
    }

    private void drawEnemy(Graphics2D g, int x, int y, int s) {
        if (drawImage(g, "enemy", x, y, s)) {
            return;
        }
        if (theme.oblique()) {
            Graphics2D c = (Graphics2D) g.create();
            characters.enemy(c, x, y, s);
            c.dispose();
            return;
        }
        blob(g, x, y, s, theme.enemyTop(), theme.enemyBottom());
        eyes(g, x, y, s, true);
    }

    // Musuh pengejar: Kalajengking Hijau Racun, sedikit lebih besar dari tile.
    private void drawChaseEnemy(Graphics2D g, int x, int y, int s) {
        if (drawImage(g, "chase-enemy", x, y, s)) {
            return;
        }
        if (theme.oblique()) {
            Graphics2D c = (Graphics2D) g.create();
            characters.chaseEnemy(c, x, y, s);
            c.dispose();
            return;
        }
        blob(g, x, y, s, new Color(0x3FB860), new Color(0x0E3A1E));
        eyes(g, x, y, s, true);
    }

    /** Keadaan boss saat ini; diisi ObliquePainter sebelum menggambar sprite boss. */
    BossPose bossPose = BossPose.IDLE;
    /** Animasi player saat ini; diisi ObliquePainter sebelum menggambar sprite player. */
    PlayerAnim playerAnim = PlayerAnim.IDLE;

    private void drawBoss(Graphics2D g, int x, int y, int s) {
        if (drawImage(g, "boss-hades", x, y, s)) {
            return;
        }
        if (theme.oblique()) {
            Graphics2D c = (Graphics2D) g.create();
            characters.boss(c, x, y, s, bossPose);
            c.dispose();
            return;
        }
        blob(g, x, y, s, theme.bossTop(), theme.bossBottom());
        eyes(g, x, y, s, true);
        // tanduk
        g.setColor(new Color(0xFFD60A));
        Path2D horn = new Path2D.Double();
        horn.moveTo(x + s * 0.22, y + s * 0.30);
        horn.lineTo(x + s * 0.16, y + s * 0.06);
        horn.lineTo(x + s * 0.40, y + s * 0.20);
        horn.closePath();
        horn.moveTo(x + s * 0.78, y + s * 0.30);
        horn.lineTo(x + s * 0.84, y + s * 0.06);
        horn.lineTo(x + s * 0.60, y + s * 0.20);
        horn.closePath();
        g.fill(horn);
        outline(g, horn, s);
    }

    private void drawBomb(Graphics2D g, int x, int y, int s) {
        if (drawImage(g, "bomb", x, y, s)) {
            return;
        }
        if (theme.oblique()) {
            drawTypedBomb(g, 0, x, y, s);
            return;
        }
        double pulse = 1.0 + 0.06 * Math.sin(System.currentTimeMillis() / 90.0);
        double d = s * 0.64 * pulse;
        double bx = x + (s - d) / 2, by = y + s * 0.30 + (s * 0.64 - d) / 2;
        Ellipse2D body = new Ellipse2D.Double(bx, by, d, d);
        g.setColor(new Color(0x343A40));
        g.fill(body);
        g.setColor(new Color(255, 255, 255, 120));
        g.fill(new Ellipse2D.Double(bx + d * 0.2, by + d * 0.16, d * 0.22, d * 0.22));
        outline(g, body, s);
        g.setColor(new Color(0x8D6E63));
        g.setStroke(new BasicStroke(Math.max(2f, s / 14f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(x + s / 2, (int) by, x + (int) (s * 0.64), y + (int) (s * 0.16));
        boolean spark = (System.currentTimeMillis() / 120) % 2 == 0;
        g.setColor(spark ? new Color(0xFFD60A) : new Color(0xFF6D00));
        double sp = s * 0.18;
        g.fill(new Ellipse2D.Double(x + s * 0.64 - sp / 2, y + s * 0.16 - sp / 2, sp, sp));
    }

    private void drawExplosion(Graphics2D g, int x, int y, int s) {
        if (drawImage(g, "explosion", x, y, s)) {
            return;
        }
        int p = Math.max(1, s / 12);
        g.setColor(new Color(0xFF6D00));
        g.fill(new Ellipse2D.Double(x + p, y + p, s - 2 * p, s - 2 * p));
        g.setColor(new Color(0xFFB703));
        g.fill(new Ellipse2D.Double(x + 3 * p, y + 3 * p, s - 6 * p, s - 6 * p));
        g.setColor(new Color(0xFFF3B0));
        g.fill(new Ellipse2D.Double(x + 5 * p, y + 5 * p, s - 10 * p, s - 10 * p));
    }

    private void drawWarning(Graphics2D g, int x, int y, int s) {
        if (drawImage(g, "boss-warning", x, y, s)) {
            return;
        }
        boolean on = (System.currentTimeMillis() / 150) % 2 == 0;
        g.setColor(new Color(255, 214, 10, on ? 150 : 80));
        g.fillRect(x, y, s, s);
        drawBadge(g, "!", x, y, s, new Color(0xD00000), Color.WHITE);
    }

    private void drawPowerUp(Graphics2D g, String image, PowerUpPainter.Kind kind, int x, int y, int s) {
        if (drawImage(g, image, x, y, s)) {
            return;
        }
        PowerUpPainter.paint(g, kind, x, y, s);
    }

    private void drawHeartPowerUp(Graphics2D g, int x, int y, int s) {
        if (drawImage(g, "pu-heart", x, y, s)) {
            return;
        }
        PowerUpPainter.paint(g, PowerUpPainter.Kind.HEART, x, y, s);
    }

    /** Bom Pumped (type 1) dan Remote (type 2): bentuk, warna, dan efeknya berbeda dari bom Normal. */
    private void drawTypedBomb(Graphics2D g, int type, int x, int y, int s) {
        long t = System.currentTimeMillis();
        Graphics2D c = (Graphics2D) g.create();
        try {
            double u = s / 32.0;
            double pulse = type == 1 ? 1.0 + 0.07 * Math.sin(t / 70.0) : 1.0 + 0.03 * Math.sin(t / 220.0);
            c.translate(x + s / 2.0, y + s * 0.58);
            // bayangan
            c.setColor(new Color(0, 0, 0, 80));
            c.fill(new Ellipse2D.Double(-s * 0.3, s * 0.2, s * 0.6, s * 0.14));
            if (type == 2) {
                // cincin sinyal yang memancar dari bom Remote
                double ph = (t % 1400) / 1400.0;
                c.setStroke(new BasicStroke(Math.max(2f, s / 18f)));
                c.setColor(new Color(0xE0AAFF, true).brighter());
                c.setColor(new Color(224, 170, 255, (int) (200 * (1 - ph))));
                double r = s * (0.28 + 0.34 * ph);
                c.draw(new Ellipse2D.Double(-r, -r - s * 0.04, r * 2, r * 2));
            }
            c.scale(u * 1.0 * pulse, u * 1.0 * pulse);
            HudPainter.paintBombIcon(c, type, 0, 0, 1.0, true);
            if (type == 2 && (t / 350) % 2 == 0) {
                c.setColor(new Color(255, 255, 255, 220));
                c.fill(new Ellipse2D.Double(-1.6, -17.2, 3.2, 3.2));
            }
        } finally {
            c.dispose();
        }
    }

    // ===== Bentuk bantu =====

    private void blob(Graphics2D g, int x, int y, int s, Color top, Color bottom) {
        double p = s * 0.10;
        RoundRectangle2D body = new RoundRectangle2D.Double(x + p, y + p * 1.2, s - 2 * p, s - 2.6 * p, s * 0.7, s * 0.7);
        g.setColor(bottom);
        g.fill(body);
        g.setColor(top);
        g.fill(new RoundRectangle2D.Double(x + p * 1.5, y + p * 1.6, s - 3 * p, (s - 3 * p) * 0.62, s * 0.55, s * 0.55));
        outline(g, body, s);
        // kaki kecil
        g.setColor(OUTLINE);
        double f = s * 0.16;
        g.fill(new Ellipse2D.Double(x + s * 0.26, y + s - p - f * 0.6, f, f * 0.7));
        g.fill(new Ellipse2D.Double(x + s * 0.58, y + s - p - f * 0.6, f, f * 0.7));
    }

    private void eyes(Graphics2D g, int x, int y, int s, boolean angry) {
        double ew = s * 0.19, eh = s * 0.24;
        double ey = y + s * 0.28;
        for (int i = 0; i < 2; i++) {
            double ex = x + s * (i == 0 ? 0.26 : 0.55);
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(ex, ey, ew, eh));
            g.setColor(OUTLINE);
            g.fill(new Ellipse2D.Double(ex + ew * 0.35, ey + eh * 0.40, ew * 0.5, eh * 0.5));
            g.setStroke(new BasicStroke(Math.max(1.2f, s / 28f)));
            g.draw(new Ellipse2D.Double(ex, ey, ew, eh));
            if (angry) {
                g.setStroke(new BasicStroke(Math.max(2f, s / 18f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (i == 0) {
                    g.drawLine((int) ex, (int) (ey - 2), (int) (ex + ew), (int) (ey + eh * 0.2));
                } else {
                    g.drawLine((int) (ex + ew), (int) (ey - 2), (int) ex, (int) (ey + eh * 0.2));
                }
            }
        }
    }

    private void drawBadge(Graphics2D g, String text, int x, int y, int s, Color fill, Color textColor) {
        double d = s * 0.64;
        Ellipse2D circle = new Ellipse2D.Double(x + (s - d) / 2, y + (s - d) / 2, d, d);
        g.setColor(fill);
        g.fill(circle);
        outline(g, circle, s);
        g.setColor(textColor);
        g.setFont(Fonts.display(Math.max(10, (int) (s * 0.42))));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, x + (s - fm.stringWidth(text)) / 2f, y + (s - fm.getHeight()) / 2f + fm.getAscent());
    }

    private void outline(Graphics2D g, java.awt.Shape shape, int s) {
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(Math.max(2f, s / 16f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }

    private boolean drawImage(Graphics2D g, String name, int x, int y, int s) {
        BufferedImage image = atlas.get(name);
        if (image == null) {
            return false;
        }
        g.drawImage(image, x, y, s, s, null);
        return true;
    }

    static void enableQuality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }
}
