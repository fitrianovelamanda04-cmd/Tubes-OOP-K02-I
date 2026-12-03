package bomberman.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Petunjuk permainan dan daftar kontrol (F09.1.2). Isinya sama dengan versi terminal. */
final class HowToPlayPanel extends JPanel {
    private static final String[] GOALS = {
        "Kalahkan semua enemy dan boss, lalu capai pintu keluar (lingkaran biru).",
        "Hindari ledakan, lava, dan serangan boss.",
        "Waktu habis atau nyawa habis = kalah.",
    };
    private static final String[][] KEYS = {
        {"W A S D / Panah", "Bergerak"},
        {"Space / B", "Pasang bom"},
        {"1 / 2 / 3", "Pilih bom Normal / Pumped / Remote"},
        {"R", "Ledakkan Remote Bomb"},
        {"P / Esc", "Pause"},
        {"Enter", "Main lagi setelah menang atau kalah"},
        {"M", "Musik menu nyala / mati"},
    };

    HowToPlayPanel(Runnable onBack) {
        setLayout(new BorderLayout());
        setOpaque(true);
        setBackground(UiKit.BG);
        UiKit.StonePanel card = new UiKit.StonePanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(34, 40, 24, 40));
        card.add(UiKit.label("HOW TO PLAY", Font.BOLD, 38, UiKit.ACCENT));
        card.add(Box.createRigidArea(new Dimension(0, 12)));
        for (String s : GOALS) {
            card.add(new Goal(s));
            card.add(Box.createRigidArea(new Dimension(0, 6)));
        }
        card.add(Box.createRigidArea(new Dimension(0, 8)));
        for (String[] k : KEYS) {
            card.add(new KeyRow(k[0], k[1]));
            card.add(Box.createRigidArea(new Dimension(0, 5)));
        }
        card.add(Box.createRigidArea(new Dimension(0, 10)));
        card.add(UiKit.label("Musik menu: \"Wanderer at Night\" oleh Zambolino (freetouse.com/music)", Font.PLAIN, 12, new Color(0xCDB4B9)));
        card.add(Box.createRigidArea(new Dimension(0, 10)));
        card.add(UiKit.button("Kembali", onBack));
        JPanel center = new JPanel(new java.awt.GridBagLayout());
        center.setOpaque(false);
        center.add(card);
        add(center, BorderLayout.CENTER);
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentShown(java.awt.event.ComponentEvent e) { card.showPop(); }
        });
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setPaint(new GradientPaint(0, 0, new Color(0x2A1418), 0, getHeight(), new Color(0x5A2218)));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setPaint(new RadialGradientPaint(new Point2D.Double(getWidth() / 2.0, getHeight() * 1.05), getWidth() * 0.7f,
                new float[] {0f, 1f}, new Color[] {new Color(255, 110, 30, 120), new Color(255, 110, 30, 0)}));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
    }

    /** Satu baris tujuan permainan, dengan titik penanda kuning. */
    private static final class Goal extends JPanel {
        private final String text;

        Goal(String text) {
            this.text = text;
            setOpaque(false);
            setFont(Fonts.display(15));
            setPreferredSize(new Dimension(520, 26));
            setMaximumSize(new Dimension(520, 26));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            CartoonPainter.enableQuality(g);
            g.setColor(UiKit.ACCENT);
            g.fillOval(2, 8, 10, 10);
            g.setColor(new Color(0x1B1215));
            g.drawOval(2, 8, 10, 10);
            g.setFont(getFont());
            g.setColor(UiKit.TEXT);
            g.drawString(text, 22, 19);
            g.dispose();
        }
    }

    /** Satu baris kontrol: kunci bergaya tombol batu di kiri, penjelasan di kanan. */
    private static final class KeyRow extends JPanel {
        private final String key;
        private final String desc;

        KeyRow(String key, String desc) {
            this.key = key;
            this.desc = desc;
            setOpaque(false);
            setPreferredSize(new Dimension(520, 30));
            setMaximumSize(new Dimension(520, 30));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            CartoonPainter.enableQuality(g);
            g.setFont(Fonts.display(15));
            FontMetrics fm = g.getFontMetrics();
            int kw = 150;
            RoundRectangle2D cap = new RoundRectangle2D.Double(2, 2, kw, 25, 10, 10);
            g.setColor(new Color(0x2B1D1F));
            g.fill(new RoundRectangle2D.Double(2, 5, kw, 25, 10, 10));
            g.setPaint(new GradientPaint(0, 2, new Color(0xF2E9D8), 0, 27, new Color(0xB9AD98)));
            g.fill(cap);
            g.setColor(new Color(0x1B1215));
            g.setStroke(new java.awt.BasicStroke(2.4f));
            g.draw(cap);
            g.drawString(key, 2 + (kw - fm.stringWidth(key)) / 2, 20);
            g.setColor(new Color(0xFFE6B0));
            g.drawString(desc, kw + 18, 20);
            g.dispose();
        }
    }
}
