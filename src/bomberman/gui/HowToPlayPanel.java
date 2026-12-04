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
        "Jalan ke arah bom untuk menendangnya (jika petak berikutnya kosong).",
        "Co-op: dua pemain bekerja sama di satu keyboard; kalah jika keduanya habis nyawa.",
    };
    /** Kontrol per pemain: {aksi, tombol P1, tombol P2}. */
    private static final String[][] PLAYER_KEYS = {
        {"Bergerak", "W A S D", "Panah"},
        {"Pasang bom", "Space / B", "Enter"},
        {"Pilih bom", "1 / 2 / 3", "7 / 8 / 9"},
        {"Ledakkan Remote", "R", "O"},
    };
    private static final String[][] KEYS = {
        {"P / Esc", "Pause"},
        {"Enter", "Main lagi (mode 1 pemain)"},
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
        card.add(new KeyRow("", "P1", "P2", true));
        for (String[] k : PLAYER_KEYS) {
            card.add(new KeyRow(k[0], k[1], k[2], false));
            card.add(Box.createRigidArea(new Dimension(0, 5)));
        }
        card.add(note("Mode 1 pemain: tombol Panah juga menggerakkan P1.", 13));
        card.add(Box.createRigidArea(new Dimension(0, 8)));
        for (String[] k : KEYS) {
            card.add(new KeyRow(k[0], k[1]));
            card.add(Box.createRigidArea(new Dimension(0, 5)));
        }
        card.add(Box.createRigidArea(new Dimension(0, 10)));
        card.add(note("Musik menu: \"Wanderer at Night\" oleh Zambolino (freetouse.com/music)", 12));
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

    /** Catatan kecil; diberi ruang tambahan supaya ujung teks tidak terpotong "...". */
    private static javax.swing.JLabel note(String text, int size) {
        javax.swing.JLabel l = UiKit.label(text, Font.PLAIN, size, new Color(0xCDB4B9));
        Dimension d = l.getPreferredSize();
        Dimension wide = new Dimension((int) (d.width * 1.2) + 10, d.height);
        l.setPreferredSize(wide);
        l.setMaximumSize(wide);
        return l;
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
            setPreferredSize(new Dimension(620, 26));
            setMaximumSize(new Dimension(620, 26));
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

        // baris kontrol per pemain: {aksi, tombol P1, tombol P2}; header = judul kolom
        private final String keyTwo;
        private final boolean header;

        KeyRow(String key, String desc) {
            this(desc, key, null, false);
        }

        KeyRow(String action, String keyOne, String keyTwo, boolean header) {
            this.key = keyOne;
            this.desc = action;
            this.keyTwo = keyTwo;
            this.header = header;
            setOpaque(false);
            setPreferredSize(new Dimension(620, 30));
            setMaximumSize(new Dimension(620, 30));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            CartoonPainter.enableQuality(g);
            g.setFont(Fonts.display(15));
            FontMetrics fm = g.getFontMetrics();
            if (keyTwo == null) {
                int kw = 150;
                keyCap(g, fm, key, 2, kw);
                g.setColor(new Color(0xFFE6B0));
                g.drawString(desc, kw + 18, 20);
            } else {
                int kw = 130;
                int x1 = 190;
                int x2 = x1 + kw + 20;
                if (header) {
                    g.setColor(new Color(0xFF9F1C));
                    g.drawString(key, x1 + (kw - fm.stringWidth(key)) / 2, 20);
                    g.setColor(new Color(0x4CC3FF));
                    g.drawString(keyTwo, x2 + (kw - fm.stringWidth(keyTwo)) / 2, 20);
                } else {
                    g.setColor(new Color(0xFFE6B0));
                    g.drawString(desc, 4, 20);
                    keyCap(g, fm, key, x1, kw);
                    keyCap(g, fm, keyTwo, x2, kw);
                }
            }
            g.dispose();
        }

        private static void keyCap(Graphics2D g, FontMetrics fm, String text, int x, int kw) {
            RoundRectangle2D cap = new RoundRectangle2D.Double(x, 2, kw, 25, 10, 10);
            g.setColor(new Color(0x2B1D1F));
            g.fill(new RoundRectangle2D.Double(x, 5, kw, 25, 10, 10));
            g.setPaint(new GradientPaint(0, 2, new Color(0xF2E9D8), 0, 27, new Color(0xB9AD98)));
            g.fill(cap);
            g.setColor(new Color(0x1B1215));
            g.setStroke(new java.awt.BasicStroke(2.4f));
            g.draw(cap);
            g.drawString(text, x + (kw - fm.stringWidth(text)) / 2, 20);
        }
    }
}
