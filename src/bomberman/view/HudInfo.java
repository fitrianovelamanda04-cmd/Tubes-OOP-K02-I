package bomberman.view;

import java.util.Objects;
public record HudInfo(int lives, int score, int timeLeftSeconds, String selectedBomb, String status,
                      long statusSeq, int bossHealth, int bossMaxHealth, double bossVulnerableLeft,
                      BossView bossView) {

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


    /** Bentuk lama (tanpa info boss dan nomor status); dipakai renderer terminal dan demo. */
    public HudInfo(int lives, int score, int timeLeftSeconds, String selectedBomb, String status) {
        this(lives, score, timeLeftSeconds, selectedBomb, status, 0L, 0, 0, 0.0, null);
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