package bomberman.model.enemy.movement;

import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/** F05.2: perpindahan PATROL/CHASE berdasarkan jarak 3 tile. */
public class ChaseMovement implements EnemyMovement {
    public static final int DEFAULT_DETECTION_RANGE = 3;
    private final List<Position> patrolRoute;
    private int routeIndex;
    private final int detectionRange;
    private volatile ChaseState state = ChaseState.PATROL;

    public ChaseMovement(List<Position> patrolRoute) {
        this(patrolRoute, DEFAULT_DETECTION_RANGE);
    }

    public ChaseMovement(List<Position> patrolRoute, int detectionRange) {
        Objects.requireNonNull(patrolRoute);
        if (patrolRoute.isEmpty() || detectionRange <= 0) {
            throw new IllegalArgumentException("Route patrol dan detection range wajib valid");
        }
        this.patrolRoute = new ArrayList<>();
        for (int i = 0; i < patrolRoute.size(); i++) {
            this.patrolRoute.add(Objects.requireNonNull(patrolRoute.get(i)));
        }
        this.detectionRange = detectionRange;
    }

    public ChaseState getState() { return state; }
    public int getDetectionRange() { return detectionRange; }
    public List<Position> getPatrolRoute() { return Collections.unmodifiableList(patrolRoute); }

    @Override
    public void updateDetection(Position current, Position target) {
        Objects.requireNonNull(current);
        // F05.2: status berubah ketika player masuk/keluar jarak deteksi,
        // bukan hanya ketika musuh sudah waktunya melangkah.
        // ASUMSI INTEGRASI C: jarak 3 tile menggunakan Manhattan distance.
        boolean detected = target != null && Pathfinder.manhattan(current, target) <= detectionRange;
        ChaseState nextState = detected ? ChaseState.CHASE : ChaseState.PATROL;
        if (state == ChaseState.CHASE && nextState == ChaseState.PATROL) {
            // Pilih waypoint saat transisi saja, agar tidak bolak-balik tiap tick.
            routeIndex = nearestWaypoint(current);
        }
        state = nextState;
    }

    @Override
    public Position nextPosition(Position current, Position target, GameMap map) {
        return nextPosition(current, target, map, p -> false);
    }

    @Override
    public Position nextPosition(Position current, Position target, GameMap map,
                                 Predicate<Position> extraBlocked) {
        Objects.requireNonNull(current);
        Objects.requireNonNull(map);
        // Juga mendukung pemanggilan strategi secara langsung tanpa NormalEnemy.
        updateDetection(current, target);
        if (state == ChaseState.CHASE) {
            return Pathfinder.stepToward(current, target, map, extraBlocked);
        }
        if (current.equals(patrolRoute.get(routeIndex))) {
            routeIndex = (routeIndex + 1) % patrolRoute.size();
        }
        return Pathfinder.stepToward(current, patrolRoute.get(routeIndex), map, extraBlocked);
    }

    private int nearestWaypoint(Position current) {
        int nearest = routeIndex;
        int best = Pathfinder.manhattan(current, patrolRoute.get(routeIndex));
        for (int i = 0; i < patrolRoute.size(); i++) {
            int distance = Pathfinder.manhattan(current, patrolRoute.get(i));
            if (distance < best) {
                best = distance;
                nearest = i;
            }
        }
        return nearest;

    }
}
