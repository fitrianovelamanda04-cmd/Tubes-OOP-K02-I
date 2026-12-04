package bomberman.model.enemy;

import bomberman.model.Position;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

public final class EnemyHitTracker {
    private final Map<BossEnemy, Long> lastBossAttackHits = new IdentityHashMap<>();
    private final Map<Enemy, Boolean> existingContacts = new IdentityHashMap<>();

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
