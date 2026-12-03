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
 * Menu utama (F09.1): Start Game, How to Play, Exit. Latarnya adegan animasi (MenuScene):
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

    MenuPanel(Runnable onStart, Runnable onHowToPlay, Runnable onExit) {
        setBackground(UiKit.BG);
        setLayout(null);
        setPreferredSize(new Dimension(672, 568));
        buttons = new JButton[] {
            UiKit.button("Start Game", onStart),
            UiKit.button("How to Play", onHowToPlay),
            UiKit.button("Exit", onExit),
        };
        for (JButton b : buttons) {
            add(b);
        }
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

    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int top = titleBottom(w, h) + 6;
        int gap = Math.max(7, h / 70);
        int bw = (int) Math.min(w * 0.52, 350);
        int bh = (int) Math.min(bw * 0.17, (h * 0.84 - top - gap * 3) / 3.0);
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
            g.setFont(Fonts.display(15));
            g.setColor(new Color(0xCDB4B9));
            String sub = "IF2010 K02-I";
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
