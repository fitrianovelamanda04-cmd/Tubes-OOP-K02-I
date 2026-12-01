package bomberman.model.enemy.movement;

import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/** F05.2: patrol mengikuti urutan waypoint yang ditentukan. */
public class PatrolMovement implements EnemyMovement {
    private final List<Position> route;
    private int routeIndex;

    public PatrolMovement(List<Position> route) {
        Objects.requireNonNull(route);
        if (route.isEmpty()) {
            throw new IllegalArgumentException("Route patrol tidak boleh kosong");
        }
        this.route = new ArrayList<>();
        for (int i = 0; i < route.size(); i++) {
            this.route.add(Objects.requireNonNull(route.get(i), "waypoint tidak boleh null"));
        }
        this.routeIndex = 0;
    }

    public List<Position> getRoute() { return Collections.unmodifiableList(route); }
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
