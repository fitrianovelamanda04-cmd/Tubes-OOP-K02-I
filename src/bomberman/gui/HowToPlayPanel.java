package bomberman.gui;

import bomberman.model.Position;
import bomberman.model.environment.LavaTile;
import bomberman.model.map.GameMap;
import bomberman.model.map.MapException;
import bomberman.model.map.MapLoader;
import bomberman.model.map.Tile;
import bomberman.view.AnsiColor;
import bomberman.view.BossView;
import bomberman.view.HudInfo;
import bomberman.view.RenderSnapshot;
import bomberman.view.Sprite;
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
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;
import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * How to Play (F09.1.2) sebagai cerita bergambar dalam beberapa bab. Setiap bab punya ilustrasi animasi
 * yang digambar oleh ObliquePainter (painter yang sama dengan game) di peta mini, cerita singkat, dan kotak
 * "Cara main" berisi aturan dan tombol yang relevan. Semua angka diambil dari konstanta model:
 * waktu 180 detik, 3 nyawa (maks 5), fuse bom 3 / 4,5 detik, batas power-up, HP Hades 8, jendela rentan
 * 4 detik, siklus lava 3/1/1 detik, dan skor. Pindah bab dengan tombol, klik titik, atau panah kiri/kanan.
 */
final class HowToPlayPanel extends JPanel {
    private static final Color INK = new Color(0x1B1215);
    private static final Color SOFT = new Color(0xCDB4B9);
    private static final Color BODY = new Color(0xFFE6B0);
    private static final int W = 660;
    private static final int TILE = 46;
    private static final int STAGE_H = 3 * TILE + 40;
    private static final int PAGE_H = 500;

    /** Label kecil di atas petak ilustrasi. */
    private record Tag(int row, int col, String text) { }

    /** Satu bab cerita. maps: variasi peta (misalnya blok sebelum/sesudah hancur), dipilih mapAt. */
    private static final class Chapter {
        final String title;
        final String story;
        final List<String> howTo;
        final double loop;
        final List<GameMap> maps = new ArrayList<>();
        DoubleFunction<Integer> mapAt = t -> 0;
        DoubleFunction<List<Sprite>> spritesAt = t -> List.of();
        DoubleFunction<HudInfo> hudAt = t -> PLAIN_HUD;
        DoubleFunction<List<Tag>> tagsAt = t -> List.of();
        final ObliquePainter painter = new ObliquePainter(Theme.VOLCANO_25D);
        final MotionSmoother motion = new MotionSmoother();

        Chapter(String title, String story, List<String> howTo, double loop) {
            this.title = title;
            this.story = story;
            this.howTo = howTo;
            this.loop = loop;
        }
    }

    private static final HudInfo PLAIN_HUD = new HudInfo(3, 0, 180, "NORMAL", "", 0, 0, 0, 0);

    private final List<Chapter> chapters = new ArrayList<>();
    private final Dots dots = new Dots();
    private final PageView view = new PageView();
    private int current;
    private long shownAt = System.nanoTime();
    /** Untuk pengujian/tangkapan layar: bila >= 0, waktu animasi dibekukan pada detik ini. */
    double fixedTime = -1;

    HowToPlayPanel(Runnable onBack) {
        buildChapters();
        setLayout(new BorderLayout());
        setOpaque(true);
        setBackground(UiKit.BG);
        UiKit.StonePanel card = new UiKit.StonePanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(24, 28, 16, 28));
        card.add(UiKit.label("HOW TO PLAY", Font.BOLD, 32, UiKit.ACCENT));
        card.add(Box.createRigidArea(new Dimension(0, 4)));
        card.add(dots);
        card.add(Box.createRigidArea(new Dimension(0, 6)));
        card.add(view);
        card.add(Box.createRigidArea(new Dimension(0, 8)));

        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        row.setOpaque(false);
        JButton prev = UiKit.button("Sebelumnya", UiKit.Icon.BACK, () -> goTo(current - 1));
        JButton back = UiKit.button("Menu", UiKit.Icon.HOME, onBack);
        JButton next = UiKit.button("Berikutnya", UiKit.Icon.PLAY, () -> goTo(current + 1));
        for (JButton b : new JButton[] {prev, back, next}) {
            b.setPreferredSize(new Dimension(200, 50));
            row.add(b);
        }
        row.setMaximumSize(new Dimension(W + 40, 54));
        card.add(row);

        JPanel center = new JPanel(new java.awt.GridBagLayout());
        center.setOpaque(false);
        center.add(card);
        add(center, BorderLayout.CENTER);

        bind(KeyEvent.VK_LEFT, "prev", () -> goTo(current - 1));
        bind(KeyEvent.VK_RIGHT, "next", () -> goTo(current + 1));
        bind(KeyEvent.VK_ESCAPE, "back", onBack);
        setFocusable(true);

        // animasi hanya berjalan saat layar ini terlihat
        Timer timer = new Timer(33, e -> view.repaint());
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    timer.start();
                } else {
                    timer.stop();
                }
            }
        });
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentShown(java.awt.event.ComponentEvent e) {
                current = 0;
                shownAt = System.nanoTime();
                dots.repaint();
                card.showPop();
                requestFocusInWindow();
            }
        });
    }

    private void bind(int key, String name, Runnable action) {
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key, 0), name);
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key, 0), name);
        getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { action.run(); }
        });
    }

    /** Pindah ke bab i (dibatasi ke bab pertama/terakhir); animasi bab dimulai dari awal. */
    void goTo(int i) {
        int next = Math.max(0, Math.min(chapters.size() - 1, i));
        if (next != current) {
            Sfx.play(Sfx.Id.CLICK);
            current = next;
            shownAt = System.nanoTime();
        }
        dots.repaint();
        view.repaint();
    }

    int chapterCount() {
        return chapters.size();
    }

    // ===================== pembantu adegan =====================

    private static final TileFactoryHolder TILES = new TileFactoryHolder();

    /** Memuat peta mini dari baris teks dengan TileFactory game (# D R . H X). */
    private static final class TileFactoryHolder {
        GameMap parse(String... lines) {
            try {
                return new MapLoader(MapLibrary.factory()).parse("how-to-play", List.of(lines));
            } catch (MapException e) {
                throw new IllegalStateException("Peta ilustrasi tidak valid", e);
            }
        }
    }

    private static Sprite sp(char symbol, int row, int col) {
        int layer = switch (symbol) {
            case 'P', 'Q', '2', '@' -> Sprite.LAYER_PLAYER;
            case 'E', 'C', 'B' -> Sprite.LAYER_ENEMY;
            case 'o', 'u', 'm' -> Sprite.LAYER_BOMB;
            case '*', 'x' -> Sprite.LAYER_EXPLOSION;
            case '!' -> Sprite.LAYER_WARNING;
            default -> Sprite.LAYER_ITEM;
        };
        return new Sprite(new Position(row, col), symbol, AnsiColor.WHITE, layer);
    }

    /** Posisi dari daftar langkah {waktu, baris, kolom}: langkah terakhir yang sudah lewat. */
    private static int[] at(double t, double[][] steps) {
        double[] cur = steps[0];
        for (double[] s : steps) {
            if (t >= s[0]) {
                cur = s;
            }
        }
        return new int[] {(int) cur[1], (int) cur[2]};
    }

    private static boolean between(double t, double a, double b) {
        return t >= a && t < b;
    }

    /** Ledakan berbentuk plus dari (r, c) dengan jangkauan range; berhenti di tembok/blok. */
    private static void blast(List<Sprite> out, GameMap map, int r, int c, int range) {
        out.add(sp('*', r, c));
        int[][] dirs = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
        for (int[] d : dirs) {
            for (int i = 1; i <= range; i++) {
                Position p = new Position(r + d[0] * i, c + d[1] * i);
                if (!map.inBounds(p)) {
                    break;
                }
                Tile tile = map.getTile(p);
                if (tile instanceof bomberman.model.map.Block block && block.isActive()) {
                    out.add(sp('*', p.row(), p.col())); // blok yang terkena ikut tertutup ledakan
                    break;
                }
                out.add(sp('*', p.row(), p.col()));
            }
        }
    }

    // ===================== isi bab =====================

    private void buildChapters() {
        // ---------- Bab 1 ----------
        Chapter c1 = new Chapter("Lorong di Bawah Red Mountain",
                "Di bawah Red Mountain, Nangor Falls, ada lorong gua yang belum pernah dijelajahi. Deeper, "
                + "penjelajah berhelm tambang, turun membawa ransel penuh bom.",
                List.of(
                    "Gerak dengan [W] [A] [S] [D]. Di mode 1 pemain tombol [Panah] juga bisa.",
                    "Kamu punya 3 nyawa dan waktu 3 menit (lihat HUD di atas layar).",
                    "Misi: kalahkan semua musuh dan Hades, lalu masuk pintu keluar.",
                    "Butuh istirahat? Tekan [P] atau [Esc] untuk pause."),
                6.0);
        c1.maps.add(TILES.parse(
                "###########",
                "#.........X",
                "###D##D##.#"));
        c1.spritesAt = t -> {
            int[] p = at(t, new double[][] {{0, 1, 0}, {0.6, 1, 1}, {1.0, 1, 2}, {1.4, 1, 3}, {1.8, 1, 4},
                {2.2, 1, 5}, {2.6, 1, 6}, {3.0, 1, 7}, {3.4, 1, 8}, {3.8, 1, 9}});
            return List.of(sp('P', p[0], p[1]));
        };
        c1.tagsAt = t -> List.of(new Tag(1, 10, "Pintu keluar"));
        chapters.add(c1);

        // ---------- Bab 2 ----------
        Chapter c2 = new Chapter("Bom Pertama",
                "Jalan tertutup blok batu oranye. Deeper memasang bom, lalu cepat-cepat berlindung di balik tikungan. "
                + "BOOM! Jalannya terbuka.",
                List.of(
                    "Pasang bom dengan [Space] atau [B]. Bom meledak 3 detik kemudian.",
                    "Ledakan menyebar lurus ke atas, bawah, kiri, dan kanan.",
                    "Segera menjauh! Ledakan bommu sendiri juga mengurangi nyawamu.",
                    "Blok oranye hancur. Tembok tidak bisa dihancurkan."),
                6.2);
        c2.maps.add(TILES.parse("##.########", "#....D....#", "###########"));
        c2.maps.add(TILES.parse("##.########", "#.........#", "###########"));
        c2.mapAt = t -> t >= 3.9 ? 1 : 0;
        c2.spritesAt = t -> {
            List<Sprite> out = new ArrayList<>();
            if (between(t, 0.9, 3.9)) {
                out.add(sp('o', 1, 4));
            }
            if (between(t, 3.9, 4.5)) {
                blast(out, c2.maps.get(0), 1, 4, 1);
            }
            // pasang bom di (1,4), mundur, lalu berlindung di tikungan (0,2) yang tidak terkena ledakan
            int[] p = at(t, new double[][] {{0, 1, 1}, {0.3, 1, 2}, {0.6, 1, 3}, {0.85, 1, 4}, {1.2, 1, 3},
                {1.5, 1, 2}, {1.8, 0, 2}, {4.7, 1, 2}, {5.0, 1, 3}, {5.3, 1, 4}, {5.6, 1, 5}});
            out.add(sp('P', p[0], p[1]));
            return out;
        };
        c2.tagsAt = t -> between(t, 0.9, 3.9) ? List.of(new Tag(1, 4, String.format("%.0f", Math.ceil(3.9 - t))))
                : List.of();
        chapters.add(c2);

        // ---------- Bab 3 ----------
        Chapter c3 = new Chapter("Isi Ransel Deeper",
                "Di dalam ransel ada tiga jenis bom. Deeper memilih bom yang tepat untuk setiap rintangan, dan kalau "
                + "perlu, bom bisa ditendang!",
                List.of(
                    "[1] Normal: meledak 3 detik, jangkauan sesuai level Fire (1 sampai 5 petak).",
                    "[2] Pumped: meledak 4,5 detik, jangkauan +2 (maks 7), menghancurkan blok kuat berpaku, "
                        + "dan memberi 2 damage ke Hades.",
                    "[3] Remote: diam sampai kamu tekan [R]. Butuh item Remote Detonator.",
                    "Tendang bom: jalan ke arah bom, bom meluncur selama petak di depannya kosong."),
                6.0);
        c3.maps.add(TILES.parse(
                "###########",
                "#.......R.#",
                "###########"));
        c3.maps.add(TILES.parse(
                "###########",
                "#.........#",
                "###########"));
        c3.spritesAt = t -> {
            List<Sprite> out = new ArrayList<>();
            // tiga bom contoh di baris tengah, lalu Deeper menendang bom Normal ke kanan
            int bombCol = t < 2.4 ? 2 : Math.min(8, 2 + (int) ((t - 2.4) / 0.18));
            if (t < 2.4) {
                out.add(sp('o', 1, 2));
                out.add(sp('u', 1, 4));
                out.add(sp('m', 1, 6));
            } else {
                out.add(sp('o', 1, Math.min(9, bombCol)));
            }
            int[] p = at(t, new double[][] {{0, 1, 1}});
            if (t >= 2.1 && t < 2.4) {
                p = new int[] {1, 1};
            }
            out.add(sp('P', p[0], p[1]));
            return out;
        };
        c3.mapAt = t -> t < 2.4 ? 0 : 1;
        c3.tagsAt = t -> t < 2.4
                ? List.of(new Tag(1, 2, "1 Normal"), new Tag(1, 4, "2 Pumped"), new Tag(1, 6, "3 Remote"),
                        new Tag(1, 8, "Blok kuat"))
                : List.of(new Tag(1, 1, "Tendang!"));
        chapters.add(c3);

        // ---------- Bab 4 ----------
        Chapter c4 = new Chapter("Harta di Balik Batu",
                "Saat blok oranye hancur, kadang muncul benda berkilau. Deeper memungutnya, dan ia jadi semakin kuat.",
                List.of(
                    "Item muncul dari blok oranye yang hancur. Injak untuk mengambil (+50 skor).",
                    "Bomb Up: +1 bom sekaligus (maks 3). Fire Up: +1 petak ledakan (maks 5).",
                    "Speed Up: 50% lebih cepat (2 kali). Heart: +1 nyawa (maks 5).",
                    "Remote Detonator membuka Remote Bomb. Tiap map punya satu di balik blok oranye."),
                5.0);
        c4.maps.add(TILES.parse(
                "#D#D#D#D#D#",
                "#.........#",
                "###########"));
        char[] items = {'+', 'f', 's', 'h', 'r'};
        c4.spritesAt = t -> {
            List<Sprite> out = new ArrayList<>();
            for (int i = 0; i < items.length; i++) {
                out.add(sp(items[i], 1, 1 + i * 2));
            }
            return out;
        };
        c4.tagsAt = t -> List.of(new Tag(1, 1, "Bomb Up"), new Tag(1, 3, "Fire Up"), new Tag(1, 5, "Speed Up"),
                new Tag(1, 7, "Heart"), new Tag(1, 9, "Remote"));
        chapters.add(c4);

        // ---------- Bab 5 ----------
        Chapter c5 = new Chapter("Penghuni Gua",
                "Lorong ini tidak kosong. Golem kristal berpatroli tanpa henti, dan kalajengking hijau langsung "
                + "memburu siapa pun yang mendekat.",
                List.of(
                    "Menyentuh musuh membuat nyawa berkurang 1. Kamu muncul lagi dan kebal 1,5 detik (berkedip).",
                    "Golem kristal berjalan berkeliling di jalurnya.",
                    "Kalajengking hijau mengejarmu jika kamu berada dalam jarak 3 petak.",
                    "Keduanya kalah dengan 1 ledakan (+100 skor). Ada 5 musuh di setiap map."),
                6.0);
        c5.maps.add(TILES.parse(
                "#.........#",
                "#.........#",
                "###########"));
        c5.spritesAt = t -> {
            List<Sprite> out = new ArrayList<>();
            // golem bolak-balik di baris atas
            int g = (int) (t / 0.5) % 12;
            int gc = g < 6 ? 3 + g : 3 + (12 - g);
            out.add(sp('E', 0, Math.min(9, gc)));
            // Deeper lari ke kanan, kalajengking mengejar dua petak di belakang
            int step = (int) (t / 0.45);
            int pc = Math.min(9, 3 + step);
            int cc = Math.max(1, Math.min(8, 1 + step));
            out.add(sp('C', 1, cc));
            out.add(sp('P', 1, pc));
            return out;
        };
        c5.tagsAt = t -> List.of();
        chapters.add(c5);

        // ---------- Bab 6 ----------
        Chapter c6 = new Chapter("Lava yang Bernapas",
                "Red Mountain adalah gunung berapi. Kolam lava di lorong ini tenang sejenak, lalu tiba-tiba meletus. "
                + "Deeper menunggu saat yang tepat untuk menyeberang.",
                List.of(
                    "Lava tenang 3 detik, berkedip memberi peringatan 1 detik, lalu meletus 1 detik.",
                    "Lava hanya berbahaya saat meletus: berdiri di atasnya saat itu = nyawa berkurang 1.",
                    "Tunggu letusan selesai, lalu menyeberang saat lava tenang."),
                10.0);
        c6.maps.add(TILES.parse(
                "###########",
                "#..HHHHH..#",
                "###########"));
        c6.spritesAt = t -> {
            // siklus lava 5 detik: tenang 0-3, peringatan 3-4, meletus 4-5
            int[] p;
            if (t < 5.0) {
                p = new int[] {1, 2}; // menunggu letusan pertama
            } else {
                int step = (int) ((t - 5.0) / 0.4);
                p = new int[] {1, Math.min(8, 2 + step)};
            }
            return List.of(sp('P', p[0], p[1]));
        };
        c6.tagsAt = t -> {
            double cyc = t % 5.0;
            String s = cyc < 3 ? "Tenang" : cyc < 4 ? "Awas!" : "Meletus!";
            return List.of(new Tag(1, 5, s));
        };
        chapters.add(c6);

        // ---------- Bab 7 ----------
        Chapter c7 = new Chapter("Sang Penjaga: Hades",
                "Di ujung lorong berdiri Hades, mesin tambang raksasa berperisai. Deeper sadar: perisai itu baru "
                + "terbuka sesaat setelah Hades memukul.",
                List.of(
                    "Hades punya 8 HP dan diam di tempat, tapi menyerang jika kamu mendekat.",
                    "Petak merah berkedip = serangan datang 1 detik lagi. Segera menyingkir!",
                    "Biasanya Hades KEBAL. Setelah Pukulan atau Putaran ia RENTAN 4 detik (aura emas, lihat HUD). "
                        + "Pasang bom saat peringatan muncul supaya meledak tepat saat ia rentan.",
                    "Pumped Bomb memberi 2 damage. Saat HP tinggal setengah, Sinar dan Hentakannya makin jauh."),
                8.6);
        c7.maps.add(TILES.parse(
                "###.#######",
                "#..........",
                "###########"));
        c7.spritesAt = t -> {
            List<Sprite> out = new ArrayList<>();
            out.add(sp('B', 1, 8));
            if (between(t, 1.0, 2.0)) {
                for (int c = 5; c <= 7; c++) {
                    out.add(sp('!', 1, c));
                }
            } else if (between(t, 2.0, 3.0)) {
                for (int c = 5; c <= 7; c++) {
                    out.add(sp('x', 1, c));
                }
            }
            if (between(t, 1.05, 4.05)) {
                out.add(sp('o', 1, 5));
            }
            if (between(t, 4.05, 4.65)) {
                for (int c = 2; c <= 8; c++) {
                    out.add(sp('*', 1, c));
                }
            }
            int[] p = at(t, new double[][] {{0, 1, 2}, {0.4, 1, 3}, {0.7, 1, 4}, {1.0, 1, 5}, {1.25, 1, 4},
                {1.5, 1, 3}, {1.75, 0, 3}, {5.0, 1, 3}});
            out.add(sp('P', p[0], p[1]));
            return out;
        };
        c7.hudAt = t -> {
            BossView view;
            double vulnLeft = 0;
            if (t < 1.0) {
                view = new BossView("READY", "", 1, 0, -1, 0, 0);
            } else if (t < 2.0) {
                view = new BossView("WARNING", "HeavyPunch", 1, 0, -1, 2.0 - t, 1.0);
            } else if (t < 3.0) {
                view = new BossView("ATTACKING", "HeavyPunch", 1, 0, -1, 3.0 - t, 1.0);
            } else if (t < 8.0) {
                view = new BossView("COOLDOWN", "HeavyPunch", 1, 0, -1, 8.0 - t, 5.0);
                vulnLeft = Math.max(0, 7.0 - t);
            } else {
                view = new BossView("READY", "", 1, 0, -1, 0, 0);
            }
            int hp = t >= 4.05 ? 7 : 8;
            return new HudInfo(3, 0, 180, "NORMAL", "", 0, hp, 8, vulnLeft, view);
        };
        c7.tagsAt = t -> {
            if (between(t, 1.0, 2.0)) {
                return List.of(new Tag(1, 6, "Awas!"));
            }
            if (between(t, 3.0, 7.0)) {
                return List.of(new Tag(0, 8, "RENTAN " + (int) Math.ceil(7.0 - t)));
            }
            return List.of(new Tag(0, 8, "KEBAL"));
        };
        chapters.add(c7);

        // ---------- Bab 8 ----------
        Chapter c8 = new Chapter("Jalan Keluar",
                "Semua penghuni gua sudah tumbang dan Hades kalah. Pintu keluar bersinar biru. Deeper berlari "
                + "pulang membawa kemenangan!",
                List.of(
                    "Pintu keluar membawamu menang setelah 5 musuh dan Hades kalah.",
                    "Kalah jika nyawa habis atau waktu 3 menit habis.",
                    "Skor: musuh +100, Hades +500, item +50.",
                    "Bonus menang: +10 per detik tersisa dan +100 per nyawa tersisa. Makin cepat, makin tinggi."),
                5.0);
        c8.maps.add(TILES.parse(
                "###########",
                "#........X#",
                "###########"));
        c8.spritesAt = t -> {
            int step = (int) (t / 0.4);
            return List.of(sp('P', 1, Math.min(9, 1 + step)));
        };
        c8.tagsAt = t -> t >= 3.3 ? List.of(new Tag(1, 9, "MENANG!")) : List.of(new Tag(1, 9, "Pintu keluar"));
        chapters.add(c8);

        // ---------- Bab 9 ----------
        Chapter c9 = new Chapter("Bersama Teman",
                "Deeper tidak harus berjuang sendirian. Seorang teman berseragam biru ikut turun ke gua, "
                + "dan mereka berbagi satu keyboard.",
                List.of(
                    "Pilih Co-op (2 Player) di menu. P1 oranye: [W] [A] [S] [D], [Space], [R], [1] [2] [3].",
                    "P2 biru: [Panah], [Enter] untuk bom, [O] untuk Remote, [7] [8] [9] untuk jenis bom.",
                    "Tiap pemain punya 3 nyawa. Kalah jika nyawa keduanya habis.",
                    "Di co-op cukup kalahkan Hades, lalu salah satu masuk pintu keluar. Map lain? Buka Pilih Map "
                        + "atau buat sendiri di Map Maker."),
                6.0);
        c9.maps.add(TILES.parse(
                "####.######",
                "#.........#",
                "###########"));
        c9.spritesAt = t -> {
            List<Sprite> out = new ArrayList<>();
            int[] p1 = at(t, new double[][] {{0, 1, 2}, {0.5, 1, 3}, {1.0, 1, 4}, {3.5, 1, 3}, {4.0, 1, 2}});
            int[] p2 = at(t, new double[][] {{0, 1, 8}, {0.5, 1, 7}, {1.0, 1, 6}, {1.6, 1, 6}, {2.0, 1, 7},
                {3.5, 1, 7}, {4.0, 1, 8}});
            if (between(t, 1.6, 4.6)) {
                out.add(sp('o', 1, 5));
            }
            if (between(t, 4.6, 5.2)) {
                blast(out, c9.maps.get(0), 1, 5, 1);
            }
            out.add(sp('P', p1[0], p1[1]));
            out.add(sp('2', p2[0], p2[1]));
            return out;
        };
        c9.tagsAt = t -> {
            int[] p1 = at(t, new double[][] {{0, 1, 2}, {0.5, 1, 3}, {1.0, 1, 4}, {3.5, 1, 3}, {4.0, 1, 2}});
            int[] p2 = at(t, new double[][] {{0, 1, 8}, {0.5, 1, 7}, {1.0, 1, 6}, {1.6, 1, 6}, {2.0, 1, 7},
                {3.5, 1, 7}, {4.0, 1, 8}});
            return List.of(new Tag(p1[0], p1[1], "P1"), new Tag(p2[0], p2[1], "P2"));
        };
        chapters.add(c9);
    }

    // ===================== latar =====================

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

    // ===================== penanda bab (titik) =====================

    private final class Dots extends JComponent {
        private static final int H = 24;
        private static final int STEP = 30;

        Dots() {
            Dimension d = new Dimension(W, H);
            setPreferredSize(d);
            setMaximumSize(d);
            setAlignmentX(0.5f);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    int x0 = (W - STEP * (chapters.size() - 1)) / 2;
                    int i = (int) Math.round((e.getX() - x0) / (double) STEP);
                    if (i >= 0 && i < chapters.size()) {
                        goTo(i);
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            CartoonPainter.enableQuality(g);
            int x0 = (W - STEP * (chapters.size() - 1)) / 2;
            g.setColor(new Color(0x3A2A2E));
            g.setStroke(new BasicStroke(3f));
            g.drawLine(x0, H / 2, x0 + STEP * (chapters.size() - 1), H / 2);
            g.setFont(Fonts.display(11));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < chapters.size(); i++) {
                int cx = x0 + i * STEP;
                boolean sel = i == current;
                double r = sel ? 10 : 7;
                g.setColor(sel ? UiKit.ACCENT : i < current ? new Color(0xFF8A1F) : new Color(0x4A3A3E));
                g.fill(new Ellipse2D.Double(cx - r, H / 2.0 - r, r * 2, r * 2));
                g.setColor(INK);
                g.setStroke(new BasicStroke(2f));
                g.draw(new Ellipse2D.Double(cx - r, H / 2.0 - r, r * 2, r * 2));
                if (sel) {
                    String n = String.valueOf(i + 1);
                    g.drawString(n, cx - fm.stringWidth(n) / 2f, H / 2f + fm.getAscent() / 2f - 1);
                }
            }
            g.dispose();
        }
    }

    // ===================== halaman =====================

    private final class PageView extends JComponent {
        PageView() {
            Dimension d = new Dimension(W, PAGE_H);
            setPreferredSize(d);
            setMaximumSize(d);
            setAlignmentX(0.5f);
        }

        private double time() {
            if (fixedTime >= 0) {
                return fixedTime;
            }
            return (System.nanoTime() - shownAt) / 1e9;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            CartoonPainter.enableQuality(g);
            Chapter ch = chapters.get(current);
            g.setColor(new Color(0x24181B));
            g.fill(new RoundRectangle2D.Double(0, 0, W, PAGE_H, 18, 18));

            // judul bab
            g.setFont(Fonts.display(13));
            g.setColor(new Color(0xFF8A1F));
            g.drawString("BAB " + (current + 1) + " DARI " + chapters.size(), 18, 24);
            g.setFont(Fonts.display(21));
            g.setColor(Color.WHITE);
            g.drawString(ch.title, 18, 48);

            // ilustrasi
            int stageY = 58;
            paintStage(g, ch, stageY);

            // cerita
            int y = stageY + STAGE_H + 24;
            g.setFont(Fonts.display(14).deriveFont(Font.ITALIC));
            g.setColor(SOFT);
            for (String line : wrap(g.getFontMetrics(), ch.story, W - 36)) {
                g.drawString(line, 18, y);
                y += 19;
            }

            // cara main
            y += 6;
            int boxTop = y;
            int boxH = PAGE_H - boxTop - 10;
            g.setColor(new Color(0x2E2023));
            g.fill(new RoundRectangle2D.Double(10, boxTop, W - 20, boxH, 14, 14));
            g.setFont(Fonts.display(13));
            g.setColor(UiKit.ACCENT);
            g.drawString("CARA MAIN", 22, boxTop + 20);
            y = boxTop + 40;
            g.setFont(Fonts.display(14));
            for (String item : ch.howTo) {
                g.setColor(UiKit.ACCENT);
                g.fill(new Ellipse2D.Double(24, y - 9, 7, 7));
                y = rich(g, item, 40, y, W - 62);
                y += 4;
            }
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.4f));
            g.draw(new RoundRectangle2D.Double(1, 1, W - 2, PAGE_H - 2, 18, 18));
            g.dispose();
        }

        private void paintStage(Graphics2D g, Chapter ch, int top) {
            double t = time() % ch.loop;
            GameMap map = ch.maps.get(ch.mapAt.apply(t));
            // lava mengikuti waktu adegan memakai LavaTile asli
            for (int r = 0; r < map.rows(); r++) {
                for (int c = 0; c < map.cols(); c++) {
                    if (map.getTile(new Position(r, c)) instanceof LavaTile lava) {
                        lava.reset();
                        lava.update(t % (LavaTile.DORMANT_SECONDS + LavaTile.WARNING_SECONDS + LavaTile.ERUPTING_SECONDS));
                    }
                }
            }
            List<Sprite> sprites = ch.spritesAt.apply(t);
            HudInfo hud = ch.hudAt.apply(t);
            int mapW = map.cols() * TILE;
            int left = (W - mapW) / 2;
            int depth = ObliquePainter.depth(TILE);
            int floorTop = top + depth + 12;
            g.setColor(new Color(0x140C0F));
            g.fill(new RoundRectangle2D.Double(10, top, W - 20, STAGE_H, 14, 14));
            Graphics2D sg = (Graphics2D) g.create();
            sg.clip(new RoundRectangle2D.Double(10, top, W - 20, STAGE_H, 14, 14));
            ch.motion.update(sprites);
            ch.motion.step();
            ch.painter.paint(sg, new RenderSnapshot(map, sprites, hud), left, floorTop, TILE, ch.motion, List.of());
            // label di atas petak
            sg.setFont(Fonts.display(12));
            FontMetrics fm = sg.getFontMetrics();
            for (Tag tag : ch.tagsAt.apply(t)) {
                int cx = left + tag.col() * TILE + TILE / 2;
                int ty = floorTop + tag.row() * TILE - depth - 4;
                int tw = fm.stringWidth(tag.text()) + 12;
                int tx = Math.max(14, Math.min(W - 14 - tw, cx - tw / 2));
                sg.setColor(new Color(27, 18, 21, 220));
                sg.fill(new RoundRectangle2D.Double(tx, ty - 14, tw, 18, 9, 9));
                sg.setColor(UiKit.ACCENT);
                sg.drawString(tag.text(), tx + 6, ty);
            }
            sg.dispose();
        }
    }

    /**
     * Menulis teks dengan pemecahan baris. Kata dalam kurung siku, misalnya [Space], digambar sebagai tombol.
     * @return y baris berikutnya
     */
    private static int rich(Graphics2D g, String text, int x0, int y, int width) {
        FontMetrics fm = g.getFontMetrics();
        int lineH = 21;
        int x = x0;
        int space = fm.stringWidth(" ");
        // satukan token kunci yang mengandung spasi tidak diperlukan: kunci ditulis tanpa spasi
        for (String word : text.split(" ")) {
            boolean key = word.startsWith("[") && word.indexOf(']') > 0;
            String label = key ? word.substring(1, word.indexOf(']')) : word;
            String tail = key ? word.substring(word.indexOf(']') + 1) : "";
            int w = key ? fm.stringWidth(label) + 14 + fm.stringWidth(tail) : fm.stringWidth(word);
            if (x > x0 && x + w > x0 + width) {
                x = x0;
                y += lineH;
            }
            if (key) {
                int kw = fm.stringWidth(label) + 12;
                RoundRectangle2D cap = new RoundRectangle2D.Double(x, y - 14, kw, 19, 7, 7);
                g.setColor(new Color(0x120C0E));
                g.fill(new RoundRectangle2D.Double(x, y - 12, kw, 19, 7, 7));
                g.setPaint(new GradientPaint(0, y - 14, new Color(0xF2E9D8), 0, y + 5, new Color(0xB9AD98)));
                g.fill(cap);
                g.setColor(INK);
                g.setStroke(new BasicStroke(1.6f));
                g.draw(cap);
                g.drawString(label, x + 6, y);
                x += kw + 2;
                if (!tail.isEmpty()) {
                    g.setColor(BODY);
                    g.drawString(tail, x, y);
                    x += fm.stringWidth(tail);
                }
            } else {
                g.setColor(BODY);
                g.drawString(word, x, y);
                x += w;
            }
            x += space;
        }
        return y + lineH;
    }

    /** Memecah teks per kata supaya muat dalam lebar tertentu. */
    static List<String> wrap(FontMetrics fm, String text, int width) {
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
        return out;
    }
}
