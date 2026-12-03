package bomberman.model.enemy;

import bomberman.model.Position;
import bomberman.model.enemy.movement.EnemyMovement;
import bomberman.model.enemy.movement.ChaseMovement;
import bomberman.model.enemy.movement.Pathfinder;
import bomberman.model.map.GameMap;
import java.util.Objects;
import java.util.function.Predicate;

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
    public boolean isChaseEnemy() { return movement instanceof ChaseMovement; }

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
        movement.updateDetection(position, playerPos);
        if (dt == 0 || speed == 0) {
            return;
        }
        moveAccumulator += dt * speed;
        int steps = (int) Math.min(Math.floor(moveAccumulator + 1e-9), 10_000);
        for (int i = 0; i < steps && active; i++) {
            Position next = movement.nextPosition(position, playerPos, map, extraBlocked);
            if (next != null && map.isWalkable(next) && !extraBlocked.test(next)
                    && Pathfinder.manhattan(position, next) <= 1) {
                position = next;
            }
            moveAccumulator -= 1;
        }
    }

}
