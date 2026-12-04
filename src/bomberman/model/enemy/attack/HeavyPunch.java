package bomberman.model.enemy.attack;

import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.Set;

public final class HeavyPunch implements AttackPattern {
    @Override
    public Set<Position> affectedTiles(Position origin, Position target, Direction facing,
                                       int phase, GameMap map) {
        Set<Position> result = AttackGeometry.line(origin, facing, 3, map);
        if (phase >= 2 && result.size() == 3) {
            Position tip = origin;
            for (int i = 0; i < 3; i++) {
                tip = facing.step(tip);
            }
            AttackGeometry.addIfClear(result, map, AttackGeometry.leftOf(facing).step(tip));
            AttackGeometry.addIfClear(result, map, AttackGeometry.rightOf(facing).step(tip));
        }
        return result;
    }

    @Override public double durationSeconds(int phase) { return 1.0; }
    @Override public boolean opensVulnerability() { return true; }
}
