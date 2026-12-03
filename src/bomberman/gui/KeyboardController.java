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
 * Pemetaan tombol sama dengan versi terminal, ditambah tombol panah.
 *
 * Gerak tidak bergantung pada key-repeat sistem operasi (yang punya jeda awal ~0,5 detik
 * dan lajunya beda di tiap komputer). Selama tombol arah ditahan, sebuah timer 16 ms terus
 * meminta gerak; batas kecepatan sebenarnya tetap diatur GameSystem.handlePlayerMove.
 */
public final class KeyboardController extends KeyAdapter {
    private final GameSystem game;
    private final Deque<Direction> held = new ArrayDeque<>();
    private final Timer moveTimer;

    public KeyboardController(GameSystem game) {
        this.game = game;
        this.moveTimer = new Timer(16, e -> tickMove());
        this.moveTimer.start();
    }

    /** Mengosongkan tombol yang sedang ditahan (jendela kehilangan fokus, game dijeda). */
    private void clearHeld() {
        held.clear();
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
        if (held.isEmpty()) {
            return;
        }
        if (game.getGameState() != GameState.PLAYING) {
            clearHeld();
            return;
        }
        game.handlePlayerMove(held.peekLast());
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
        Direction d = directionOf(e.getKeyCode());
        if (d != null) {
            held.remove(d);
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
        if ((state == GameState.WIN || state == GameState.LOSE) && key == KeyEvent.VK_ENTER) {
            game.startNewGame();
            return;
        }
        if (state != GameState.PLAYING) {
            return;
        }

        Direction dir = directionOf(key);
        if (dir != null) {
            // key-repeat OS diabaikan: arah baru masuk antrean sekali, arah terakhir yang ditekan dipakai
            if (!held.contains(dir)) {
                held.addLast(dir);
                game.handlePlayerMove(dir);
            } else if (!dir.equals(held.peekLast())) {
                held.remove(dir);
                held.addLast(dir);
            }
            return;
        }

        switch (key) {
            case KeyEvent.VK_SPACE, KeyEvent.VK_B -> game.handlePlaceBomb();
            case KeyEvent.VK_R -> game.handleDetonateRemote();
            case KeyEvent.VK_1 -> game.handleSelectBombType(BombType.NORMAL);
            case KeyEvent.VK_2 -> game.handleSelectBombType(BombType.PUMPED);
            case KeyEvent.VK_3 -> game.handleSelectBombType(BombType.REMOTE);
            default -> { }
        }
    }
}
