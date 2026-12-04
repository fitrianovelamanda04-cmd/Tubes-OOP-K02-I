package bomberman.model.enemy.movement;

import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.function.Predicate;

public interface EnemyMovement {
    Position nextPosition(Position current, Position target, GameMap map);

    default void updateDetection(Position current, Position target) { }

    default Position nextPosition(Position current, Position target, GameMap map,
                                  Predicate<Position> extraBlocked) {
        Position proposed = nextPosition(current, target, map);
        if (extraBlocked != null && extraBlocked.test(proposed)) {
            return current;
        }
        return proposed;
    }
}
