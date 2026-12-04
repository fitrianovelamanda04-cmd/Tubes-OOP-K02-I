package bomberman;

/**
 * Dipanggil oleh GameSystem setiap GameState berubah (MENU, PLAYING, PAUSED, WIN, LOSE).
 * Dipakai GUI untuk berpindah layar. Dipanggil dari thread mana pun (thread game atau thread UI),
 * jadi implementasi GUI harus memindahkan pekerjaannya ke thread Swing (SwingUtilities.invokeLater)
 * dan tidak boleh melakukan proses berat di dalamnya.
 */
@FunctionalInterface
public interface GameStateListener {
    void onStateChanged(GameState oldState, GameState newState);
}
