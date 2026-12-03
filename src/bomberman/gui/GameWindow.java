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
 * Jendela utama dengan tiga layar (CardLayout): menu, how to play, dan game.
 * Menyambungkan GameSystem (model), SwingRenderer + GamePanel (view), dan KeyboardController.
 * Perpindahan layar mengikuti GameState lewat GameStateListener.
 */
public final class GameWindow extends JFrame {
    private static final String CARD_MENU = "menu";
    private static final String CARD_HOW_TO_PLAY = "howto";
    private static final String CARD_GAME = "game";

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

        MenuPanel menu = new MenuPanel(game::startNewGame, () -> cards.show(root, CARD_HOW_TO_PLAY), this::exit);
        menu.setMusic(music);
        root.add(menu, CARD_MENU);
        root.add(new HowToPlayPanel(() -> cards.show(root, CARD_MENU)), CARD_HOW_TO_PLAY);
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
