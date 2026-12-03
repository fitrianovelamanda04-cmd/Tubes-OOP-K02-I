package bomberman.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Karakter bertema Red Mountain, digambar lewat kode:
 * Deeper (penyelidik berhelm tambang), makhluk anomali (batu berkristal ungu yang menyala),
 * dan Hades (mesin tambang tempur dengan bor dan cerobong asap).
 * Semua mengikuti cerita di spesifikasi dan sedikit bergoyang supaya terasa hidup.
 */
final class CharacterPainter {
    private static final Color INK = new Color(0x1B1215);

    private static double t() {
        return System.currentTimeMillis() / 1000.0;
    }

    // ===== Deeper (player) =====

    /**
     * Deeper digambar dalam kotak 100 x 100 supaya mudah dianimasikan: siklus jalan (ayun kaki dan
     * tangan, bobbing, kemiringan), napas saat diam, squash-stretch, pasang bom, dan arah hadap.
     */
    void player(Graphics2D g0, int x, int y, int tile, PlayerAnim a) {
        Graphics2D g = (Graphics2D) g0.create();
        final double s = 100, cx = 50, y0 = 0;
        double tt = t();
        int fx = a.fx();
        int fy = a.fy();
        boolean side = fx != 0;
        boolean back = fy < 0 && !side;
        double walk = a.walking() ? 1.0 : 0.0;
        double ph = a.phase();
        double swing = Math.sin(ph);

        g.translate(x, y);
        g.scale(tile / 100.0, tile / 100.0);

        // ----- transformasi badan: napas / bobbing / squash-stretch / condong -----
        double breathe = a.walking() ? 0 : Math.sin(tt * 2.4) * 0.022;
        double sy = 1 + 0.08 * a.stretch() + breathe;
        double sx = 1 - 0.06 * a.stretch() - breathe * 0.5;
        double bob = a.walking() ? -Math.abs(Math.sin(ph)) * 4.5 : 0;
        double lean = fx * 0.10 * walk + (a.place() >= 0 ? fx * 0.12 * Math.sin(a.place() * Math.PI) : 0);
        g.translate(50, 92);
        g.rotate(lean);
        g.scale(sx, sy);
        g.translate(-50, -92 + bob);

        // bayangan kecil dipasang oleh ObliquePainter; di sini hanya badan

        // ----- ransel (di belakang badan) -----
        if (!back) {
            double px = fx > 0 ? 19 : fx < 0 ? 63 : 16;
            RoundRectangle2D pack = new RoundRectangle2D.Double(px, 46, 22, 34, 8, 8);
            g.setColor(new Color(0x6C757D));
            g.fill(pack);
            g.setColor(new Color(0xFF3B30));
            g.fill(new Ellipse2D.Double(px + 6, 52, 10, 10));
            stroke(g, s, 0.05);
            g.setColor(INK);
            g.draw(pack);
        }

        // ----- kaki -----
        double lx1 = side ? 42 : 38.5, lx2 = side ? 54 : 61.5;
        double l1x = 0, l2x = 0, l1y = 0, l2y = 0;
        if (a.walking() || Math.abs(swing) > 0.02) {
            if (side) {
                l1x = swing * 9;
                l2x = -swing * 9;
            }
            l1y = -Math.max(0, swing) * 5;
            l2y = -Math.max(0, -swing) * 5;
        }
        g.setColor(new Color(0x3D2B1F));
        g.fill(new RoundRectangle2D.Double(lx1 - 8.5 + l1x, 78 + l1y, 17, 15, 8, 8));
        g.fill(new RoundRectangle2D.Double(lx2 - 8.5 + l2x, 78 + l2y, 17, 15, 8, 8));

        // ----- lengan jauh (di belakang badan, hanya tampak dari samping) -----
        if (side) {
            arm(g, 50, 52, armAngle(a, fx, fy, swing, true), true, a);
        }

        // ----- badan: baju terusan oranye -----
        Graphics2D gb = (Graphics2D) g.create();
        if (side) {
            gb.translate(50, 0);
            gb.scale(0.82, 1);
            gb.translate(-50, 0);
        }
        RoundRectangle2D body = new RoundRectangle2D.Double(cx - 24, 44, 48, 40, 18, 18);
        gb.setPaint(new GradientPaint(0, 44, new Color(0xFF9F1C), 0, 84, new Color(0xE36414)));
        gb.fill(body);
        gb.setColor(new Color(0xFFE066));
        gb.fill(new Rectangle2D.Double(cx - 24, 64, 48, 5)); // pita reflektif
        stroke(gb, s, 0.05);
        gb.setColor(INK);
        gb.draw(body);
        gb.dispose();

        // ransel terlihat di depan badan bila menghadap atas
        if (back) {
            RoundRectangle2D pack = new RoundRectangle2D.Double(33, 48, 34, 32, 10, 10);
            g.setColor(new Color(0x6C757D));
            g.fill(pack);
            g.setColor(new Color(0xFF3B30));
            g.fill(new Ellipse2D.Double(45, 58, 10, 10));
            stroke(g, s, 0.05);
            g.setColor(INK);
            g.draw(pack);
        }

        // ----- lengan dekat / kedua lengan -----
        if (side) {
            arm(g, 50, 52, armAngle(a, fx, fy, swing, false), false, a);
        } else {
            arm(g, 27, 52, armAngle(a, fx, fy, swing, true), true, a);
            arm(g, 73, 52, -armAngle(a, fx, fy, swing, false), false, a);
        }

        // ----- kepala -----
        double hx = fx * 4, hyShift = fy > 0 ? 1.5 : 0;
        Ellipse2D head = new Ellipse2D.Double(cx - 26 + hx * 0.5, 14 + hyShift, 52, 48);
        g.setColor(back ? new Color(0x6B4A36) : new Color(0xFFCBA4));
        g.fill(head);
        stroke(g, s, 0.05);
        g.setColor(INK);
        g.draw(head);

        if (!back) {
            double ex = fx * 9, ey = fy > 0 ? 1 : 0;
            double gap = side ? 3 : 4;
            eye(g, cx - 17 + ex, 32 + ey, 100, 0.13, 0.17);
            eye(g, cx + gap + ex, 32 + ey, 100, 0.13, 0.17);
            // pipi merona
            g.setColor(new Color(255, 120, 120, 90));
            g.fill(new Ellipse2D.Double(cx - 22 + ex, 47 + ey, 8, 5));
            g.fill(new Ellipse2D.Double(cx + 14 + ex, 47 + ey, 8, 5));
        }

        // ----- helm tambang kuning -----
        Path2D helmet = new Path2D.Double();
        helmet.moveTo(cx - 30 + hx * 0.5, y0 + 30);
        helmet.curveTo(cx - 30 + hx * 0.5, y0 - 2, cx + 30 + hx * 0.5, y0 - 2, cx + 30 + hx * 0.5, y0 + 30);
        helmet.closePath();
        if (back) { // dari belakang helm menutupi sampai tengkuk
            helmet.moveTo(cx - 28, 30);
            helmet.curveTo(cx - 28, 58, cx + 28, 58, cx + 28, 30);
            helmet.closePath();
        }
        g.setColor(new Color(0xFFD60A));
        g.fill(helmet);
        g.setColor(new Color(0xFFF3B0));
        g.fill(new Ellipse2D.Double(cx - 16 + hx * 0.5, 7, 14, 7));
        g.setColor(INK);
        g.draw(helmet);
        g.draw(new Line2D.Double(cx - 33 + hx * 0.5, 30, cx + 33 + hx * 0.5, 30));

        // ----- lampu helm menyala (bergeser ke arah hadap) -----
        double lampX = cx + fx * 7 + hx * 0.5, lampY = 13;
        if (!back && !GfxQuality.low) {
            g.setPaint(new RadialGradientPaint(new Point2D.Double(lampX, lampY), 22f,
                    new float[] {0f, 1f}, new Color[] {new Color(255, 245, 160, 220), new Color(255, 245, 160, 0)}));
            g.fill(new Ellipse2D.Double(lampX - 22, lampY - 22, 44, 44));
        }
        if (!back) {
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(lampX - 5, lampY - 5, 10, 10));
            g.setColor(INK);
            g.draw(new Ellipse2D.Double(lampX - 5, lampY - 5, 10, 10));
        }
        g.dispose();
    }

    /** Sudut ayun lengan (radian, 0 = menjuntai ke bawah). Positif = tangan ke -x (kiri layar). */
    private static double armAngle(PlayerAnim a, int fx, int fy, double swing, boolean first) {
        double angle;
        if (a.fx() != 0) {
            // tampak samping: "maju" = arah hadap; lengan pertama = jauh, kedua = dekat
            double sgn = first ? 1 : -1;
            angle = -fx * sgn * swing * 0.85;
            if (a.place() >= 0) {
                angle = -fx * 1.45 * Math.sin(a.place() * Math.PI);
            }
        } else {
            double sw = a.walking() ? swing : 0;
            angle = (first ? 0.14 : -0.14) + (first ? 1 : -1) * Math.sin(t() * 2.4) * 0.03 + sw * 0.22 * (first ? 1 : -1);
            if (a.place() >= 0) {
                double ph = Math.sin(a.place() * Math.PI);
                angle = (first ? -1 : 1) * 0.7 * ph;
            }
            if (!first) {
                angle = -angle; // pemanggil membalik untuk lengan kanan
            }
        }
        return angle;
    }

    private static void arm(Graphics2D g, double sx, double sy, double angle, boolean far, PlayerAnim a) {
        Graphics2D ga = (Graphics2D) g.create();
        ga.translate(sx, sy);
        ga.rotate(angle);
        double len = a.place() >= 0 && a.fx() == 0 ? 20 - 5 * Math.sin(a.place() * Math.PI) : 22;
        RoundRectangle2D sleeve = new RoundRectangle2D.Double(-4.8, -2, 9.6, len, 9, 9);
        ga.setPaint(far ? new Color(0xE36414) : new Color(0xFF9F1C));
        ga.fill(sleeve);
        ga.setStroke(new BasicStroke(4.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        ga.setColor(INK);
        ga.draw(sleeve);
        Ellipse2D glove = new Ellipse2D.Double(-5.6, len - 6, 11.2, 11.2);
        ga.setColor(new Color(0x6C757D));
        ga.fill(glove);
        ga.setColor(INK);
        ga.draw(glove);
        ga.dispose();
    }

    // ===== Makhluk anomali (normal enemy) =====
    // Digambar dalam kotak 100 x 100 (simetris kiri-kanan) supaya rapi, lalu diskalakan ke ukuran tile.

    // Hanya "squash" yang bergantung waktu (periode 2*PI/6 detik), jadi gambarnya di-cache
    // sebagai 16 frame per ukuran tile dan dipakai ulang.
    private static final int ENEMY_FRAMES = 16;
    private static final double ENEMY_PERIOD = 2 * Math.PI / 6;
    private static final double ENEMY_MARGIN = 0.15;
    private final java.util.Map<Integer, java.awt.image.BufferedImage[]> enemyCache = new java.util.HashMap<>();

    void enemy(Graphics2D g0, int x, int y, int s) {
        java.awt.image.BufferedImage[] frames = enemyCache.computeIfAbsent(s, k -> new java.awt.image.BufferedImage[ENEMY_FRAMES]);
        int idx = (int) (((t() % ENEMY_PERIOD) / ENEMY_PERIOD) * ENEMY_FRAMES) % ENEMY_FRAMES;
        if (frames[idx] == null) {
            int m = (int) Math.ceil(s * ENEMY_MARGIN);
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(s + 2 * m, s + 2 * m, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D ig = img.createGraphics();
            try {
                CartoonPainter.enableQuality(ig);
                enemyAt(ig, m, m, s, idx * ENEMY_PERIOD / ENEMY_FRAMES);
            } finally {
                ig.dispose();
            }
            frames[idx] = img;
        }
        int m = (int) Math.ceil(s * ENEMY_MARGIN);
        g0.drawImage(frames[idx], x - m, y - m, null);
    }

    private void enemyAt(Graphics2D g0, int x, int y, int s, double tt) {
        Graphics2D g = (Graphics2D) g0.create();
        double step = Math.abs(Math.sin(tt * 3));          // 0 = menapak, 1 = di puncak langkah
        double squash = 1 - 0.05 * (1 - step) + 0.02 * step; // gepeng saat menapak, sedikit memanjang di atas
        g.translate(x, y);
        g.scale(s / 100.0, s / 100.0);
        // bayangan menempel di lantai; mengecil sedikit saat badan terangkat
        g.setColor(new Color(0, 0, 0, (int) (120 - 25 * step)));
        double sw = 74 - 8 * step;
        g.fill(new Ellipse2D.Double(50 - sw / 2, 88.5, sw, 9));
        g.translate(50, 92 - 1.8 * step);
        g.scale(1 / squash, squash);
        g.translate(-50, -92);

        // aura ungu lembut
        g.setPaint(new RadialGradientPaint(new Point2D.Double(50, 56), 50f,
                new float[] {0.35f, 1f}, new Color[] {new Color(190, 90, 255, 60), new Color(190, 90, 255, 0)}));
        g.fill(new Ellipse2D.Double(2, 10, 96, 78));

        g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        // kaki batu
        for (int i = 0; i < 2; i++) {
            RoundRectangle2D foot = new RoundRectangle2D.Double(24 + i * 38, 82, 14, 10, 6, 6);
            g.setColor(new Color(0x3A2E40));
            g.fill(foot);
            g.setColor(INK);
            g.draw(foot);
        }

        // kristal ungu di kepala (tiga, simetris)
        double[][] crystals = {{34, 40, 14, 22}, {66, 40, 14, 22}, {50, 36, 18, 32}};
        for (int i = 0; i < crystals.length; i++) {
            double cx = crystals[i][0], base = crystals[i][1], w = crystals[i][2], h = crystals[i][3];
            Path2D c = poly(cx - w / 2, base, cx - w * 0.15, base - h, cx + w * 0.15, base - h, cx + w / 2, base);
            g.setPaint(new GradientPaint((float) cx, (float) (base - h), new Color(0xEBC4FF), (float) cx, (float) base, new Color(0x9D4EDD)));
            g.fill(c);
            g.setColor(INK);
            g.draw(c);
            g.setColor(new Color(255, 255, 255, 120));
            g.draw(new Line2D.Double(cx - w * 0.1, base - h * 0.75, cx - w * 0.22, base - h * 0.25));
        }

        // badan batu: bentuk membulat dengan dua faset terang
        RoundRectangle2D body = new RoundRectangle2D.Double(12, 38, 76, 50, 34, 34);
        g.setPaint(new GradientPaint(0, 38, new Color(0x7A6A86), 0, 88, new Color(0x372C3F)));
        g.fill(body);
        g.setColor(new Color(255, 255, 255, 38));
        g.fill(new RoundRectangle2D.Double(20, 43, 60, 14, 14, 14));
        g.setColor(INK);
        g.draw(body);

        // mata menyala (simetris) dengan alis marah
        for (int i = 0; i < 2; i++) {
            double ex = 28 + i * 28;
            g.setPaint(new RadialGradientPaint(new Point2D.Double(ex + 8, 61), 13f,
                    new float[] {0f, 1f}, new Color[] {new Color(255, 230, 0, 210), new Color(255, 230, 0, 0)}));
            g.fill(new Ellipse2D.Double(ex - 6, 48, 28, 26));
            Path2D eye = i == 0 ? poly(ex, 56, ex + 16, 60, ex + 14, 68, ex + 2, 67)
                    : poly(ex + 16, 56, ex, 60, ex + 2, 68, ex + 14, 67);
            g.setColor(new Color(0xFFE600));
            g.fill(eye);
            g.setColor(INK);
            g.draw(eye);
            g.fill(new Ellipse2D.Double(ex + 5.5, 59.5, 5, 6));
        }

        // mulut bergerigi
        Path2D mouth = poly(36, 76, 42, 81, 46, 76, 50, 81, 54, 76, 58, 81, 64, 76, 64, 80, 36, 80);
        g.setColor(INK);
        g.fill(mouth);
        g.setColor(Color.WHITE);
        g.fill(poly(42, 76, 44, 79, 46, 76));
        g.fill(poly(54, 76, 56, 79, 58, 76));
        g.dispose();
    }

    // ===== Hades (boss) =====
    // Digambar dalam kotak 100 x 100 lalu diskalakan 2x tile dan berdiri di dasar tile.

    // Bagian badan Hades yang tidak bergantung waktu.
    private void bossBodyStatic(Graphics2D g) {
        final double tt = 0.0;
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Color steel = new Color(0x3A3236);
        Color steelLight = new Color(0x5C4F54);
        Color rust = new Color(0xA8401C);

        // cerobong di punggung + asap
        for (int i = 0; i < 2; i++) {
            double px = 26 + i * 40;
            g.setColor(new Color(0x2B2427));
            g.fill(new RoundRectangle2D.Double(px, 6, 8, 26, 3, 3));
            g.setColor(INK);
            g.draw(new RoundRectangle2D.Double(px, 6, 8, 26, 3, 3));
        }

        // kaki: dua tiang piston dengan tempurung lutut
        for (int i = 0; i < 2; i++) {
            double lx = 30 + i * 28;
            RoundRectangle2D leg = new RoundRectangle2D.Double(lx, 66, 16, 26, 5, 5);
            g.setPaint(new GradientPaint((float) lx, 0, steelLight, (float) (lx + 16), 0, steel));
            g.fill(leg);
            g.setColor(INK);
            g.draw(leg);
            g.setColor(rust);
            g.fill(new Ellipse2D.Double(lx + 3, 68, 10, 9));
            g.setColor(INK);
            g.draw(new Ellipse2D.Double(lx + 3, 68, 10, 9));
            // telapak
            g.setColor(new Color(0x2B2427));
            g.fill(new RoundRectangle2D.Double(lx - 3, 88, 22, 8, 4, 4));
            g.setColor(INK);
            g.draw(new RoundRectangle2D.Double(lx - 3, 88, 22, 8, 4, 4));
        }

        // lengan kiri: palu raksasa
        RoundRectangle2D lArm = new RoundRectangle2D.Double(6, 40, 14, 30, 6, 6);
        g.setPaint(new GradientPaint(6, 0, steelLight, 20, 0, steel));
        g.fill(lArm);
        g.setColor(INK);
        g.draw(lArm);
        RoundRectangle2D fist = new RoundRectangle2D.Double(0, 62, 24, 22, 8, 8);
        g.setColor(rust);
        g.fill(fist);
        g.setColor(INK);
        g.draw(fist);
        g.setColor(new Color(0xFFC300));
        g.fill(new Rectangle2D.Double(3, 70, 18, 3));

        // lengan kanan: bor berputar
        RoundRectangle2D rArm = new RoundRectangle2D.Double(80, 40, 14, 26, 6, 6);
        g.setPaint(new GradientPaint(80, 0, steel, 94, 0, steelLight));
        g.fill(rArm);
        g.setColor(INK);
        g.draw(rArm);
        Path2D drill = poly(78, 62, 96, 62, 87, 94);
        g.setPaint(new GradientPaint(78, 0, new Color(0xDEE2E6), 96, 0, new Color(0x6C757D)));
        g.fill(drill);
        double spin = 0.3;
        g.setClip(drill);
        g.setColor(new Color(60, 60, 66, 170));
        for (int k = 0; k < 5; k++) {
            double yy = 62 + ((k + spin) % 5) * 6.5;
            g.draw(new Line2D.Double(76, yy, 98, yy + 3));
        }
        g.setClip(null);
        g.setColor(INK);
        g.draw(drill);

        // torso: trapesium baja berkarat
        Path2D torso = poly(22, 32, 78, 32, 84, 50, 74, 70, 26, 70, 16, 50);
        g.setPaint(new GradientPaint(0, 32, new Color(0x4B3F44), 0, 70, new Color(0x2B2427)));
        g.fill(torso);
        g.setColor(INK);
        g.draw(torso);
        // pelat karat di sisi
        g.setColor(rust);
        g.fill(poly(18, 50, 26, 36, 30, 66, 22, 62));
        g.fill(poly(82, 50, 74, 36, 70, 66, 78, 62));
        g.setColor(INK);
        g.draw(poly(18, 50, 26, 36, 30, 66, 22, 62));
        g.draw(poly(82, 50, 74, 36, 70, 66, 78, 62));

        // tungku di dada: menyala dengan jeruji
        Ellipse2D core = new Ellipse2D.Double(38, 42, 24, 22);
        g.setPaint(new GradientPaint(0, 42, new Color(0xFFE066), 0, 64, new Color(0xFF4D00)));
        g.fill(core);
        g.setColor(new Color(0x2B2427));
        g.setStroke(new BasicStroke(2.2f));
        for (int i = 0; i < 3; i++) {
            g.draw(new Line2D.Double(38, 48 + i * 6, 62, 48 + i * 6));
        }
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(INK);
        g.draw(core);
        // sabuk bahaya kuning-hitam
        g.setClip(poly(26, 62, 74, 62, 74, 70, 26, 70));
        for (int i = -1; i < 7; i++) {
            g.setColor(new Color(0xFFC300));
            g.fill(poly(26 + i * 9, 70, 31 + i * 9, 70, 37 + i * 9, 62, 32 + i * 9, 62));
        }
        g.setClip(null);

        // bahu dengan duri
        for (int i = 0; i < 2; i++) {
            double sx = i == 0 ? 12 : 88;
            double dir = i == 0 ? -1 : 1;
            Ellipse2D pauldron = new Ellipse2D.Double(sx - 14, 28, 28, 24);
            g.setPaint(new GradientPaint(0, 28, steelLight, 0, 52, steel));
            g.fill(pauldron);
            g.setColor(INK);
            g.draw(pauldron);
            for (int k = 0; k < 3; k++) {
                double kx = sx + dir * (k * 5 - 2);
                Path2D spike = poly(kx - 3, 32 + k * 3, kx + dir * 2, 18 + k * 4 - 2, kx + 3, 32 + k * 3);
                g.setColor(new Color(0xFFC300));
                g.fill(spike);
                g.setColor(INK);
                g.draw(spike);
            }
        }

        // kepala bertanduk dengan mata merah menyala
        Path2D head = poly(36, 14, 64, 14, 68, 30, 58, 36, 42, 36, 32, 30);
        g.setPaint(new GradientPaint(0, 14, new Color(0x5C4F54), 0, 36, new Color(0x2E2528)));
        g.fill(head);
        g.setColor(INK);
        g.draw(head);
        for (int i = 0; i < 2; i++) {
            double dir = i == 0 ? -1 : 1;
            double hx = i == 0 ? 36 : 64;
            Path2D horn = new Path2D.Double();
            horn.moveTo(hx, 20);
            horn.curveTo(hx + dir * 12, 20, hx + dir * 16, 10, hx + dir * 12, -2);
            horn.curveTo(hx + dir * 10, 8, hx + dir * 6, 12, hx - dir * 2, 12);
            horn.closePath();
            g.setPaint(new GradientPaint(0, -2, new Color(0xFFD166), 0, 20, new Color(0xC1121F)));
            g.fill(horn);
            g.setColor(INK);
            g.draw(horn);
        }
    }

    private static final double BOSS_MARGIN = 0.12;
    private java.awt.image.BufferedImage bossCache;
    private int bossCacheSize = -1;

    /** Badan Hades yang tidak beranimasi digambar sekali ke gambar, lalu dipakai ulang tiap frame. */
    private java.awt.image.BufferedImage bossBody(int px) {
        if (bossCache == null || bossCacheSize != px) {
            int m = (int) Math.ceil(px * BOSS_MARGIN);
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(px + 2 * m, px + 2 * m, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            try {
                CartoonPainter.enableQuality(g);
                g.translate(m, m);
                g.scale(px / 100.0, px / 100.0);
                bossBodyStatic(g);
            } finally {
                g.dispose();
            }
            bossCache = img;
            bossCacheSize = px;
        }
        return bossCache;
    }

    void boss(Graphics2D g0, int x, int y, int s, BossPose pose) {
        Graphics2D g = (Graphics2D) g0.create();
        double tt = t();
        int px = s * 2;
        double size = px;
        double bx = x + s / 2.0 - size / 2;
        double by = y + s * 0.95 - size;
        double glow = 0.55 + 0.45 * Math.sin(tt * 4);
        double shake = 0;

        g.translate(bx, by);
        g.scale(size / 100.0, size / 100.0);
        java.awt.geom.AffineTransform base = g.getTransform();

        // aura emas saat rentan (di belakang badan), lalu pose sesuai serangan
        BossFx.aura(g, pose);
        BossFx.applyPose(g, pose);

        // cahaya lava di bawah kaki
        if (!GfxQuality.low) {
            g.setPaint(new RadialGradientPaint(new Point2D.Double(50, 90), 48f,
                    new float[] {0f, 1f}, new Color[] {new Color(255, 110, 20, (int) (120 + 80 * glow)), new Color(255, 110, 20, 0)}));
            g.fill(new Ellipse2D.Double(0, 66, 100, 50));
        }

        g.translate(shake, 0);
        // badan (statis, di-cache) digambar pada ukuran piksel aslinya
        int m = (int) Math.ceil(px * BOSS_MARGIN);
        java.awt.geom.AffineTransform inLocal = g.getTransform();
        g.scale(100.0 / px, 100.0 / px);
        g.drawImage(bossBody(px), -m, -m, null);
        g.setTransform(inLocal);

        // bagian beranimasi: asap cerobong, cahaya tungku, mata menyala
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 2; i++) {
            double px2 = 26 + i * 40;
            for (int k = 0; k < 3; k++) {
                double ph = (tt * 0.7 + k / 3.0 + i * 0.2) % 1.0;
                double r = 3 + ph * 5;
                g.setColor(new Color(110, 98, 104, (int) (150 * (1 - ph))));
                g.fill(new Ellipse2D.Double(px2 + 4 - r + Math.sin(ph * 7 + i) * 3, 8 - ph * 22 - r, r * 2, r * 2));
            }
        }
        if (!GfxQuality.low) {
            g.setPaint(new RadialGradientPaint(new Point2D.Double(50, 52), 22f,
                    new float[] {0f, 1f}, new Color[] {new Color(255, 200, 40, (int) (150 + 90 * glow)), new Color(255, 90, 10, 0)}));
            g.fill(new Ellipse2D.Double(24, 28, 52, 48));
        }
        {
            Ellipse2D coreLive = new Ellipse2D.Double(38, 42, 24, 22);
            g.setColor(new Color(255, 230, 120, (int) (40 + 70 * glow)));
            g.fill(coreLive);
        }
        // mata
        for (int i = 0; i < 2; i++) {
            double ex = 40 + i * 12;
            Path2D eye = i == 0 ? poly(ex, 22, ex + 8, 25, ex + 8, 29, ex, 28) : poly(ex + 8, 22, ex, 25, ex, 29, ex + 8, 28);
            g.setPaint(new RadialGradientPaint(new Point2D.Double(ex + 4, 26), 9f,
                    new float[] {0f, 1f}, new Color[] {new Color(255, 40, 40, 200), new Color(255, 40, 40, 0)}));
            g.fill(new Ellipse2D.Double(ex - 5, 17, 18, 18));
            g.setColor(pose.vulnerable() ? new Color(255, 214, 102) : new Color(255, (int) (60 + 60 * glow), 30));
            g.fill(eye);
        }
        // efek di depan badan (perisai kebal, muatan sinar, bintang pusing, tanda seru)
        g.setTransform(base);
        BossFx.overlay(g, pose);
        g.dispose();
    }

    // ===== Bantu =====

    private static Path2D poly(double... pts) {
        Path2D path = new Path2D.Double();
        path.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) {
            path.lineTo(pts[i], pts[i + 1]);
        }
        path.closePath();
        return path;
    }

    private static void stroke(Graphics2D g, double size, double width) {
        g.setStroke(new BasicStroke((float) Math.max(1.6, size * width), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    }

    private static void eye(Graphics2D g, double x, double y, int s, double w, double h) {
        boolean blink = (System.currentTimeMillis() / 100) % 38 == 0;
        g.setColor(Color.WHITE);
        double eh = blink ? s * 0.02 : s * h;
        g.fill(new Ellipse2D.Double(x, y + (s * h - eh) / 2, s * w, eh));
        if (!blink) {
            g.setColor(INK);
            g.fill(new Ellipse2D.Double(x + s * w * 0.35, y + s * h * 0.38, s * w * 0.5, s * h * 0.5));
        }
        g.setColor(INK);
        g.setStroke(new BasicStroke(Math.max(1.2f, s / 30f)));
        g.draw(new Ellipse2D.Double(x, y + (s * h - eh) / 2, s * w, eh));
    }
}
