package bomberman.gui;

import bomberman.model.Position;
import bomberman.model.map.GameMap;
import bomberman.view.HudInfo;
import bomberman.view.RenderSnapshot;
import bomberman.view.Sprite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Comparator;
import java.util.List;
import javax.swing.JPanel;

/** Menggambar HUD, map, dan sprite dari RenderSnapshot terbaru. Ukuran tile mengikuti ukuran jendela. */
public final class GamePanel extends JPanel {
    private static final int BASE_TILE = 48;
    // Efek muncul dimulai sedikit setelah efek mati supaya keduanya terlihat berurutan.
    private static final long SPAWN_DELAY_MS = 450;
    private static final int HUD_HEIGHT = 64;
    private static final int STATUS_HEIGHT = 32;

    private Theme theme = Theme.JELLY;
    private CartoonPainter painter = new CartoonPainter(theme);
    private ObliquePainter oblique;
    private final HudPainter hudPainter = new HudPainter();
    private final CaveBackdrop backdrop = new CaveBackdrop();
    private final ToastCenter toasts = new ToastCenter();
    private final MotionSmoother motion = new MotionSmoother();
    // Diagnosa performa: jalankan dengan -Dnangor.fps=true untuk menampilkan fps dan ms/frame di pojok kiri bawah.
    private static final boolean SHOW_FPS = Boolean.getBoolean("nangor.fps");
    private final javax.swing.Timer repaintTimer;
    private double adaptAvg;
    private long slowSince;
    private long lowSince;
    private double paintMillisAvg;
    private long lastPaintEnd;
    private double fpsAvg;
    private final java.util.List<Effect> effects = new java.util.ArrayList<>();
    // Posisi terakhir tiap pemain (indeks 0 = P1, 1 = P2), untuk efek mati dan muncul.
    private final Position[] lastPlayerPos = new Position[2];
    private final long[] lastDeathMillis = {Long.MIN_VALUE / 2, Long.MIN_VALUE / 2};
    private bomberman.model.map.GameMap lastMap;
    private volatile RenderSnapshot snapshot;
    private volatile boolean dimmed;
    private final SfxDirector sfx = new SfxDirector();
    private final UiKit.StonePanel overlayBox = new UiKit.StonePanel();

    public GamePanel() {
        setBackground(theme.bg());
        setFocusable(true);
        setOpaque(true);
        // Animasi (lava, bom, efek mati/respawn) digambar ulang sekitar 60 kali per detik.
        repaintTimer = new javax.swing.Timer(16, e -> repaint());
        repaintTimer.start();
        setLayout(new GridBagLayout());
        overlayBox.setOpaque(false);
        overlayBox.setLayout(new BoxLayout(overlayBox, BoxLayout.Y_AXIS));
        overlayBox.setBorder(javax.swing.BorderFactory.createEmptyBorder(34, 44, 26, 44));
        overlayBox.setVisible(false);
        add(overlayBox);
        setPreferredSize(new Dimension(14 * BASE_TILE, HUD_HEIGHT + 10 * BASE_TILE + STATUS_HEIGHT));
    }

    /**
     * Penyesuaian otomatis: bila waktu gambar rata-rata terus di atas 13 ms (komputer lambat atau jendela besar),
     * pindah ke mode ringan (efek gradien dikurangi, 30 fps). Kembali normal bila sudah jauh lebih cepat.
     */
    private void adaptQuality(double ms) {
        adaptAvg = adaptAvg == 0 ? ms : adaptAvg * 0.93 + ms * 0.07;
        long now = System.currentTimeMillis();
        if (!GfxQuality.low) {
            if (adaptAvg > 13.0) {
                if (slowSince == 0) {
                    slowSince = now;
                } else if (now - slowSince > 1500) {
                    GfxQuality.low = true;
                    repaintTimer.setDelay(33);
                    lowSince = now;
                    slowSince = 0;
                }
            } else {
                slowSince = 0;
            }
        } else if (adaptAvg < 5.0 && now - lowSince > 10000) {
            GfxQuality.low = false;
            repaintTimer.setDelay(16);
        }
    }

    void setTheme(Theme theme) {
        this.theme = theme;
        this.painter = new CartoonPainter(theme);
        this.oblique = theme.oblique() ? new ObliquePainter(theme) : null;
        setBackground(theme.bg());
    }

    boolean isPixelated() {
        return theme.pixelated();
    }

    void setSnapshot(RenderSnapshot snapshot) {
        trackPlayer(snapshot);
        sfx.observe(snapshot);
        motion.update(snapshot.sprites());
        this.snapshot = snapshot;
    }

    // Mendeteksi player hilang (mati) atau muncul/melompat (respawn) dari urutan snapshot.
    private void trackPlayer(RenderSnapshot snap) {
        Position[] now = new Position[2];
        for (Sprite s : snap.sprites()) {
            int idx = playerIndex(s.symbol());
            if (idx >= 0) {
                now[idx] = s.position();
            }
        }
        long t = System.currentTimeMillis();
        synchronized (effects) {
            if (snap.map() != lastMap) {
                // game baru: hapus efek lama
                effects.clear();
                lastMap = snap.map();
                java.util.Arrays.fill(lastPlayerPos, null);
                java.util.Arrays.fill(lastDeathMillis, Long.MIN_VALUE / 2);
                toasts.reset(snap.hud());
                sfx.reset();
            }
            toasts.observe(snap.hud(), t);
            for (int i = 0; i < now.length; i++) {
                trackOnePlayer(i, now[i], t);
            }
        }
    }

    /** 0 untuk P1 ('P'/'Q'), 1 untuk P2 ('2'/'@'), -1 bukan pemain. */
    static int playerIndex(char symbol) {
        return switch (symbol) {
            case 'P', 'Q' -> 0;
            case '2', '@' -> 1;
            default -> -1;
        };
    }

    /**
     * Geseran gambar (dalam petak) untuk P1/P2 yang berdiri di petak yang sama, misalnya di titik
     * spawn, supaya keduanya terlihat berdampingan. Posisi di game tidak berubah.
     */
    static double coopNudge(Sprite sp, List<Sprite> all) {
        int me = playerIndex(sp.symbol());
        if (me < 0) {
            return 0;
        }
        for (Sprite other : all) {
            int o = playerIndex(other.symbol());
            if (o >= 0 && o != me && other.position().equals(sp.position())) {
                return me == 0 ? -0.2 : 0.2;
            }
        }
        return 0;
    }

    private void trackOnePlayer(int i, Position now, long t) {
        Position last = lastPlayerPos[i];
        if (last != null && now == null) {
            effects.add(new Effect(Effect.Kind.DEATH, last, t));
            Sfx.play(Sfx.Id.DEATH);
            lastDeathMillis[i] = t;
        } else if (last == null && now != null) {
            effects.add(new Effect(Effect.Kind.SPAWN, now, t + spawnDelay(i, t)));
        } else if (last != null
                && Math.abs(last.row() - now.row()) + Math.abs(last.col() - now.col()) > 1) {
            effects.add(new Effect(Effect.Kind.DEATH, last, t));
            Sfx.play(Sfx.Id.DEATH);
            lastDeathMillis[i] = t;
            effects.add(new Effect(Effect.Kind.SPAWN, now, t + SPAWN_DELAY_MS));
        }
        lastPlayerPos[i] = now;
    }

    // Muncul awal permainan langsung; muncul setelah mati menunggu animasi mati.
    private long spawnDelay(int i, long t) {
        return t - lastDeathMillis[i] < 1500 ? SPAWN_DELAY_MS : 0;
    }

    private java.util.List<Effect> activeEffects() {
        long now = System.currentTimeMillis();
        synchronized (effects) {
            effects.removeIf(e -> e.progress(now) > 1.0);
            return new java.util.ArrayList<>(effects);
        }
    }

    /**
     * Menampilkan judul besar + tombol di atas map (pause, menang, kalah).
     * Daftar tombol berisi pasangan (teks, aksi). Dipanggil dari thread UI.
     */
    public void showOverlay(String title, String subtitle, java.util.List<JButton> buttons) {
        overlayBox.removeAll();
        Color tc = title.startsWith("VICTORY") ? new Color(0xFFD60A) : title.startsWith("GAME") ? new Color(0xFF5A4A) : Color.WHITE;
        overlayBox.add(UiKit.label(title, Font.BOLD, 54, tc));
        if (subtitle != null) {
            overlayBox.add(Box.createRigidArea(new java.awt.Dimension(0, 6)));
            overlayBox.add(UiKit.label(subtitle, Font.PLAIN, 18, UiKit.TEXT));
        }
        overlayBox.add(Box.createRigidArea(new java.awt.Dimension(0, 20)));
        for (JButton b : buttons) {
            overlayBox.add(b);
            overlayBox.add(Box.createRigidArea(new java.awt.Dimension(0, 10)));
        }
        overlayBox.setVisible(true);
        overlayBox.showPop();
        dimmed = true;
        revalidate();
        repaint();
    }

    public void hideOverlay() {
        overlayBox.setVisible(false);
        overlayBox.removeAll();
        dimmed = false;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        long paintStart = System.nanoTime();
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            CartoonPainter.enableQuality(g);
            RenderSnapshot snap = snapshot;
            double clock = System.nanoTime() / 1e9;
            if (snap != null) {
                backdrop.paintBack(g, getWidth(), getHeight(), clock);
            } else {
                g.setColor(theme.bg());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
            if (snap == null) {
                drawCentered(g, "Memuat...", Font.BOLD, 28, getHeight() / 2, Color.WHITE);
                return;
            }
            motion.step();
            GameMap map = snap.map();
            ObliquePainter ob = oblique;
            // mode 2.5D butuh ruang ekstra di atas untuk tinggi blok baris pertama
            double extra = ob != null ? ObliquePainter.DEPTH_RATIO : 0.0;
            int tile = Math.max(8, Math.min(getWidth() / map.cols(),
                    (int) ((getHeight() - HUD_HEIGHT - STATUS_HEIGHT) / (map.rows() + extra))));
            int mapW = tile * map.cols();
            int left = (getWidth() - mapW) / 2;
            int lift = ob != null ? ObliquePainter.depth(tile) : 0;
            int top = HUD_HEIGHT + lift;

            if (ob != null) {
                ob.paint(g, snap, left, top, tile, motion, activeEffects());
            } else {
                drawMap(g, map, left, top, tile);
                drawSprites(g, snap.sprites(), left, top, tile);
            }
            backdrop.paintSparks(g, left, top, mapW, tile * map.rows(), tile, clock);
            hudPainter.paint(g, snap.hud(), left, mapW, HUD_HEIGHT);
            int noticeY = top - lift + 8;
            if (snap.hud().hasBoss()) {
                noticeY = hudPainter.paintBossBar(g, snap.hud(), left + mapW / 2, noticeY, mapW) + 8;
            }
            toasts.paint(g, left + mapW / 2, noticeY, System.currentTimeMillis());
            drawStatus(g, snap.hud(), left, top + tile * map.rows(), mapW);
            drawOverlay(g, left, top - lift, mapW, tile * map.rows() + lift);
        } finally {
            adaptQuality((System.nanoTime() - paintStart) / 1e6);
            if (SHOW_FPS) {
                long end = System.nanoTime();
                double ms = (end - paintStart) / 1e6;
                paintMillisAvg = paintMillisAvg == 0 ? ms : paintMillisAvg * 0.95 + ms * 0.05;
                if (lastPaintEnd != 0) {
                    double fps = 1e9 / (end - lastPaintEnd);
                    fpsAvg = fpsAvg == 0 ? fps : fpsAvg * 0.95 + fps * 0.05;
                }
                lastPaintEnd = end;
                g.setFont(Fonts.display(13));
                g.setColor(java.awt.Color.WHITE);
                g.drawString(String.format("%.0f fps | paint %.1f ms | %dx%d%s", fpsAvg, paintMillisAvg, getWidth(), getHeight(),
                        GfxQuality.low ? " | mode ringan" : ""),
                        8, getHeight() - 8);
            }
            g.dispose();
        }
    }

    private void drawMap(Graphics2D g, GameMap map, int left, int top, int tile) {
        for (int r = 0; r < map.rows(); r++) {
            for (int c = 0; c < map.cols(); c++) {
                painter.drawTile(g, map.getTile(new Position(r, c)), r, c, left + c * tile, top + r * tile, tile);
            }
        }
        for (Position exit : map.exits()) {
            painter.drawExit(g, left + exit.col() * tile, top + exit.row() * tile, tile);
        }
    }

    private void drawSprites(Graphics2D g, List<Sprite> sprites, int left, int top, int tile) {
        sprites.stream()
                .sorted(Comparator.comparingInt(Sprite::layer))
                .forEach(s -> {
                    double[] v = motion.visual(s);
                    double nudge = coopNudge(s, sprites);
                    painter.drawSprite(g, s, left + (int) Math.round((v[1] + nudge) * tile), top + (int) Math.round(v[0] * tile), tile);
                });
    }

    private void drawStatus(Graphics2D g, HudInfo hud, int left, int y, int width) {
        g.setFont(Fonts.display(15));
        g.setColor(new Color(0xEDF2F4));
        FontMetrics fm = g.getFontMetrics();
        String text = hud.status();
        while (fm.stringWidth(text) > width && text.length() > 4) {
            text = text.substring(0, text.length() - 4) + "...";
        }
        g.drawString(text, left + 4, y + STATUS_HEIGHT / 2 + fm.getAscent() / 2 - 2);
    }

    private void drawOverlay(Graphics2D g, int left, int top, int width, int height) {
        if (dimmed) {
            g.setColor(new Color(0, 0, 0, 160));
            g.fillRect(left, top, width, height);
        }
    }

    private void drawCentered(Graphics2D g, String text, int style, int size, int y, Color color) {
        g.setFont(Fonts.display(size));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(color);
        g.drawString(text, (getWidth() - fm.stringWidth(text)) / 2, y);
    }
}
