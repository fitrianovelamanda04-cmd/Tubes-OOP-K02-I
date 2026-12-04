package bomberman.gui;

import bomberman.model.map.InvalidMapException;
import bomberman.model.map.MapEditor;
import bomberman.model.map.MapException;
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
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/**
 * Map Maker versi GUI (B03). Klik/seret di grid untuk menggambar simbol yang dipilih di palet,
 * klik kanan untuk menghapus (lantai). Semua aturan dan penyimpanan memakai MapEditor yang sama
 * dengan Map Maker terminal, jadi map yang tersimpan dijamin valid dan bisa dipilih di Pilih Map.
 */
final class MapMakerPanel extends JPanel {
    private static final char[] PALETTE = {'#', 'D', 'R', '.', 'H', 'P', 'E', 'C', 'B', 'X'};
    private static final String[] PALETTE_NAMES = {
        "Tembok", "Blok hancur", "Blok kuat", "Lantai", "Lava",
        "Player", "Musuh patrol", "Musuh chase", "Boss", "Pintu keluar",
    };

    private final MapEditor editor = MapLibrary.newEditor();
    private final Consumer<Path> onSaved;
    private final Grid grid = new Grid();
    private final Status status = new Status();
    private final JTextField nameField = new JTextField();
    private char brush = '#';
    private List<String> errors = List.of();
    private String message;
    private boolean messageBad;
    /** Nama file yang sedang diedit; menyimpan dengan nama lain yang sudah ada perlu konfirmasi. */
    private String loadedName;
    private String pendingOverwrite;

    MapMakerPanel(Consumer<Path> onSaved, Runnable onBack) {
        this.onSaved = onSaved;
        setLayout(new BorderLayout());
        setOpaque(true);
        setBackground(UiKit.BG);
        UiKit.StonePanel card = new UiKit.StonePanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(28, 34, 20, 34));
        card.add(UiKit.label("MAP MAKER", Font.BOLD, 34, UiKit.ACCENT));
        card.add(Box.createRigidArea(new Dimension(0, 8)));
        card.add(grid);
        card.add(Box.createRigidArea(new Dimension(0, 6)));
        card.add(status);
        card.add(Box.createRigidArea(new Dimension(0, 6)));

        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        row.setOpaque(false);
        JLabel nameLabel = new JLabel("Nama:");
        nameLabel.setFont(Fonts.display(16));
        nameLabel.setForeground(UiKit.TEXT);
        row.add(nameLabel);
        nameField.setFont(Fonts.display(16));
        nameField.setForeground(UiKit.TEXT);
        nameField.setBackground(new Color(0x24181B));
        nameField.setCaretColor(UiKit.ACCENT);
        nameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x1B1215), 2), new EmptyBorder(6, 8, 6, 8)));
        nameField.setPreferredSize(new Dimension(170, 40));
        nameField.addActionListener(e -> save());
        row.add(nameField);
        for (JButton b : new JButton[] {
            UiKit.button("Simpan", UiKit.Icon.RESUME, this::save),
            UiKit.button("Kosongkan", UiKit.Icon.RESTART, this::clearMap),
            UiKit.button("Kembali", onBack),
        }) {
            b.setPreferredSize(new Dimension(148, 48));
            row.add(b);
        }
        row.setMaximumSize(new Dimension(720, 56));
        card.add(row);

        JPanel center = new JPanel(new java.awt.GridBagLayout());
        center.setOpaque(false);
        center.add(card);
        add(center, BorderLayout.CENTER);
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentShown(java.awt.event.ComponentEvent e) { card.showPop(); }
        });
        revalidateMap();
    }

    /** Mulai map baru: tembok di pinggir, lantai di dalam. */
    void openNew() {
        editor.clear();
        loadedName = null;
        nameField.setText("");
        say("Map baru. Pilih simbol di palet, lalu klik atau seret di grid.", false);
        revalidateMap();
    }

    /** Membuka map yang sudah ada. Map bawaan dibuka sebagai salinan supaya filenya tidak tertimpa. */
    void openFrom(MapLibrary.Entry entry) {
        try {
            editor.load(Path.of(entry.path()));
        } catch (MapException e) {
            editor.clear();
            say("Gagal membuka map: " + e.getMessage(), true);
            revalidateMap();
            return;
        }
        if (entry.builtIn()) {
            loadedName = null;
            nameField.setText(suggestCopyName("red-mountain"));
            say("Map bawaan dibuka sebagai salinan. Simpan dengan nama baru.", false);
        } else {
            loadedName = entry.name();
            nameField.setText(entry.name());
            say(null, false);
        }
        revalidateMap();
    }

    private static String suggestCopyName(String base) {
        for (int i = 2; ; i++) {
            String name = base + "-" + i;
            if (!Files.exists(MapLibrary.pathFor(name))) {
                return name;
            }
        }
    }

    private void clearMap() {
        editor.clear();
        say("Grid dikosongkan.", false);
        revalidateMap();
    }

    private void placeSymbol(int r, int c, char symbol) {
        if (editor.get(r, c) == symbol) {
            return;
        }
        try {
            editor.set(r, c, symbol);
        } catch (MapException e) {
            say(e.getMessage(), true);
            return;
        }
        pendingOverwrite = null;
        revalidateMap();
    }

    /** Validasi ulang dengan aturan game setiap kali grid berubah. */
    private void revalidateMap() {
        try {
            editor.validate();
            errors = List.of();
        } catch (InvalidMapException e) {
            errors = e.errors();
        } catch (MapException e) {
            errors = List.of(e.getMessage());
        }
        grid.repaint();
        status.repaint();
    }

    private void save() {
        String name = nameField.getText().trim();
        if (!MapLibrary.validName(name)) {
            say("Isi nama map dulu (huruf, angka, - dan _ saja).", true);
            return;
        }
        if (!errors.isEmpty()) {
            say("Map belum valid, perbaiki dulu sesuai daftar di atas.", true);
            return;
        }
        Path path = MapLibrary.pathFor(name);
        if (Files.exists(path) && !name.equals(loadedName) && !name.equals(pendingOverwrite)) {
            pendingOverwrite = name;
            say("Nama \"" + name + "\" sudah dipakai. Tekan Simpan sekali lagi untuk menimpa.", true);
            return;
        }
        try {
            editor.save(path);
        } catch (MapException e) {
            say("Gagal menyimpan: " + e.getMessage(), true);
            return;
        }
        loadedName = name;
        pendingOverwrite = null;
        Sfx.play(Sfx.Id.PICKUP);
        say("Map disimpan di " + path.toString().replace('\\', '/'), false);
        onSaved.accept(path);
    }

    private void say(String text, boolean bad) {
        message = text;
        messageBad = bad;
        status.repaint();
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

    /** Grid map (kiri) dan palet simbol (kanan). */
    private final class Grid extends JComponent {
        private static final int CELL = 32;
        private static final int GAP = 16;
        private static final int PALETTE_W = 168;
        private int hoverR = -1;
        private int hoverC = -1;

        Grid() {
            Dimension d = new Dimension(editor.cols() * CELL + GAP + PALETTE_W, editor.rows() * CELL);
            setPreferredSize(d);
            setMaximumSize(d);
            setAlignmentX(0.5f);
            MouseAdapter mouse = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    int gridW = editor.cols() * CELL;
                    if (e.getX() >= gridW + GAP) {
                        int i = e.getY() / CELL;
                        if (i >= 0 && i < PALETTE.length) {
                            Sfx.play(Sfx.Id.CLICK);
                            brush = PALETTE[i];
                            repaint();
                        }
                        return;
                    }
                    paintAt(e);
                }

                @Override public void mouseDragged(MouseEvent e) {
                    hover(e);
                    paintAt(e);
                }

                @Override public void mouseMoved(MouseEvent e) {
                    hover(e);
                }

                @Override public void mouseExited(MouseEvent e) {
                    hoverR = -1;
                    repaint();
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        private void hover(MouseEvent e) {
            int r = e.getY() / CELL;
            int c = e.getX() / CELL;
            boolean inside = e.getX() < editor.cols() * CELL && r >= 0 && r < editor.rows() && c >= 0;
            hoverR = inside ? r : -1;
            hoverC = c;
            repaint();
        }

        private void paintAt(MouseEvent e) {
            int r = e.getY() / CELL;
            int c = e.getX() / CELL;
            if (e.getX() < 0 || e.getY() < 0 || r >= editor.rows() || c >= editor.cols()) {
                return;
            }
            // klik kanan = hapus (lantai)
            placeSymbol(r, c, javax.swing.SwingUtilities.isRightMouseButton(e) ? '.' : brush);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            CartoonPainter.enableQuality(g);
            MapThumb.paint(g, editor.lines(), 0, 0, CELL);
            // garis bantu grid tipis
            g.setColor(new Color(255, 255, 255, 18));
            g.setStroke(new BasicStroke(1f));
            for (int c = 1; c < editor.cols(); c++) {
                g.drawLine(c * CELL, 0, c * CELL, editor.rows() * CELL);
            }
            for (int r = 1; r < editor.rows(); r++) {
                g.drawLine(0, r * CELL, editor.cols() * CELL, r * CELL);
            }
            if (hoverR >= 0) {
                g.setColor(new Color(255, 214, 10, 200));
                g.setStroke(new BasicStroke(2.6f));
                g.draw(new RoundRectangle2D.Double(hoverC * CELL + 1, hoverR * CELL + 1, CELL - 2, CELL - 2, 8, 8));
            }
            paintPalette(g, editor.cols() * CELL + GAP);
            g.dispose();
        }

        private void paintPalette(Graphics2D g, int x) {
            g.setFont(Fonts.display(14));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < PALETTE.length; i++) {
                int y = i * CELL;
                boolean sel = PALETTE[i] == brush;
                RoundRectangle2D slot = new RoundRectangle2D.Double(x, y + 2, PALETTE_W, CELL - 4, 12, 12);
                if (sel) {
                    g.setPaint(new GradientPaint(0, y, new Color(0xFF8A1F), 0, y + CELL, new Color(0xC2410C)));
                } else {
                    g.setColor(new Color(0x24181B));
                }
                g.fill(slot);
                MapThumb.paintCell(g, PALETTE[i], x + 4, y + 4, CELL - 8, true);
                g.setColor(new Color(0x1B1215));
                g.setStroke(new BasicStroke(1.6f));
                g.draw(new Rectangle2D.Double(x + 4, y + 4, CELL - 8, CELL - 8));
                g.setColor(sel ? Color.WHITE : UiKit.TEXT);
                g.drawString(PALETTE_NAMES[i], x + CELL + 6, y + CELL / 2 + fm.getAscent() / 2 - 1);
                g.setColor(sel ? new Color(0xFFF1B8) : new Color(0x8A7A7E));
                String sym = String.valueOf(PALETTE[i]);
                g.drawString(sym, x + PALETTE_W - 10 - fm.stringWidth(sym), y + CELL / 2 + fm.getAscent() / 2 - 1);
            }
        }
    }

    /** Ringkasan syarat map (hijau/merah), daftar masalah, dan pesan terakhir. */
    private final class Status extends JComponent {
        private static final int W = 14 * Grid.CELL + Grid.GAP + Grid.PALETTE_W;
        private static final int H = 74;

        Status() {
            Dimension d = new Dimension(W, H);
            setPreferredSize(d);
            setMaximumSize(d);
            setAlignmentX(0.5f);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            CartoonPainter.enableQuality(g);
            g.setColor(new Color(0x24181B));
            g.fill(new RoundRectangle2D.Double(0, 0, W, H, 14, 14));
            int[] n = counts();
            g.setFont(Fonts.display(14));
            int x = 12;
            x = chip(g, x, 20, "Player " + n[0] + "/1", n[0] == 1);
            x = chip(g, x, 20, "Musuh E+C " + n[1] + "/5", n[1] == 5);
            x = chip(g, x, 20, "Boss " + n[2] + "/1", n[2] == 1);
            x = chip(g, x, 20, "Pintu " + n[3] + "/1", n[3] == 1);
            chip(g, x, 20, "Blok # dan D", n[4] > 0 && n[5] > 0);
            g.setFont(Fonts.display(13));
            FontMetrics fm = g.getFontMetrics();
            String line1;
            Color c1;
            if (errors.isEmpty()) {
                line1 = "✓ Map valid dan bisa disimpan.";
                c1 = new Color(0x7CE38B);
            } else {
                line1 = errors.get(0) + (errors.size() > 1 ? "  (+" + (errors.size() - 1) + " masalah lain)" : "");
                c1 = new Color(0xFF8A7A);
            }
            g.setColor(c1);
            g.drawString(fit(fm, line1, W - 24), 12, 45);
            if (message != null) {
                g.setColor(messageBad ? new Color(0xFFB4A8) : new Color(0xFFE6B0));
                g.drawString(fit(fm, message, W - 24), 12, 64);
            } else {
                g.setColor(new Color(0x8A7A7E));
                g.drawString("Klik/seret = gambar  •  klik kanan = hapus  •  Enter di kolom nama = simpan", 12, 64);
            }
            g.dispose();
        }

        private int chip(Graphics2D g, int x, int baseline, String text, boolean ok) {
            FontMetrics fm = g.getFontMetrics();
            int w = fm.stringWidth(text) + 26;
            g.setColor(ok ? new Color(0x1F5130) : new Color(0x5A1E1A));
            g.fill(new RoundRectangle2D.Double(x, baseline - 15, w, 21, 10, 10));
            g.setColor(ok ? new Color(0x7CE38B) : new Color(0xFF8A7A));
            g.fillOval(x + 7, baseline - 8, 8, 8);
            g.setColor(UiKit.TEXT);
            g.drawString(text, x + 19, baseline);
            return x + w + 8;
        }

        private String fit(FontMetrics fm, String s, int width) {
            String t = s;
            while (fm.stringWidth(t) > width && t.length() > 4) {
                t = t.substring(0, t.length() - 4) + "...";
            }
            return t;
        }

        /** {player, musuh E+C, boss, pintu, tembok #, blok D}. */
        private int[] counts() {
            int[] n = new int[6];
            for (String row : editor.lines()) {
                for (char ch : row.toCharArray()) {
                    switch (ch) {
                        case 'P' -> n[0]++;
                        case 'E', 'C' -> n[1]++;
                        case 'B' -> n[2]++;
                        case 'X' -> n[3]++;
                        case '#' -> n[4]++;
                        case 'D' -> n[5]++;
                        default -> { }
                    }
                }
            }
            return n;
        }
    }
}
