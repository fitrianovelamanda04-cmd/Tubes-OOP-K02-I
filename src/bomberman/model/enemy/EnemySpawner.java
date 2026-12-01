package bomberman.model.enemy;

import bomberman.model.Position;
import bomberman.model.enemy.movement.ChaseMovement;
import bomberman.model.enemy.movement.PatrolMovement;
import bomberman.model.map.GameMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Pembuatan 5 Normal Enemy dan 1 Hades berdasarkan titik spawn map (F00.3). */
public final class EnemySpawner {
    private EnemySpawner() { }

    public static List<Enemy> spawn(GameMap map) {
        Objects.requireNonNull(map);
        if (map.enemySpawns().size() != 5 || map.bossSpawns().size() != 1) {
            throw new IllegalArgumentException("Harus terdapat 5 spawn Normal Enemy dan 1 spawn Hades");
        }
        List<Enemy> enemies = new ArrayList<>();
        for (int i = 0; i < map.enemySpawns().size(); i++) {
            Position spawn = map.enemySpawns().get(i);
            // ASUMSI INTEGRASI C: 3 Patrol dan 2 Chase, rute berupa dua waypoint
            // di sekitar spawn jika ada ruang. Spesifikasi membebaskan komposisi.
            List<Position> route = routeFor(map, spawn);
            if (i < 3) {
                enemies.add(new NormalEnemy(spawn, new PatrolMovement(route)));
            } else {
                enemies.add(new NormalEnemy(spawn, new ChaseMovement(route)));
            }
        }
        enemies.add(new Hades(map.bossSpawns().get(0)));
        return enemies;
    }

    private static List<Position> routeFor(GameMap map, Position spawn) {
        List<Position> route = new ArrayList<>();
        route.add(spawn);
        Position[] candidates = {spawn.plus(0, 1), spawn.plus(1, 0),
                spawn.plus(0, -1), spawn.plus(-1, 0)};
        for (int i = 0; i < candidates.length; i++) {
            if (map.isWalkable(candidates[i])) {
                route.add(candidates[i]);
                break;
            }
        }
        return route;
    }
}
