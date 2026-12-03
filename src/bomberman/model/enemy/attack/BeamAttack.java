package bomberman.model.enemy.attack;

import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.LinkedHashSet;
import java.util.Set;

public final class BeamAttack implements AttackPattern {
    @Override
    public Set<Position> affectedTiles(Position origin, Position target, Direction facing,
                                       int phase, GameMap map) {
        Set<Position> result = new LinkedHashSet<>();
        if (target == null || !AttackGeometry.valid(map, target)) {
            return result;
        }
        boolean horizontal = facing == Direction.LEFT || facing == Direction.RIGHT;
        addBeamLine(result, target, horizontal, map, origin);
        if (phase >= 2) {
            Position adjacent;
            if (horizontal) {
                int next = target.row() + 1 < map.rows() ? target.row() + 1 : target.row() - 1;
                adjacent = new Position(next, target.col());
            } else {
                int next = target.col() + 1 < map.cols() ? target.col() + 1 : target.col() - 1;
                adjacent = new Position(target.row(), next);
            }
            if (map.inBounds(adjacent)) {
                addBeamLine(result, adjacent, horizontal, map, origin);
            }
        }
        return result;
    }

    private void addBeamLine(Set<Position> result, Position targetLine, boolean horizontal,
                             GameMap map, Position origin) {
        Position source = horizontal
                ? new Position(targetLine.row(), origin.col())
                : new Position(origin.row(), targetLine.col());
        if (!AttackGeometry.valid(map, source)) {
            return;
        }
        if (horizontal) {
            AttackGeometry.expandFromTarget(result, source, Direction.LEFT, map);
            AttackGeometry.expandFromTarget(result, source, Direction.RIGHT, map);
        } else {
            AttackGeometry.expandFromTarget(result, source, Direction.UP, map);
            AttackGeometry.expandFromTarget(result, source, Direction.DOWN, map);
        }
    }

    @Override public double durationSeconds(int phase) { return 1.0; }
    @Override public boolean opensVulnerability() { return false; }
}
