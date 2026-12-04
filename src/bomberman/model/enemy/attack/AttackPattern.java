package bomberman.model.enemy.attack;

import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.Set;

public interface AttackPattern {

    default boolean canUse(Position origin, Position target, Direction facing, int phase, GameMap map) {
        return target != null && affectedTiles(origin, target, facing, phase, map).contains(target);
    }

    Set<Position> affectedTiles(Position origin, Position target, Direction facing,
                                int phase, GameMap map);

    double durationSeconds(int phase);

    boolean opensVulnerability();
}
