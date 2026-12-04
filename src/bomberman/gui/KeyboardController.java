package bomberman.gui;

import bomberman.GameState;
import bomberman.GameSystem;
import bomberman.model.BombType;
import bomberman.model.Direction;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import javax.swing.Timer;

/**
 * Controller GUI: menerjemahkan tombol keyboard menjadi panggilan ke GameSystem.
 * Pemetaan tombol sama dengan versi terminal.
 *
 * Single Player: W/A/S/D atau panah, SPACE/B bom, R detonate, 1/2/3 tipe bom.
 * Local Multiplayer: P1 W/A/S/D, SPACE/B, R, 1/2/3. P2 panah, ENTER, O, 7/8/9.
 *
 * Gerak tidak bergantung pada key-repeat sistem operasi (yang punya jeda awal ~0,5 detik
 * dan lajunya beda di tiap komputer). Selama tombol arah ditahan, sebuah timer 16 ms terus
 * meminta gerak; batas kecepatan sebenarnya tetap diatur GameSystem.handlePlayerMove.
 */
public final class KeyboardController extends KeyAdapter {
    private final GameSystem game;
    // Tombol arah yang sedang ditahan per pemain (indeks 0 = P1, 1 = P2).
    @SuppressWarnings("unchecked")
    private final Deque<Direction>[] held = new Deque[] {new ArrayDeque<Direction>(), new ArrayDeque<Direction>()};
    private final Timer moveTimer;

    public KeyboardController(GameSystem game) {
        this.game = game;
        this.moveTimer = new Timer(16, e -> tickMove());
        this.moveTimer.start();
    }

    /** Mengosongkan tombol yang sedang ditahan (jendela kehilangan fokus, game dijeda). */
    private void clearHeld() {
        held[0].clear();
        held[1].clear();
    }

    /** Listener fokus: lepas semua tombol saat jendela tidak lagi menerima keyboard. */
    public FocusAdapter focusListener() {
        return new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                clearHeld();
            }
        };
    }

    private void tickMove() {
        if (held[0].isEmpty() && held[1].isEmpty()) {
            return;
        }
        if (game.getGameState() != GameState.PLAYING) {
            clearHeld();
            return;
        }
        for (int i = 0; i < held.length; i++) {
            if (!held[i].isEmpty()) {
                game.handlePlayerMove(i, held[i].peekLast());
            }
        }
    }

    private boolean multiplayer() {
        return game.getPlayerCount() == 2;
    }

    /** Pemain (0 = P1, 1 = P2) yang memakai tombol arah ini, atau -1 jika bukan tombol arah. */
    private int movePlayerOf(int key) {
        return switch (key) {
            case KeyEvent.VK_W, KeyEvent.VK_A, KeyEvent.VK_S, KeyEvent.VK_D -> 0;
            case KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT -> multiplayer() ? 1 : 0;
            default -> -1;
        };
    }

    private static Direction directionOf(int key) {
        return switch (key) {
            case KeyEvent.VK_W, KeyEvent.VK_UP -> Direction.UP;
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> Direction.DOWN;
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> Direction.LEFT;
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> Direction.RIGHT;
            default -> null;
        };
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int who = movePlayerOf(e.getKeyCode());
        Direction d = directionOf(e.getKeyCode());
        if (who >= 0 && d != null) {
            held[who].remove(d);
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        GameState state = game.getGameState();
        int key = e.getKeyCode();

        if (key == KeyEvent.VK_P || key == KeyEvent.VK_ESCAPE) {
            clearHeld();
            if (state == GameState.PLAYING) {
                game.pauseGame();
            } else if (state == GameState.PAUSED) {
                game.resumeGame();
            }
            return;
        }
        // Di mode 2 pemain ENTER adalah tombol bom P2, jadi restart hanya lewat tombol di layar
        // supaya P2 yang masih menekan ENTER tidak langsung memulai ulang game.
        if ((state == GameState.WIN || state == GameState.LOSE) && key == KeyEvent.VK_ENTER && !multiplayer()) {
            game.startNewGame();
            return;
        }
        if (state != GameState.PLAYING) {
            return;
        }

        int who = movePlayerOf(key);
        Direction dir = directionOf(key);
        if (who >= 0 && dir != null) {
            Deque<Direction> q = held[who];
            // key-repeat OS diabaikan: arah baru masuk antrean sekali, arah terakhir yang ditekan dipakai
            if (!q.contains(dir)) {
                q.addLast(dir);
                game.handlePlayerMove(who, dir);
            } else if (!dir.equals(q.peekLast())) {
                q.remove(dir);
                q.addLast(dir);
            }
            return;
        }

        switch (key) {
            case KeyEvent.VK_SPACE, KeyEvent.VK_B -> game.handlePlaceBomb(0);
            case KeyEvent.VK_R -> game.handleDetonateRemote(0);
            case KeyEvent.VK_1 -> game.handleSelectBombType(0, BombType.NORMAL);
            case KeyEvent.VK_2 -> game.handleSelectBombType(0, BombType.PUMPED);
            case KeyEvent.VK_3 -> game.handleSelectBombType(0, BombType.REMOTE);
            default -> handlePlayerTwoKey(key);
        }
    }

    private void handlePlayerTwoKey(int key) {
        if (!multiplayer()) {
            return;
        }
        switch (key) {
            case KeyEvent.VK_ENTER -> game.handlePlaceBomb(1);
            case KeyEvent.VK_O -> game.handleDetonateRemote(1);
            case KeyEvent.VK_7, KeyEvent.VK_NUMPAD7 -> game.handleSelectBombType(1, BombType.NORMAL);
            case KeyEvent.VK_8, KeyEvent.VK_NUMPAD8 -> game.handleSelectBombType(1, BombType.PUMPED);
            case KeyEvent.VK_9, KeyEvent.VK_NUMPAD9 -> game.handleSelectBombType(1, BombType.REMOTE);
            default -> { }
        }
    }
}
