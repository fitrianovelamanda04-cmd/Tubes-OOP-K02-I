package bomberman.model.enemy.movement;

import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.function.Predicate;

/** Strategi langkah Normal Enemy, satu langkah grid per pemanggilan (F05.2). */
public interface EnemyMovement {
    Position nextPosition(Position current, Position target, GameMap map);

    /**
     * Dijalankan setiap update game, terlepas dari apakah waktu untuk satu
     * langkah telah tercapai. Strategi Patrol tidak perlu bereaksi.
     */
    default void updateDetection(Position current, Position target) { }

    /**
     * ASUMSI INTEGRASI A/B: game loop dapat memberikan predicate untuk obstacle
     * dinamis (bomb aktif, player, enemy lain) yang belum disediakan GameMap.
     * Default cukup untuk implementasi yang belum mengurus occupancy dinamis.
     */
    default Position nextPosition(Position current, Position target, GameMap map,
                                  Predicate<Position> extraBlocked) {
        Position proposed = nextPosition(current, target, map);
        if (extraBlocked != null && extraBlocked.test(proposed)) {
            return current;
        }
        return proposed;
    }
}
