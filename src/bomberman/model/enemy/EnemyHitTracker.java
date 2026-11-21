package bomberman.model.enemy;

import bomberman.model.Position;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Membantu A/B menerapkan aturan damage player maksimal sekali per serangan.
 * Tidak bergantung pada implementasi Player milik B.
 *
 * ASUMSI INTEGRASI A/B: panggil metode ini selama Game Loop berjalan dan
 * kurangi 1 lives milik Player HANYA jika metode mengembalikan true.
 * Untuk kontak yang diblokir collision, isi attemptedBlockedEntry=true.
 * Saat player respawn, gunakan reset() agar status kontak sebelumnya dibersihkan.
 */
public final class EnemyHitTracker {
    private final Map<BossEnemy, Long> lastBossAttackHits = new IdentityHashMap<>();
    private final Map<Enemy, Boolean> existingContacts = new IdentityHashMap<>();

    /**
     * True hanya sekali untuk setiap aktivasi boss yang mengenai player dan
     * tidak menembus invulnerability. Aman dipanggil berulang setiap frame.
     */
    public synchronized boolean tryBossAttackHit(BossEnemy boss, Position playerPosition,
                                                  boolean playerInvulnerable) {
        Objects.requireNonNull(boss);
        Objects.requireNonNull(playerPosition);
        if (playerInvulnerable || !boss.isActive() || boss.getState() != BossState.ATTACKING
                || !boss.getActiveAttackTiles().contains(playerPosition)) {
            return false;
        }
        long sequence = boss.getCurrentAttackId();
        if (lastBossAttackHits.containsKey(boss) && lastBossAttackHits.get(boss) == sequence) {
            return false;
        }
        lastBossAttackHits.put(boss, sequence);
        return true;
    }

    /**
     * Kontak terjadi bila pada tile sama ATAU player mencoba masuk tile enemy.
     * Satu damage per kontak berkelanjutan; status dihapus ketika terpisah.
     * ASUMSI INTEGRASI B: yang menentukan apakah sebuah gerakan merupakan
     * attemptedBlockedEntry ialah collision resolver milik Player.
     */
    public synchronized boolean tryContactHit(Enemy enemy, Position playerPosition,
                                              boolean attemptedBlockedEntry,
                                              boolean playerInvulnerable) {
        Objects.requireNonNull(enemy);
        Objects.requireNonNull(playerPosition);
        boolean touching = enemy.isActive() &&
                (enemy.isTouching(playerPosition) || attemptedBlockedEntry);
        if (!touching) {
            existingContacts.remove(enemy);
            return false;
        }
        if (playerInvulnerable || existingContacts.containsKey(enemy)) {
            return false;
        }
        existingContacts.put(enemy, true);
        return true;
    }

    public synchronized void reset() {
        lastBossAttackHits.clear();
        existingContacts.clear();
    }
}
