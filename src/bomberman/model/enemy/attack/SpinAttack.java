package bomberman.model.enemy.attack;

import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.LinkedHashSet;
import java.util.Set;

/** F05.3.4: 8 tile tetangga, membesar menjadi radius 2 (24 tile). */
public final class SpinAttack implements AttackPattern {
    @Override
    public Set<Position> affectedTiles(Position origin, Position target, Direction facing,
                                       int phase, GameMap map) {
        // ASUMSI INTEGRASI C: radius 2 berarti Chebyshev (persegi 5x5), bukan lingkaran Euclidean.
        int radius = phase >= 2 ? 2 : 1;
        Set<Position> result = new LinkedHashSet<>();
        for (int row = -radius; row <= radius; row++) {
            for (int col = -radius; col <= radius; col++) {
                if (row == 0 && col == 0) {
                    continue;
                }
                AttackGeometry.addIfClear(result, map, origin.plus(row, col));
            }
        }
        return result;
    }

    @Override public double durationSeconds(int phase) { return 1.0; }
    @Override public boolean opensVulnerability() { return true; }
}
