package bomberman.model.enemy.movement;

import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

public class PatrolMovement implements EnemyMovement {
    private final List<Position> route;
    private int routeIndex;

    public PatrolMovement(List<Position> route) {
        Objects.requireNonNull(route);
        if (route.isEmpty()) {
            throw new IllegalArgumentException("Route patrol tidak boleh kosong");
        }
        this.route = List.copyOf(route);
    }

    public List<Position> getRoute() { return route; }
    public int getRouteIndex() { return routeIndex; }

    @Override
    public Position nextPosition(Position current, Position target, GameMap map) {
        return nextPosition(current, target, map, p -> false);
    }

    @Override
    public Position nextPosition(Position current, Position target, GameMap map,
                                 Predicate<Position> extraBlocked) {
        Objects.requireNonNull(current);
        Objects.requireNonNull(map);
        if (current.equals(route.get(routeIndex))) {
            routeIndex = (routeIndex + 1) % route.size();
        }
        return Pathfinder.stepToward(current, route.get(routeIndex), map, extraBlocked);
    }
}
