package bomberman.gui;

import bomberman.model.Position;
import bomberman.model.environment.LavaTile;
import bomberman.model.map.Block;
import bomberman.model.map.DestructibleBlock;
import bomberman.model.map.GameMap;
import bomberman.model.map.IndestructibleBlock;
import bomberman.model.map.ReinforcedBlock;
import bomberman.model.map.Tile;
import bomberman.view.RenderSnapshot;
import bomberman.view.Sprite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Comparator;
import java.util.List;

/**
 * Pelukis 2.5D (pandangan miring dari depan). Lantai digambar datar, sedangkan blok digambar sebagai
 * kotak tebal (sisi atas terang, sisi depan gelap). Objek berdiri di atas bayangan dan digambar per baris
 * dari atas ke bawah, sehingga benda di baris bawah menutupi baris di atasnya. Logika game tidak berubah.
 */
final class ObliquePainter {
    private static final Color SHADOW = new Color(0, 0, 0, 90);

    private final Theme theme;
    private final CartoonPainter sprites;
    private final EffectPainter effectPainter;

    ObliquePainter(Theme theme) {
        this.theme = theme;
        this.sprites = new CartoonPainter(theme);
        this.effectPainter = new EffectPainter(sprites);
    }

    /** Tinggi sisi depan blok untuk ukuran tile tertentu. */
    static final double DEPTH_RATIO = 0.30;

    static int depth(int s) {
        return (int) Math.round(s * DEPTH_RATIO);
    }

    /** @param top y tepi atas lantai baris pertama (di bawah ruang untuk tinggi blok baris pertama) */
    void paint(Graphics2D g, RenderSnapshot snap, int left, int top, int s, MotionSmoother motion, List<Effect> effects) {
        GameMap map = snap.map();
        int h = depth(s);

        // 1. lantai (gambar statis di-cache) dan lava (beranimasi)
        ensureCaches(map, s, h);
        g.drawImage(floorCache, left, top, null);
        for (int r = 0; r < map.rows(); r++) {
            for (int c = 0; c < map.cols(); c++) {
                Tile t = map.getTile(new Position(r, c));
                if (t instanceof LavaTile lava) {
                    int lm = lavaMargin(s);
                    g.drawImage(lavaImage(lava.state(), s), left + c * s - lm, top + r * s - lm, null);
                }
            }
        }
        for (Position exit : map.exits()) {
            drawExit(g, left + exit.col() * s, top + exit.row() * s, s);
        }

        // 2. efek di lantai (ledakan bom, peringatan dan serangan boss)
        BossPose pose = BossPose.from(snap.hud());
        java.util.Set<Long> bossTiles = new java.util.HashSet<>();
        for (Sprite sp : snap.sprites()) {
            if (sp.symbol() == 'x') {
                bossTiles.add(BossFx.key(sp.position().row(), sp.position().col()));
            }
        }
        for (Sprite sp : snap.sprites()) {
            int px = left + sp.position().col() * s;
            int py = top + sp.position().row() * s;
            switch (sp.symbol()) {
                case '*' -> sprites.drawSprite(g, sp, px, py, s);
                case '!' -> BossFx.warningTile(g, px, py, s, pose.progress());
                case 'x' -> BossFx.attackTile(g, px, py, s, pose.attack(), pose.progress(), bossTiles,
                        sp.position().row(), sp.position().col());
                default -> { }
            }
        }

        // 3. blok dan objek berdiri, baris demi baris
        List<Sprite> standing = snap.sprites().stream()
                .filter(sp -> sp.symbol() != '*' && sp.symbol() != '!' && sp.symbol() != 'x')
                .sorted(Comparator.comparingInt(Sprite::layer))
                .toList();
        for (int r = 0; r < map.rows(); r++) {
            for (int c = 0; c < map.cols(); c++) {
                Tile t = map.getTile(new Position(r, c));
                if (t instanceof Block b && b.isActive()) {
                    g.drawImage(blockImage(t, s, h), left + c * s - BLOCK_PAD, top + r * s - h - BLOCK_PAD, null);
                }
            }
            for (Sprite sp : standing) {
                double[] v = motion.visual(sp);
                int bucket = Math.min(map.rows() - 1, Math.max(0, (int) Math.floor(v[0] + 0.05)));
                if (bucket == r) {
                    int x = left + (int) Math.round((v[1] + GamePanel.coopNudge(sp, standing)) * s);
                    int y = top + (int) Math.round(v[0] * s);
                    if (sp.symbol() == 'B' && snap.hud().bossVulnerable()) {
                        drawHitTile(g, v, left, top, s);
                    }
                    g.setColor(SHADOW);
                    if (sp.symbol() == 'B') {
                        g.fill(new Ellipse2D.Double(x - s * 0.22, y + s * 0.64, s * 1.44, s * 0.32));
                    } else if (sp.symbol() == 'C') {
                        // pengejar digambar lebih besar dari tile, bayangannya ikut melebar
                        g.fill(new Ellipse2D.Double(x + s * 0.02, y + s * 0.64, s * 0.96, s * 0.3));
                    } else {
                        g.fill(new Ellipse2D.Double(x + s * 0.18, y + s * 0.66, s * 0.64, s * 0.24));
                    }
                    boolean blinkOff = (sp.symbol() == 'Q' || sp.symbol() == '@') && (System.currentTimeMillis() / 90) % 2 == 0;
                    if (blinkOff) {
                        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.3f));
                    }
                    sprites.bossPose = pose;
                    sprites.playerAnim = motion.playerAnim(sp);
                    sprites.drawSprite(g, sp, x, y - Math.round(s * 0.12f), s);
                    g.setComposite(java.awt.AlphaComposite.SrcOver);
                }
            }
        }

        long now = System.currentTimeMillis();
        for (Effect e : effects) {
            effectPainter.paint(g, e, now, left + e.position().col() * s, top + e.position().row() * s, s);
        }

        g.drawImage(vignetteImage(s * map.cols(), s * map.rows() + h), left, top - h, null);
    }

    /** Menandai petak yang benar-benar terkena ledakan (boss digambar besar, hitbox-nya satu petak). */
    private void drawHitTile(Graphics2D g, double[] v, int left, int top, int s) {
        int x = left + (int) Math.round(v[1] * s);
        int y = top + (int) Math.round(v[0] * s);
        boolean on = (System.currentTimeMillis() / 180) % 2 == 0;
        g.setColor(new Color(255, 209, 102, on ? 90 : 45));
        g.fillRect(x, y, s, s);
        g.setColor(new Color(255, 209, 102, 230));
        g.setStroke(new BasicStroke(Math.max(2f, s / 14f), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                new float[] {s / 6f, s / 8f}, (System.currentTimeMillis() / 40) % 100));
        g.drawRect(x + 2, y + 2, s - 4, s - 4);
        g.setStroke(new BasicStroke(1f));
    }

    // ===== Cache gambar statis =====
    // Lantai, blok, dan vignette tidak berubah antar frame; digambar sekali ke BufferedImage
    // lalu dipakai ulang. Ini menghemat sebagian besar waktu gambar per frame.

    private static final int BLOCK_PAD = 4;
    private BufferedImage floorCache;
    private BufferedImage vignetteCache;
    private Object cacheMapKey;
    private int cacheTile = -1;
    private int cacheDepth = -1;
    private final java.util.Map<String, BufferedImage> blockCache = new java.util.HashMap<>();

    private void ensureCaches(GameMap map, int s, int h) {
        if (floorCache != null && cacheMapKey == map && cacheTile == s && cacheDepth == h) {
            return;
        }
        cacheMapKey = map;
        cacheTile = s;
        cacheDepth = h;
        blockCache.clear();
        vignetteCache = null;
        floorCache = new BufferedImage(Math.max(1, map.cols() * s), Math.max(1, map.rows() * s), BufferedImage.TYPE_INT_RGB);
        Graphics2D fg = floorCache.createGraphics();
        try {
            CartoonPainter.enableQuality(fg);
            for (int r = 0; r < map.rows(); r++) {
                for (int c = 0; c < map.cols(); c++) {
                    drawFloor(fg, r, c, c * s, r * s, s);
                }
            }
        } finally {
            fg.dispose();
        }
    }

    private BufferedImage blockImage(Tile tile, int s, int h) {
        String key = tile.getClass().getName() + ":" + s + ":" + h;
        BufferedImage img = blockCache.get(key);
        if (img == null) {
            int w = s + s / 5 + 2 * BLOCK_PAD;
            int ht = h + s + s / 3 + 2 * BLOCK_PAD;
            img = new BufferedImage(w, ht, BufferedImage.TYPE_INT_ARGB);
            Graphics2D bg = img.createGraphics();
            try {
                CartoonPainter.enableQuality(bg);
                drawBlock(bg, tile, BLOCK_PAD, h + BLOCK_PAD, s, h);
            } finally {
                bg.dispose();
            }
            blockCache.put(key, img);
        }
        return img;
    }

    private BufferedImage vignetteImage(int w, int h) {
        if (vignetteCache == null || vignetteCache.getWidth() != w || vignetteCache.getHeight() != h) {
            vignetteCache = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
            Graphics2D vg = vignetteCache.createGraphics();
            try {
                drawVignette(vg, 0, 0, w, h);
            } finally {
                vg.dispose();
            }
        }
        return vignetteCache;
    }

    private void drawFloor(Graphics2D g, int r, int c, int x, int y, int s) {
        g.setColor(((r + c) & 1) == 0 ? theme.floorA() : theme.floorB());
        g.fillRect(x, y, s, s);
        g.setColor(new Color(0, 0, 0, 45));
        g.setStroke(new BasicStroke(1f));
        g.drawRect(x, y, s - 1, s - 1);
        g.setColor(new Color(255, 255, 255, 14));
        g.drawLine(x + 1, y + 1, x + s - 2, y + 1);
    }

    private void drawBlock(Graphics2D g, Tile tile, int x, int y, int s, int h) {
        Color top;
        Color front;
        if (tile instanceof IndestructibleBlock) {
            top = theme.wallTop();
            front = theme.wall();
        } else if (tile instanceof DestructibleBlock) {
            top = theme.crate().brighter();
            front = theme.crate().darker();
        } else if (tile instanceof ReinforcedBlock) {
            top = theme.reinforced().brighter();
            front = theme.reinforced().darker();
        } else {
            top = theme.wallTop();
            front = theme.wall();
        }
        int pad = Math.max(1, s / 24);
        int x0 = x + pad;
        int w = s - 2 * pad;
        int topY = y - h;                 // tepi atas sisi atas
        int frontY = y + s - h;           // awal sisi depan
        double arc = s * 0.16;

        // bayangan jatuh di lantai di depan blok
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new RoundRectangle2D.Double(x0, y + s - h * 0.3, w + s * 0.1, h * 0.55, 8, 8));

        // siluet + sisi depan
        RoundRectangle2D body = new RoundRectangle2D.Double(x0, topY, w, s + h - pad, arc, arc);
        g.setPaint(new GradientPaint(0, frontY, front, 0, y + s, front.darker()));
        g.fill(body);
        // sisi atas
        RoundRectangle2D topFace = new RoundRectangle2D.Double(x0, topY, w, s - pad, arc, arc);
        g.setColor(top);
        g.fill(topFace);
        g.setColor(new Color(255, 255, 255, 45));
        g.fill(new RoundRectangle2D.Double(x0 + pad, topY + pad, w - 2 * pad, (s - pad) * 0.35, arc, arc));

        // detail sisi depan
        g.setStroke(new BasicStroke(Math.max(1.5f, s / 22f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (tile instanceof DestructibleBlock) {
            g.setColor(front.darker().darker());
            g.drawLine(x0 + w / 3, frontY + 2, x0 + w / 3, y + s - pad - 2);
            g.drawLine(x0 + 2 * w / 3, frontY + 2, x0 + 2 * w / 3, y + s - pad - 2);
            g.setColor(top.darker());
            g.drawLine(x0 + 4, topY + (s - pad) / 2, x0 + w - 4, topY + (s - pad) / 2);
        } else if (tile instanceof ReinforcedBlock) {
            g.setColor(new Color(0xFFD166));
            double rv = Math.max(3, s / 10.0);
            g.fill(new Ellipse2D.Double(x0 + rv, frontY + (h - rv) / 2, rv, rv));
            g.fill(new Ellipse2D.Double(x0 + w - 2 * rv, frontY + (h - rv) / 2, rv, rv));
            g.setColor(top.darker());
            g.drawLine(x0 + w / 4, topY + (s - pad) / 2, x0 + 3 * w / 4, topY + (s - pad) / 2);
        } else {
            g.setColor(front.darker());
            g.drawLine(x0 + 3, frontY + h / 2, x0 + w - 3, frontY + h / 2);
        }

        g.setColor(CartoonPainter.OUTLINE.darker());
        g.setStroke(new BasicStroke(Math.max(2f, s / 16f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(body);
        g.draw(new java.awt.geom.Line2D.Double(x0, frontY, x0 + w, frontY));
    }

    // Lava beranimasi lambat (denyut dan nyala): 28 frame per keadaan, langkah 50 ms, di-cache per ukuran tile.
    private static final int LAVA_FRAMES = 28;
    private static final long LAVA_STEP_MS = 50;
    private long lavaNow;
    private final java.util.Map<String, BufferedImage[]> lavaCache = new java.util.HashMap<>();

    private static int lavaMargin(int s) {
        return (int) Math.ceil(s * 0.3);
    }

    private BufferedImage lavaImage(LavaTile.State state, int s) {
        if (cacheTile != s) {
            lavaCache.clear();
        }
        BufferedImage[] frames = lavaCache.computeIfAbsent(state + ":" + s, k -> new BufferedImage[LAVA_FRAMES]);
        int idx = (int) ((System.currentTimeMillis() / LAVA_STEP_MS) % LAVA_FRAMES);
        if (frames[idx] == null) {
            int m = lavaMargin(s);
            BufferedImage img = new BufferedImage(s + 2 * m, s + 2 * m, BufferedImage.TYPE_INT_ARGB);
            Graphics2D lg = img.createGraphics();
            try {
                CartoonPainter.enableQuality(lg);
                lavaNow = idx * LAVA_STEP_MS;
                drawLava(lg, state, m, m, s);
            } finally {
                lg.dispose();
            }
            frames[idx] = img;
        }
        return frames[idx];
    }

    private void drawLava(Graphics2D g, LavaTile.State state, int x, int y, int s) {
        double pulse = 0.5 + 0.5 * Math.sin(lavaNow / 220.0);
        Color core = switch (state) {
            case DORMANT -> theme.lavaCrack();
            case WARNING -> theme.lavaWarning();
            case ERUPTING -> new Color(0xFFF3B0);
        };
        Color edge = switch (state) {
            case DORMANT -> theme.lavaDormant();
            case WARNING -> theme.lavaCrack();
            case ERUPTING -> theme.lavaErupting();
        };
        int p = Math.max(2, s / 12);
        RoundRectangle2D pit = new RoundRectangle2D.Double(x + p, y + p, s - 2 * p, s - 2 * p, s * 0.3, s * 0.3);
        g.setColor(Color.BLACK);
        g.fill(new RoundRectangle2D.Double(x + p - 2, y + p - 2, s - 2 * p + 4, s - 2 * p + 4, s * 0.34, s * 0.34));
        Paint paint = new RadialGradientPaint(new Point2D.Double(x + s / 2.0, y + s / 2.0), s * 0.55f,
                new float[] {0f, 1f}, new Color[] {core, edge});
        g.setPaint(paint);
        g.fill(pit);
        // gelembung
        g.setColor(new Color(255, 230, 150, state == LavaTile.State.DORMANT ? 140 : 220));
        double b = s * (0.10 + 0.05 * pulse);
        g.fill(new Ellipse2D.Double(x + s * 0.30, y + s * 0.34, b, b));
        g.fill(new Ellipse2D.Double(x + s * 0.60, y + s * 0.58, b * 0.8, b * 0.8));
        if (state == LavaTile.State.ERUPTING) {
            // tiga lidah api, dipusatkan di tengah lubang lava (horizontal dan vertikal)
            Path2D flame = new Path2D.Double();
            double baseY = y + s * 0.76;
            for (int i = 0; i < 3; i++) {
                double fx = x + s * (0.13 + i * 0.26);
                double fh = s * (0.34 + 0.20 * ((i + (int) (lavaNow / 100)) % 3) / 2.0);
                flame.moveTo(fx, baseY);
                flame.lineTo(fx + s * 0.11, baseY - fh);
                flame.lineTo(fx + s * 0.22, baseY);
                flame.closePath();
            }
            g.setColor(new Color(0xFF6B1A));
            g.fill(flame);
            g.setColor(new Color(0xFFD166));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(flame);
        }
        if (state == LavaTile.State.WARNING) {
            g.setColor(new Color(255, 255, 255, (int) (90 + 120 * pulse)));
            g.setStroke(new BasicStroke(Math.max(2f, s / 16f)));
            g.draw(pit);
        }
        g.setColor(CartoonPainter.OUTLINE.darker());
        g.setStroke(new BasicStroke(Math.max(2f, s / 16f)));
        g.draw(pit);
    }

    private void drawExit(Graphics2D g, int x, int y, int s) {
        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 300.0);
        // cahaya ke atas
        g.setPaint(new GradientPaint(0, y - s * 0.6f, new Color(0x4CC9F0, true), 0, y + s * 0.6f, new Color(76, 201, 240, 120)));
        g.fill(new Rectangle2D.Double(x + s * 0.25, y - s * 0.5, s * 0.5, s * 1.0));
        g.setColor(new Color(0x1D3557));
        g.fill(new Ellipse2D.Double(x + s * 0.08, y + s * 0.42, s * 0.84, s * 0.42));
        g.setColor(new Color(0x4CC9F0));
        g.fill(new Ellipse2D.Double(x + s * 0.14, y + s * 0.46, s * 0.72, s * 0.34));
        g.setColor(new Color(255, 255, 255, (int) (120 + 100 * pulse)));
        g.fill(new Ellipse2D.Double(x + s * 0.28, y + s * 0.53, s * 0.44, s * 0.20));
    }

    private void drawVignette(Graphics2D g, int x, int y, int w, int h) {
        Point2D center = new Point2D.Double(x + w / 2.0, y + h / 2.0);
        float radius = (float) Math.hypot(w, h) * 0.55f;
        g.setPaint(new RadialGradientPaint(center, radius, new float[] {0.55f, 1f},
                new Color[] {new Color(0, 0, 0, 0), new Color(0, 0, 0, 150)}));
        g.fillRect(x, y, w, h);
    }
}
