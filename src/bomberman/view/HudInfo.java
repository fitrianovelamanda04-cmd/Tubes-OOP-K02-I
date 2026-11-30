package bomberman.view;

import java.util.Objects;
public record HudInfo(int lives, int score, int timeLeftSeconds, String selectedBomb, String status) {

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
    }

    // Format mm:ss
    public String formattedTime() {
        return String.format("%02d:%02d", timeLeftSeconds / 60, timeLeftSeconds % 60);
    }
}