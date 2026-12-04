package bomberman.model.enemy.attack;

import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.LinkedHashSet;
import java.util.Set;

public final class GroundSlam implements AttackPattern {
    @Override
    public Set<Position> affectedTiles(Position origin, Position target, Direction facing,
                                       int phase, GameMap map) {
        Set<Position> result = new LinkedHashSet<>();
        int depth = phase >= 2 ? 4 : 3;
        for (int lateral = -1; lateral <= 1; lateral++) {
            Direction side = lateral < 0 ? AttackGeometry.leftOf(facing)
                    : AttackGeometry.rightOf(facing);
            Position start = lateral == 0 ? origin : side.step(origin);
            result.addAll(AttackGeometry.line(start, facing, depth, map));
        }
        return result;
    }

    @Override public double durationSeconds(int phase) { return 1.5; }
    @Override public boolean opensVulnerability() { return false; }
}
