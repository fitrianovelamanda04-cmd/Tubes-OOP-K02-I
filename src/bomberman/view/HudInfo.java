package bomberman.view;

import java.util.Objects;
public record HudInfo(int lives, int score, int timeLeftSeconds, String selectedBomb, String status,
                      int playerTwoLives, String playerTwoBomb) {

    public HudInfo(int lives, int score, int timeLeftSeconds, String selectedBomb, String status) {
        this(lives, score, timeLeftSeconds, selectedBomb, status, -1, "");
    }

    public boolean isMultiplayer() {
        return playerTwoLives >= 0;
    }

    public HudInfo {
        if (lives < 0) {
            throw new IllegalArgumentException("Nyawa tidak boleh negatif: " + lives);
        }
        if (score < 0) {
            throw new IllegalArgumentException("Score tidak boleh negatif: " + score);
        }
        timeLeftSeconds = Math.max(0, timeLeftSeconds);
        Objects.requireNonNull(selectedBomb, "selectedBomb");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(playerTwoBomb, "playerTwoBomb");
        if (playerTwoLives < -1) {
            throw new IllegalArgumentException("Nyawa P2 tidak valid: " + playerTwoLives);
        }
    }

    // Format mm:ss
    public String formattedTime() {
        return String.format("%02d:%02d", timeLeftSeconds / 60, timeLeftSeconds % 60);
    }
}
