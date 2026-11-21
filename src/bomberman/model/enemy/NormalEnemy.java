package bomberman.model.enemy;

import bomberman.model.Position;
import bomberman.model.enemy.movement.EnemyMovement;
import bomberman.model.map.GameMap;
import java.util.Objects;
import java.util.function.Predicate;

/** F05.2: setiap Normal Enemy ber-HP 1 dan bernilai 100 skor. */
public class NormalEnemy extends Enemy {
    public static final int INITIAL_HEALTH = 1;
    public static final int DEFEAT_SCORE = 100;
    public static final double DEFAULT_SPEED = 1.0;
    private final EnemyMovement movement;
    private double moveAccumulator;
    private volatile Predicate<Position> extraBlocked = p -> false;

    public NormalEnemy(Position spawn, EnemyMovement movement) {
        this(spawn, movement, DEFAULT_SPEED);
    }

    public NormalEnemy(Position spawn, EnemyMovement movement, double speed) {
        super(spawn, INITIAL_HEALTH, speed, DEFEAT_SCORE);
        this.movement = Objects.requireNonNull(movement);
    }

    public EnemyMovement getMovement() { return movement; }

    /**
     * ASUMSI INTEGRASI A/B: GameSystem memasok posisi bomb aktif, player,
     * dan enemy lain melalui predicate. Tidak perlu mengubah kelas GameMap.
     */
    public synchronized void setExtraBlocked(Predicate<Position> extraBlocked) {
        this.extraBlocked = Objects.requireNonNull(extraBlocked);
    }

    @Override
    public synchronized void update(double dt, GameMap map, Position playerPos) {
        validateDeltaTime(dt);
        Objects.requireNonNull(map);
        if (!active) {
            return;
        }
        // Deteksi harus diperbarui pada tiap tick, bukan hanya saat melangkah.
        movement.updateDetection(position, playerPos);
        if (dt == 0 || speed == 0) {
            return;
        }
        moveAccumulator += dt * speed;
        int steps = (int) Math.min(Math.floor(moveAccumulator + 1e-9), 10_000);
        for (int i = 0; i < steps && active; i++) {
            Position next = movement.nextPosition(position, playerPos, map, extraBlocked);
            if (next != null && map.isWalkable(next) && !extraBlocked.test(next)
                    && PathfinderDistance.isAdjacentOrSame(position, next)) {
                position = next;
            }
            moveAccumulator -= 1;
        }
        // ASUMSI INTEGRASI A: interval dt sangat besar dijalankan pada tick terpisah,
        // supaya satu update tidak memblokir game loop dalam waktu lama.
    }

    private static final class PathfinderDistance {
        private static boolean isAdjacentOrSame(Position first, Position second) {
            return Math.abs(first.row() - second.row()) + Math.abs(first.col() - second.col()) <= 1;
        }
    }
}
