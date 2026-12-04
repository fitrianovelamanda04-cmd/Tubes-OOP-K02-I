package bomberman.gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.event.HierarchyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Menu utama (F09.1): Single Player, Co-op (2 Player), Pilih Map, How to Play, Exit. Latarnya adegan animasi (MenuScene),
 * yang berulang: P1 dan P2 jatuh dari langit, melambai, lalu dikejar monster; kemudian
 * Deeper dikejar makhluk, melempar bom, lalu Hades muncul. Animasi hanya berjalan saat menu terlihat.
 */
final class MenuPanel extends JPanel {
    private final MenuScene scene = new MenuScene();
    private final LogoPainter logo = new LogoPainter();
    private final JButton[] buttons;
    private final Timer timer;
    private final long startNanos = System.nanoTime();
    /** Untuk pengujian: bila diisi, adegan dibekukan pada detik ini. */
    double fixedTime = -1;
    private MusicPlayer music;
    private String mapName;
    private final java.awt.Rectangle speaker = new java.awt.Rectangle();

    /** Tombol menu ditata dari atas ke bawah sesuai urutan argumen. */
    MenuPanel(JButton... menuButtons) {
        setBackground(UiKit.BG);
        setLayout(null);
        setPreferredSize(new Dimension(672, 568));
        buttons = menuButtons.clone();
        for (JButton b : buttons) {
            add(b);
        }
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (music != null && speaker.contains(e.getPoint())) {
                    music.toggleMute();
                    repaint();
                }
            }
        });
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent e) {
                setCursor(music != null && speaker.contains(e.getPoint())
                        ? java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR) : java.awt.Cursor.getDefaultCursor());
            }
        });
        timer = new Timer(33, e -> repaint());
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    timer.start();
                } else {
                    timer.stop();
                }
            }
        });
    }

    void setMusic(MusicPlayer music) {
        this.music = music;
    }

    /** Nama map aktif, ditampilkan kecil di bawah tombol. */
    void setMapName(String name) {
        this.mapName = name;
        repaint();
    }

    /** Ikon speaker kecil di pojok kanan atas: klik atau tekan M untuk mute. */
    private void drawSpeaker(Graphics2D g, int w) {
        if (music == null || !music.available()) {
            return;
        }
        int sz = 34;
        speaker.setBounds(w - sz - 12, 10, sz, sz);
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRoundRect(speaker.x, speaker.y, sz, sz, 12, 12);
        g.setColor(new Color(0x1B1215));
        g.setStroke(new java.awt.BasicStroke(2.4f));
        g.drawRoundRect(speaker.x, speaker.y, sz, sz, 12, 12);
        double cx = speaker.x + sz / 2.0 - 3;
        double cy = speaker.y + sz / 2.0;
        java.awt.geom.Path2D sp = new java.awt.geom.Path2D.Double();
        sp.moveTo(cx - 8, cy - 4);
        sp.lineTo(cx - 3, cy - 4);
        sp.lineTo(cx + 3, cy - 9);
        sp.lineTo(cx + 3, cy + 9);
        sp.lineTo(cx - 3, cy + 4);
        sp.lineTo(cx - 8, cy + 4);
        sp.closePath();
        boolean off = music.isMuted();
        g.setColor(off ? new Color(0x8A8F9A) : new Color(0xFFD166));
        g.fill(sp);
        g.setColor(new Color(0x1B1215));
        g.setStroke(new java.awt.BasicStroke(1.8f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        g.draw(sp);
        if (off) {
            g.setColor(new Color(0xFF5A4A));
            g.setStroke(new java.awt.BasicStroke(2.6f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g.draw(new java.awt.geom.Line2D.Double(cx + 7, cy - 6, cx + 15, cy + 6));
            g.draw(new java.awt.geom.Line2D.Double(cx + 15, cy - 6, cx + 7, cy + 6));
        } else {
            g.setColor(new Color(0xFFD166));
            g.setStroke(new java.awt.BasicStroke(2.4f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g.draw(new java.awt.geom.Arc2D.Double(cx + 2, cy - 6, 10, 12, -60, 120, java.awt.geom.Arc2D.OPEN));
            g.draw(new java.awt.geom.Arc2D.Double(cx + 4, cy - 10, 14, 20, -60, 120, java.awt.geom.Arc2D.OPEN));
        }
    }

    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int top = titleBottom(w, h) + 6;
        int gap = Math.max(7, h / 70);
        int bw = (int) Math.min(w * 0.52, 350);
        int n = Math.max(1, buttons.length);
        int bh = (int) Math.min(bw * 0.17, (h * 0.84 - top - gap * n) / (double) n);
        int y = top;
        for (JButton b : buttons) {
            b.setBounds((w - bw) / 2, y, bw, bh);
            y += bh + gap;
        }
    }

    private double now() {
        return fixedTime >= 0 ? fixedTime : (System.nanoTime() - startNanos) / 1e9;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            CartoonPainter.enableQuality(g);
            int w = getWidth();
            int h = getHeight();
            double t = now();
            scene.paint(g, w, h, t);
            drawTitle(g, w, h, t);
            drawSpeaker(g, w);
            g.setFont(Fonts.display(15));
            g.setColor(new Color(0xCDB4B9));
            String sub = mapName == null ? "IF2010 K02-I" : "Map: " + mapName + "   |   IF2010 K02-I";
            g.drawString(sub, (w - g.getFontMetrics().stringWidth(sub)) / 2, h - 12);
        } finally {
            g.dispose();
        }
    }

    private void drawTitle(Graphics2D g, int w, int h, double t) {
        int lw = Math.max(280, Math.min(520, (int) (w * 0.78)));
        int lh = LogoPainter.heightFor(lw);
        int ly = Math.max(4, (int) (h * 0.015));
        logo.paint(g, (w - lw) / 2, ly, lw, LogoPainter.STYLE, t);
    }

    /** Batas bawah judul + tagline (piksel), untuk menata tombol. */
    private int titleBottom(int w, int h) {
        int lw = Math.max(280, Math.min(520, (int) (w * 0.78)));
        return Math.max(4, (int) (h * 0.015)) + LogoPainter.heightFor(lw) + 14;
    }
}
