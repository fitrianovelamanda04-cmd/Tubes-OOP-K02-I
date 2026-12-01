package bomberman.model.enemy.attack;

import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.map.Block;
import bomberman.model.map.GameMap;
import java.util.LinkedHashSet;
import java.util.Set;

/** Helper internal untuk menghitung tile bahaya dan berhenti pada Block. */
final class AttackGeometry {
    private AttackGeometry() { }

    static boolean valid(GameMap map, Position p) {
        return map.inBounds(p) && !(map.getTile(p) instanceof Block b && b.isActive());
    }

    static void addIfClear(Set<Position> result, GameMap map, Position p) {
        if (valid(map, p)) {
            result.add(p);
        }
    }

    static Position step(Position p, Direction d) {
        return d.step(p);
    }

    static Direction leftOf(Direction d) {
        return switch (d) {
            case UP -> Direction.LEFT;
            case DOWN -> Direction.RIGHT;
            case LEFT -> Direction.DOWN;
            case RIGHT -> Direction.UP;
        };
    }

    static Direction rightOf(Direction d) {
        return switch (d) {
            case UP -> Direction.RIGHT;
            case DOWN -> Direction.LEFT;
            case LEFT -> Direction.UP;
            case RIGHT -> Direction.DOWN;
        };
    }

    static Set<Position> line(Position origin, Direction direction, int length, GameMap map) {
        Set<Position> result = new LinkedHashSet<>();
        Position current = origin;
        for (int i = 0; i < length; i++) {
            current = step(current, direction);
            if (!valid(map, current)) {
                break;
            }
            result.add(current);
        }
        return result;
    }

    static void expandFromTarget(Set<Position> area, Position target, Direction direction, GameMap map) {
        if (!valid(map, target)) {
            return;
        }
        area.add(target);
        Position cursor = target;
        while (true) {
            cursor = direction.step(cursor);
            if (!valid(map, cursor)) {
                break;
            }
            area.add(cursor);
        }
    }
}
