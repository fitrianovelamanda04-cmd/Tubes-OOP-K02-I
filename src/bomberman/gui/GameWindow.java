package bomberman.gui;

import bomberman.GameState;
import bomberman.GameSystem;
import java.awt.CardLayout;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

/**
 * Jendela utama dengan beberapa layar (CardLayout): menu, how to play, pilih map, map maker, dan game.
 * Menyambungkan GameSystem (model), SwingRenderer + GamePanel (view), dan KeyboardController.
 * Perpindahan layar mengikuti GameState lewat GameStateListener.
 */
public final class GameWindow extends JFrame {
    private static final String CARD_MENU = "menu";
    private static final String CARD_HOW_TO_PLAY = "howto";
    private static final String CARD_GAME = "game";
    private static final String CARD_MAPS = "maps";
    private static final String CARD_MAP_MAKER = "mapmaker";

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final GamePanel panel = new GamePanel();
    private final GameSystem game;
    private final MusicPlayer music = new MusicPlayer();

    public GameWindow() {
        super("Nangor Blast");
        panel.setTheme(Theme.VOLCANO_25D);
        this.game = new GameSystem(() -> new SwingRenderer(panel), false);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        MenuPanel menu = new MenuPanel(
                UiKit.button("Single Player", UiKit.Icon.PLAY, () -> game.startNewGame(1)),
                UiKit.button("Co-op (2 Player)", UiKit.Icon.PLAY, () -> game.startNewGame(2)),
                UiKit.button("Pilih Map", UiKit.Icon.MAP, () -> cards.show(root, CARD_MAPS)),
                UiKit.button("How to Play", () -> cards.show(root, CARD_HOW_TO_PLAY)),
                UiKit.button("Exit", this::exit));
        menu.setMusic(music);
        root.add(menu, CARD_MENU);
        root.add(new HowToPlayPanel(() -> cards.show(root, CARD_MENU)), CARD_HOW_TO_PLAY);
        menu.setMapName(MapLibrary.displayName(MapLibrary.DEFAULT_MAP));
        MapMakerPanel[] maker = new MapMakerPanel[1];
        MapSelectPanel maps = new MapSelectPanel(
                entry -> {
                    game.setMapPath(entry.path());
                    menu.setMapName(entry.name());
                },
                () -> game.startNewGame(1),
                () -> game.startNewGame(2),
                entry -> {
                    maker[0].openFrom(entry);
                    cards.show(root, CARD_MAP_MAKER);
                },
                () -> {
                    maker[0].openNew();
                    cards.show(root, CARD_MAP_MAKER);
                },
                () -> cards.show(root, CARD_MENU));
        maker[0] = new MapMakerPanel(
                saved -> {
                    // map yang baru disimpan langsung jadi map aktif
                    String path = saved.toString().replace('\\', '/');
                    maps.setActivePath(path);
                    game.setMapPath(path);
                    menu.setMapName(MapLibrary.displayName(path));
                    cards.show(root, CARD_MAPS);
                },
                () -> cards.show(root, CARD_MAPS));
        root.add(maps, CARD_MAPS);
        root.add(maker[0], CARD_MAP_MAKER);
        root.add(panel, CARD_GAME);
        add(root);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);

        KeyboardController keys = new KeyboardController(game);
        panel.addKeyListener(keys);
        panel.addFocusListener(keys.focusListener());
        game.addStateListener((oldState, newState) ->
                SwingUtilities.invokeLater(() -> onStateChanged(newState)));
        cards.show(root, CARD_MENU);

        // tombol M mematikan/menyalakan musik menu dari layar mana pun
        javax.swing.JRootPane rp = getRootPane();
        rp.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_M, 0), "toggleMusic");
        rp.getActionMap().put("toggleMusic", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                // jangan ganggu saat mengetik nama map
                if (java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner()
                        instanceof javax.swing.text.JTextComponent) {
                    return;
                }
                music.toggleMute();
                menu.repaint();
            }
        });
    }

    /** Dipanggil dari thread UI setiap GameState berubah. */
    private void onStateChanged(GameState state) {
        switch (state) {
            case MENU -> {
                GameMusic.fadeOut();
                music.fadeIn();
                panel.hideOverlay();
                cards.show(root, CARD_MENU);
            }
            case PLAYING -> {
                music.fadeOut();
                GameMusic.fadeIn();
                panel.hideOverlay();
                cards.show(root, CARD_GAME);
                panel.requestFocusInWindow();
            }
            case PAUSED -> {
                GameMusic.fadeOut();
                panel.showOverlay("PAUSED", null, List.of(
                    UiKit.button("Resume", game::resumeGame),
                    UiKit.button("Restart", game::startNewGame),
                    UiKit.button("Main Menu", game::returnToMainMenu)));
            }
            case WIN -> {
                GameMusic.fadeOut();
                Sfx.play(Sfx.Id.WIN);
                showGameOverLater(GameState.WIN, "VICTORY!", 300);
            }
            case LOSE -> {
                GameMusic.fadeOut();
                javax.swing.Timer t = new javax.swing.Timer(900, e -> Sfx.play(Sfx.Id.GAME_OVER));
                t.setRepeats(false);
                t.start();
                showGameOverLater(GameState.LOSE, "GAME OVER", 1100);
            }
        }
    }

    // Jeda sebentar supaya animasi mati terlihat dulu sebelum layar game over muncul.
    private void showGameOverLater(GameState expected, String title, int delayMillis) {
        javax.swing.Timer timer = new javax.swing.Timer(delayMillis, e -> {
            if (game.getGameState() == expected) {
                showGameOver(title);
            }
        });
        timer.setRepeats(false);
        timer.start();
    }

    private void showGameOver(String title) {
        cards.show(root, CARD_GAME);
        panel.showOverlay(title, "Skor akhir: " + game.getScore(), List.of(
                UiKit.button("Restart", game::startNewGame),
                UiKit.button("Main Menu", game::returnToMainMenu)));
        panel.requestFocusInWindow();
    }

    private void exit() {
        dispose();
        System.exit(0);
    }

    public void open() {
        music.fadeIn();
        setVisible(true);
    }
}
