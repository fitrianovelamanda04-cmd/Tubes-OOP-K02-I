package bomberman.gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Layar Pilih Map: daftar map bawaan + map buatan (config/custom) di kiri, preview dan status
 * validasi di kanan. Map yang valid langsung menjadi map aktif; tombol main memulai game dengan map itu.
 */
final class MapSelectPanel extends JPanel {
    private final Consumer<MapLibrary.Entry> onSelect;
    private final Body body = new Body();
    private final List<JButton> playButtons = new ArrayList<>();
    private final JButton editButton;
    private List<MapLibrary.Entry> entries = List.of();
    private int selected;
    private int scroll;
    private String activePath = MapLibrary.DEFAULT_MAP;

    /**
     * @param onSelect dipanggil saat map valid dipilih (map aktif berubah)
     * @param onEdit dipanggil dengan map terpilih untuk dibuka di Map Maker; null = tombol disembunyikan
     */
    MapSelectPanel(Consumer<MapLibrary.Entry> onSelect, Runnable playSingle, Runnable playCoop,
                   Consumer<MapLibrary.Entry> onEdit, Runnable onNewMap, Runnable onBack) {
        this.onSelect = onSelect;
        setLayout(new BorderLayout());
        setOpaque(true);
        setBackground(UiKit.BG);
        UiKit.StonePanel card = new UiKit.StonePanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(30, 36, 22, 36));
        card.add(UiKit.label("PILIH MAP", Font.BOLD, 36, UiKit.ACCENT));
        card.add(Box.createRigidArea(new Dimension(0, 10)));
        card.add(body);
        card.add(Box.createRigidArea(new Dimension(0, 12)));

        JButton single = UiKit.button("Single Player", UiKit.Icon.PLAY, playSingle);
        JButton coop = UiKit.button("Co-op (2 Player)", UiKit.Icon.PLAY, playCoop);
        playButtons.add(single);
        playButtons.add(coop);
        card.add(row(single, coop));
        editButton = onEdit == null ? null
                : UiKit.button("Edit Map", UiKit.Icon.PENCIL, () -> {
                    if (!entries.isEmpty()) {
                        onEdit.accept(entries.get(selected));
                    }
                });
        List<JButton> second = new ArrayList<>();
        if (editButton != null) {
            second.add(editButton);
        }
        if (onNewMap != null) {
            second.add(UiKit.button("Map Baru", UiKit.Icon.PENCIL, onNewMap));
        }
        second.add(UiKit.button("Kembali", onBack));
        card.add(row(second.toArray(new JButton[0])));

        JPanel center = new JPanel(new java.awt.GridBagLayout());
        center.setOpaque(false);
        center.add(card);
        add(center, BorderLayout.CENTER);
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentShown(java.awt.event.ComponentEvent e) {
                refresh();
                card.showPop();
            }
        });
        refresh();
    }

    private static JPanel row(JButton... buttons) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 2));
        p.setOpaque(false);
        for (JButton b : buttons) {
            b.setPreferredSize(new Dimension(210, 52));
            p.add(b);
        }
        p.setMaximumSize(new Dimension(700, 58));
        return p;
    }

    /** Membaca ulang daftar map (misalnya setelah Map Maker menyimpan map baru). */
    void refresh() {
        entries = MapLibrary.list();
        selected = 0;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).path().equals(activePath)) {
                selected = i;
            }
        }
        if (!entries.get(selected).valid()) {
            // map aktif rusak atau terhapus: kembali ke bawaan
            selected = 0;
            choose(0);
        }
        updateButtons();
        body.repaint();
    }

    /** Menandai map aktif dari luar (misalnya setelah Map Maker menyimpan map). */
    void setActivePath(String path) {
        activePath = path;
    }

    private void choose(int index) {
        if (index < 0 || index >= entries.size()) {
            return;
        }
        selected = index;
        MapLibrary.Entry e = entries.get(index);
        if (e.valid()) {
            activePath = e.path();
            onSelect.accept(e);
        }
        updateButtons();
        body.repaint();
    }

    private void updateButtons() {
        boolean ok = !entries.isEmpty() && entries.get(selected).valid();
        for (JButton b : playButtons) {
            b.setEnabled(ok);
        }
        if (editButton != null) {
            editButton.setEnabled(!entries.isEmpty() && entries.get(selected).lines() != null);
        }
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

    /** Daftar map (kiri) + preview dan keterangan (kanan), digambar sendiri. */
    private final class Body extends JComponent {
        private static final int LIST_W = 230;
        private static final int ROW_H = 38;
        private static final int CELL = 24;
        private static final int GAP = 20;
        private static final int H = 10 * CELL + 74;

        Body() {
            Dimension d = new Dimension(LIST_W + GAP + 14 * CELL, H);
            setPreferredSize(d);
            setMaximumSize(d);
            setAlignmentX(0.5f);
            MouseAdapter mouse = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    if (e.getX() < LIST_W) {
                        int i = (e.getY() + scroll) / ROW_H;
                        if (i < entries.size()) {
                            Sfx.play(Sfx.Id.CLICK);
                            choose(i);
                        }
                    }
                }

                @Override public void mouseWheelMoved(MouseWheelEvent e) {
                    int max = Math.max(0, entries.size() * ROW_H - H);
                    scroll = Math.max(0, Math.min(max, scroll + e.getWheelRotation() * ROW_H));
                    repaint();
                }
            };
            addMouseListener(mouse);
            addMouseWheelListener(mouse);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            CartoonPainter.enableQuality(g);
            paintList(g);
            paintPreview(g, LIST_W + GAP);
            g.dispose();
        }

        private void paintList(Graphics2D g) {
            RoundRectangle2D box = new RoundRectangle2D.Double(1, 1, LIST_W - 2, H - 2, 16, 16);
            g.setColor(new Color(0x24181B));
            g.fill(box);
            Graphics2D c = (Graphics2D) g.create();
            c.clip(box);
            c.setFont(Fonts.display(15));
            FontMetrics fm = c.getFontMetrics();
            for (int i = 0; i < entries.size(); i++) {
                MapLibrary.Entry e = entries.get(i);
                int y = i * ROW_H - scroll;
                if (y + ROW_H < 0 || y > H) {
                    continue;
                }
                boolean sel = i == selected;
                if (sel) {
                    c.setPaint(new GradientPaint(0, y, new Color(0xFF8A1F), 0, y + ROW_H, new Color(0xC2410C)));
                    c.fill(new RoundRectangle2D.Double(5, y + 4, LIST_W - 10, ROW_H - 6, 12, 12));
                }
                // titik status: hijau = valid, merah = belum valid
                c.setColor(e.valid() ? new Color(0x3FBF5A) : new Color(0xFF5A4A));
                c.fillOval(14, y + ROW_H / 2 - 4, 9, 9);
                c.setColor(UiKit.BG);
                c.drawOval(14, y + ROW_H / 2 - 4, 9, 9);
                String name = e.name();
                while (fm.stringWidth(name) > LIST_W - 70 && name.length() > 4) {
                    name = name.substring(0, name.length() - 4) + "...";
                }
                c.setColor(sel ? Color.WHITE : UiKit.TEXT);
                c.drawString(name, 32, y + ROW_H / 2 + fm.getAscent() / 2 - 1);
                if (e.path().equals(activePath)) {
                    c.setColor(sel ? new Color(0xFFF1B8) : UiKit.ACCENT);
                    c.drawString("✓", LIST_W - 28, y + ROW_H / 2 + fm.getAscent() / 2 - 1);
                }
            }
            c.dispose();
            g.setColor(new Color(0x1B1215));
            g.setStroke(new BasicStroke(2.4f));
            g.draw(box);
        }

        private void paintPreview(Graphics2D g, int x) {
            if (entries.isEmpty()) {
                return;
            }
            MapLibrary.Entry e = entries.get(selected);
            int gw = 14 * CELL;
            if (e.lines() != null) {
                MapThumb.paint(g, e.lines(), x, 0, CELL);
            } else {
                g.setColor(new Color(0x24181B));
                g.fillRoundRect(x, 0, gw, 10 * CELL, 14, 14);
                g.setFont(Fonts.display(15));
                g.setColor(new Color(0xCDB4B9));
                g.drawString("File map tidak bisa dibaca", x + 70, 10 * CELL / 2);
            }
            int ty = 10 * CELL + 22;
            g.setFont(Fonts.display(15));
            if (e.valid()) {
                g.setColor(new Color(0x7CE38B));
                g.drawString(e.path().equals(activePath) ? "Map aktif ✓  siap dimainkan" : "Map valid", x, ty);
                g.setColor(new Color(0xCDB4B9));
                g.setFont(Fonts.display(13));
                g.drawString(counts(e.lines()), x, ty + 22);
            } else {
                g.setColor(new Color(0xFF8A7A));
                g.drawString("Map belum valid:", x, ty);
                g.setFont(Fonts.display(12));
                g.setColor(new Color(0xFFD6CF));
                List<String> wrapped = wrap(g.getFontMetrics(), e.error().replace('\n', ' '), gw, 3);
                for (int i = 0; i < wrapped.size(); i++) {
                    g.drawString(wrapped.get(i), x, ty + 18 + i * 15);
                }
            }
        }

        /** Memecah teks per kata menjadi paling banyak maxLines baris; sisanya diganti "...". */
        private List<String> wrap(FontMetrics fm, String text, int width, int maxLines) {
            List<String> out = new ArrayList<>();
            StringBuilder line = new StringBuilder();
            for (String word : text.split(" ")) {
                String next = line.length() == 0 ? word : line + " " + word;
                if (fm.stringWidth(next) <= width || line.length() == 0) {
                    line = new StringBuilder(next);
                } else {
                    out.add(line.toString());
                    line = new StringBuilder(word);
                }
            }
            if (line.length() > 0) {
                out.add(line.toString());
            }
            if (out.size() > maxLines) {
                out = new ArrayList<>(out.subList(0, maxLines));
                String last = out.get(maxLines - 1);
                while (fm.stringWidth(last + "...") > width && last.length() > 4) {
                    last = last.substring(0, last.length() - 1);
                }
                out.set(maxLines - 1, last + "...");
            }
            return out;
        }

        private String counts(List<String> lines) {
            int patrol = 0;
            int chase = 0;
            int boss = 0;
            int lava = 0;
            for (String row : lines) {
                for (char ch : row.toCharArray()) {
                    switch (ch) {
                        case 'E' -> patrol++;
                        case 'C' -> chase++;
                        case 'B' -> boss++;
                        case 'H' -> lava++;
                        default -> { }
                    }
                }
            }
            return "Patrol " + patrol + "  •  Chase " + chase + "  •  Boss " + boss + "  •  Lava " + lava;
        }
    }
}
