package bomberman.model.enemy.attack;

import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.LinkedHashSet;
import java.util.Set;

/** F05.3.4: hantaman 3 tile di depan, pada fase 2 menjadi bentuk T. */
public final class HeavyPunch implements AttackPattern {
    @Override
    public Set<Position> affectedTiles(Position origin, Position target, Direction facing,
                                       int phase, GameMap map) {
        Set<Position> result = new LinkedHashSet<>(AttackGeometry.line(origin, facing, 3, map));
        if (phase >= 2 && result.size() == 3) {
            // F05.3.4: dua sayap T berada di samping tile KETIGA, bukan
            // pada tile terakhir yang terjangkau setelah jalur terhalang Block.
            // Tanpa tiga tile lurus yang terbuka, batang serangan terpotong
            // dan T di ujung tidak boleh bergeser mendekati boss.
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
