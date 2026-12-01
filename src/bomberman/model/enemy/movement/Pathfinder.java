package bomberman.model.enemy.movement;

import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;

/** BFS 4-arah; memilih tepat satu langkah terpendek tanpa teleport. */
public final class Pathfinder {
    private static final int[][] DELTAS = {{-1, 0}, {0, 1}, {1, 0}, {0, -1}};
    private Pathfinder() { }

    public static Position stepToward(Position current, Position destination,
                                      GameMap map, Predicate<Position> extraBlocked) {
        Objects.requireNonNull(current);
        Objects.requireNonNull(destination);
        Objects.requireNonNull(map);
        if (current.equals(destination) || !map.inBounds(current)
                || !map.inBounds(destination) || !map.isWalkable(destination)) {
            return current;
        }
        Predicate<Position> blocked = extraBlocked == null ? p -> false : extraBlocked;
        Queue<Position> queue = new ArrayDeque<>();
        Set<Position> visited = new HashSet<>();
        Map<Position, Position> previous = new HashMap<>();
        queue.add(current);
        visited.add(current);

        // ASUMSI INTEGRASI A/B: tile player bisa ditandai occupied. Dalam kasus
        // itu, Chase Enemy tetap harus mendekati tile legal terdekat, bukan diam
        // karena BFS tidak dapat memasukkan tile tujuan ke visited.
        Position bestReachable = current;
        int bestDistance = manhattan(current, destination);
        while (!queue.isEmpty()) {
            Position p = queue.remove();
            int distance = manhattan(p, destination);
            if (distance < bestDistance) {
                bestDistance = distance;
                bestReachable = p;
            }
            if (p.equals(destination)) {
                bestReachable = destination;
                break;
            }
            for (int i = 0; i < DELTAS.length; i++) {
                Position candidate = p.plus(DELTAS[i][0], DELTAS[i][1]);
                if (map.isWalkable(candidate) && !blocked.test(candidate) && visited.add(candidate)) {
                    previous.put(candidate, p);
                    queue.add(candidate);
                }
            }
        }
        if (bestReachable.equals(current)) {
            return current;
        }
        Position step = bestReachable;
        while (previous.containsKey(step) && !previous.get(step).equals(current)) {
            step = previous.get(step);
        }
        return previous.containsKey(step) ? step : current;
    }

    public static int manhattan(Position a, Position b) {
        return Math.abs(a.row() - b.row()) + Math.abs(a.col() - b.col());
    }
}
