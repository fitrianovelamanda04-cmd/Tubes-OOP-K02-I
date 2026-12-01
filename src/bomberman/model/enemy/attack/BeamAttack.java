package bomberman.model.enemy.attack;

import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.LinkedHashSet;
import java.util.Set;

/** F05.3.4: sinar pada baris/kolom player saat warning dimulai; berhenti di Block. */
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
            // ASUMSI INTEGRASI C: sinar kedua memakai garis tetangga +1 jika valid,
            // atau -1 pada tepi map. Orientasi didasarkan pada arah hadap saat warning.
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
        // ASUMSI GEOMETRI C: beam dipancarkan dari proyeksi posisi Hades ke
        // baris/kolom target yang dikunci saat WARNING, lalu merambat di kedua
        // arah sampai Block. Ini mempertahankan garis melewati posisi player
        // pada arena terbuka tanpa membuat serangan muncul di belakang Block.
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
