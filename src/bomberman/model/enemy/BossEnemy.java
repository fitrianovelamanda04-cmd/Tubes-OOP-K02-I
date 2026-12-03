package bomberman.model.enemy;

import bomberman.model.BombType;
import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.enemy.attack.AttackPattern;
import bomberman.model.map.GameMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * F05.3.1: dua fase, warning 1 s, serangan, cooldown 5 s,
 * dan vulnerability hanya 4 detik pertama cooldown tertentu.
 *
 * ASUMSI INTEGRASI A: update(dt, map, playerPos) dipanggil game loop; update
 * tidak memotong nyawa Player secara langsung. Gunakan getActiveAttackTiles()
 * dan getCurrentAttackId() agar Player hanya kena sekali per aktivasi.
 * ASUMSI INTEGRASI B: damage dari satu Explosion harus dipanggil tepat sekali,
 * atau pakai overload takeBombDamage(type, explosionId) untuk deduplikasi.
 */
public abstract class BossEnemy extends Enemy {
    public static final double WARNING_SECONDS = 1.0;
    public static final double COOLDOWN_SECONDS = 5.0;
    public static final double VULNERABLE_SECONDS = 4.0;

    protected final int maxHealth;
    protected int currentPhase = 1;
    protected Direction direction = Direction.DOWN;
    protected final List<AttackPattern> patterns = new ArrayList<>();
    protected AttackPattern currentAttack;
    protected AttackPattern previousAttack;
    protected BossState state = BossState.READY;
    protected double stateTimeRemaining;
    protected boolean vulnerable;
    protected Position lockedTarget;
    protected Direction lockedDirection = Direction.DOWN;
    protected long attackSequence;
    protected final Set<Position> warningTiles = new LinkedHashSet<>();
    protected final Set<Position> activeAttackTiles = new LinkedHashSet<>();
    private final Set<Long> damagedByExplosion = new HashSet<>();
    private final Random random;

    protected BossEnemy(Position spawn, int maxHealth, double speed, int scoreValue) {
        this(spawn, maxHealth, speed, scoreValue, new Random());
    }

    protected BossEnemy(Position spawn, int maxHealth, double speed,
                        int scoreValue, Random random) {
        super(spawn, maxHealth, speed, scoreValue);
        this.maxHealth = maxHealth;
        this.random = Objects.requireNonNull(random);
    }

    protected final void addPattern(AttackPattern pattern) {
        patterns.add(Objects.requireNonNull(pattern));
    }

    public final int getMaxHealth() { return maxHealth; }
    public final synchronized int getCurrentPhase() { return currentPhase; }
    public final synchronized BossState getState() { return state; }
    public final synchronized double getStateTimeRemaining() { return stateTimeRemaining; }
    public final synchronized Direction getDirection() { return direction; }
    public final synchronized Direction getLockedDirection() { return lockedDirection; }
    public final synchronized Position getLockedTarget() { return lockedTarget; }
    public final synchronized AttackPattern getCurrentAttack() { return currentAttack; }
    public final synchronized AttackPattern getPreviousAttack() { return previousAttack; }
    public final synchronized boolean isVulnerable() { return active && state == BossState.COOLDOWN && vulnerable; }
    public final synchronized long getCurrentAttackId() { return attackSequence; }
    public final List<AttackPattern> getPatterns() { return Collections.unmodifiableList(patterns); }
    public final synchronized Set<Position> getWarningTiles() { return Collections.unmodifiableSet(new LinkedHashSet<>(warningTiles)); }
    public final synchronized Set<Position> getActiveAttackTiles() { return Collections.unmodifiableSet(new LinkedHashSet<>(activeAttackTiles)); }

    @Override
    public final synchronized void takeDamage(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Damage harus positif");
        }
        if (!isVulnerable()) {
            return;
        }
        super.takeDamage(amount);
        updatePhase();
    }

    public final synchronized void takeBombDamage(BombType bombType) {
        Objects.requireNonNull(bombType);
        takeDamage(bombType == BombType.PUMPED ? 2 : 1);
    }

    /**
     * Deduplikasi satu damage event dari satu explosion ID.
     * ASUMSI INTEGRASI B: caller memberi ID stabil dan unik pada setiap ledakan,
     * bukan pada setiap tick selama ledakan masih aktif.
     */
    public final synchronized void takeBombDamage(BombType bombType, long explosionId) {
        Objects.requireNonNull(bombType);
        if (isVulnerable() && damagedByExplosion.add(explosionId)) {
            takeBombDamage(bombType);
        }
    }

    protected final void updatePhase() {
        currentPhase = health <= maxHealth / 2 ? 2 : 1;
    }

    public synchronized AttackPattern selectAttack(GameMap map, Position target) {
        Objects.requireNonNull(map);
        List<AttackPattern> eligible = new ArrayList<>();
        for (int i = 0; i < patterns.size(); i++) {
            AttackPattern pattern = patterns.get(i);
            if (pattern.canUse(position, target, direction, currentPhase, map)) {
                eligible.add(pattern);
            }
        }
        if (eligible.size() > 1 && eligible.contains(previousAttack)) {
            eligible.remove(previousAttack);
        }
        if (eligible.isEmpty()) {
            return null;
        }
        return eligible.get(random.nextInt(eligible.size()));
    }

    @Override
    public final synchronized void update(double dt, GameMap map, Position playerPos) {
        validateDeltaTime(dt);
        Objects.requireNonNull(map);
        if (!active) {
            return;
        }
        if (state == BossState.READY) {
            startWarning(map, playerPos);
        }
        double remaining = dt;
        int guard = 0;
        while (active && remaining > 1e-9 && state != BossState.READY && guard++ < 10000) {
            double elapsed = Math.min(stateTimeRemaining, remaining);
            stateTimeRemaining -= elapsed;
            remaining -= elapsed;
            if (state == BossState.COOLDOWN && stateTimeRemaining <= COOLDOWN_SECONDS - VULNERABLE_SECONDS + 1e-9) {
                vulnerable = false;
            }
            if (stateTimeRemaining <= 1e-9) {
                advanceState(map);
                if (state == BossState.READY) {
                    startWarning(map, playerPos);
                }
            }
        }
    }

    private void startWarning(GameMap map, Position target) {
        if (target == null || patterns.isEmpty()) {
            return;
        }
        direction = Direction.towards(position, target, direction);
        AttackPattern next = selectAttack(map, target);
        if (next == null) {
            // Tidak ada pola yang dapat mencapai target: tetap READY sampai tick berikut.
            return;
        }
        currentAttack = next;
        lockedTarget = target;
        lockedDirection = direction;
        warningTiles.clear();
        warningTiles.addAll(currentAttack.affectedTiles(position, lockedTarget,
                lockedDirection, currentPhase, map));
        activeAttackTiles.clear();
        state = BossState.WARNING;
        stateTimeRemaining = WARNING_SECONDS;
        vulnerable = false;
        attackSequence++;
    }

    private void advanceState(GameMap map) {
        switch (state) {
            case WARNING -> {
                state = BossState.ATTACKING;
                stateTimeRemaining = currentAttack.durationSeconds(currentPhase);
                activeAttackTiles.clear();
                // Target/facing/phase dicatat ketika WARNING. Bentuk tile ditahan
                // agar pergantian fase/destroy block tidak menggeser warning.
                activeAttackTiles.addAll(warningTiles);
                warningTiles.clear();
            }
            case ATTACKING -> {
                previousAttack = currentAttack;
                activeAttackTiles.clear();
                state = BossState.COOLDOWN;
                stateTimeRemaining = COOLDOWN_SECONDS;
                vulnerable = currentAttack.opensVulnerability();
            }
            case COOLDOWN -> {
                vulnerable = false;
                currentAttack = null;
                state = BossState.READY;
                stateTimeRemaining = 0;
            }
            case READY -> { }
        }
    }

    @Override
    protected void onDefeated() {
        vulnerable = false;
        warningTiles.clear();
        activeAttackTiles.clear();
        stateTimeRemaining = 0;
        // ASUMSI INTEGRASI A: GameSystem memberikan scoreValue saat boss mati.
    }
}
