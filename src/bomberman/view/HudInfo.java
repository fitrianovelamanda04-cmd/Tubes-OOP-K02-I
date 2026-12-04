package bomberman.view;

import java.util.Objects;
public record HudInfo(int lives, int score, int timeLeftSeconds, String selectedBomb, String status,
                      long statusSeq, int bossHealth, int bossMaxHealth, double bossVulnerableLeft,
                      BossView bossView, int playerTwoLives, String playerTwoBomb) {

    /** Bentuk 1 pemain dengan info boss (tanpa P2). */
    public HudInfo(int lives, int score, int timeLeftSeconds, String selectedBomb, String status,
                   long statusSeq, int bossHealth, int bossMaxHealth, double bossVulnerableLeft,
                   BossView bossView) {
        this(lives, score, timeLeftSeconds, selectedBomb, status, statusSeq, bossHealth, bossMaxHealth,
                bossVulnerableLeft, bossView, -1, "");
    }

    /** Bentuk tanpa BossView. */
    public HudInfo(int lives, int score, int timeLeftSeconds, String selectedBomb, String status,
                   long statusSeq, int bossHealth, int bossMaxHealth, double bossVulnerableLeft) {
        this(lives, score, timeLeftSeconds, selectedBomb, status, statusSeq, bossHealth, bossMaxHealth,
                bossVulnerableLeft, null);
    }

    /** Bentuk tanpa waktu rentan boss. */
    public HudInfo(int lives, int score, int timeLeftSeconds, String selectedBomb, String status,
                   long statusSeq, int bossHealth, int bossMaxHealth) {
        this(lives, score, timeLeftSeconds, selectedBomb, status, statusSeq, bossHealth, bossMaxHealth, 0.0);
    }

    /** Bentuk 2 pemain tanpa info boss. */
    public HudInfo(int lives, int score, int timeLeftSeconds, String selectedBomb, String status,
                   int playerTwoLives, String playerTwoBomb) {
        this(lives, score, timeLeftSeconds, selectedBomb, status, 0L, 0, 0, 0.0, null,
                playerTwoLives, playerTwoBomb);
    }

    /** Bentuk lama (tanpa info boss, nomor status, dan P2); dipakai renderer terminal dan demo. */
    public HudInfo(int lives, int score, int timeLeftSeconds, String selectedBomb, String status) {
        this(lives, score, timeLeftSeconds, selectedBomb, status, 0L, 0, 0, 0.0, null);
    }

    /** true jika ada pemain kedua (mode Local Multiplayer). */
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

    /** true jika boss sedang rentan (jendela damage terbuka). */
    public boolean bossVulnerable() {
        return bossVulnerableLeft > 0;
    }

    /** true jika ada boss aktif (bossMaxHealth > 0). */
    public boolean hasBoss() {
        return bossMaxHealth > 0;
    }

    // Format mm:ss
    public String formattedTime() {
        return String.format("%02d:%02d", timeLeftSeconds / 60, timeLeftSeconds % 60);
    }
}
