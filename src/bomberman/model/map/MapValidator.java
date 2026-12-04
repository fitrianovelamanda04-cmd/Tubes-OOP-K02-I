package bomberman.model.map;

import bomberman.model.BombType;
import bomberman.model.Position;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MapValidator {
    public static final int EXPECTED_ROWS = 10;
    public static final int EXPECTED_COLS = 14;
    public static final int EXPECTED_ENEMY_SPAWNS = 5;

    private static final int[][] DIRS = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    
    public void validate(GameMap map) throws InvalidMapException {
        List<String> errors = new ArrayList<>();
        checkSize(map, errors);
        boolean countsOk = checkSpawnCounts(map, errors);
        checkRequiredBlocks(map, errors);
        boolean tilesOk = checkSpawnTiles(map, errors);
        if (countsOk && tilesOk) {
            checkConnectivity(map, errors);
        }
        if (!errors.isEmpty()) {
            throw new InvalidMapException(errors);
        }
    }

    private void checkSize(GameMap map, List<String> errors) {
        if (map.rows() != EXPECTED_ROWS || map.cols() != EXPECTED_COLS) {
            errors.add("Ukuran map harus " + EXPECTED_COLS + " x " + EXPECTED_ROWS
                + " tile, ditemukan " + map.cols() + " x " + map.rows());
        }
    }

    private boolean checkSpawnCounts(GameMap map, List<String> errors) {
        boolean ok = expectCount("titik spawn Player (P)", map.playerSpawns().size(), 1, errors);
        ok &= expectCount("titik spawn Normal Enemy (E/C)", map.enemySpawns().size(), EXPECTED_ENEMY_SPAWNS, errors);
        ok &= expectCount("titik spawn Boss (B)", map.bossSpawns().size(), 1, errors);
        ok &= expectCount("pintu keluar (X)", map.exits().size(), 1, errors);
        return ok;
    }

    private boolean expectCount(String label, int actual, int expected, List<String> errors) {
        if (actual != expected) {
            errors.add("Map harus punya " + expected + " " + label + ", ditemukan " + actual);
            return false;
        }
        return true;
    }

    private void checkRequiredBlocks(GameMap map, List<String> errors) {
        boolean hasIndestructible = false;
        boolean hasDestructible = false;
        for (int r = 0; r < map.rows(); r++) {
            for (int c = 0; c < map.cols(); c++) {
                Tile tile = map.getTile(new Position(r, c));
                hasIndestructible |= tile instanceof IndestructibleBlock;
                hasDestructible |= tile instanceof DestructibleBlock;
            }
        }
        if (!hasIndestructible) {
            errors.add("Map harus punya minimal satu Indestructible Block (#)");
        }
        if (!hasDestructible) {
            errors.add("Map harus punya minimal satu Destructible Block (D)");
        }
    }

    private boolean checkSpawnTiles(GameMap map, List<String> errors) {
        Set<Position> seen = new HashSet<>();
        boolean ok = checkPositions("Player", map.playerSpawns(), map, seen, errors);
        ok &= checkPositions("Normal Enemy", map.enemySpawns(), map, seen, errors);
        ok &= checkPositions("Boss", map.bossSpawns(), map, seen, errors);
        ok &= checkPositions("Pintu keluar", map.exits(), map, seen, errors);
        return ok;
    }

    private boolean checkPositions(String label, List<Position> positions, GameMap map,
                                   Set<Position> seen, List<String> errors) {
        boolean ok = true;
        for (Position p : positions) {
            if (!map.isWalkable(p)) {
                errors.add(label + " ada di tile yang tidak bisa dilewati " + at(p));
                ok = false;
            }
            if (!seen.add(p)) {
                errors.add(label + " menempati posisi yang sama dengan titik lain " + at(p));
                ok = false;
            }
        }
        return ok;
    }

    private void checkConnectivity(GameMap map, List<String> errors) {
        Set<Position> reachable = reachableFrom(map, map.playerSpawns().get(0));

        if (!reachable.contains(map.bossSpawns().get(0))) {
            errors.add("Boss tidak bisa dicapai dari spawn Player " + at(map.bossSpawns().get(0)));
        }
        if (!reachable.contains(map.exits().get(0))) {
            errors.add("Pintu keluar tidak bisa dicapai dari spawn Player " + at(map.exits().get(0)));
        }
        for (Position enemy : map.enemySpawns()) {
            if (!reachable.contains(enemy)) {
                errors.add("Normal Enemy tidak bisa dijangkau Player " + at(enemy));
            }
        }
    }

    private Set<Position> reachableFrom(GameMap map, Position start) {
        Set<Position> visited = new HashSet<>();
        Deque<Position> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            for (int[] d : DIRS) {
                Position next = cur.plus(d[0], d[1]);
                if (map.inBounds(next) && !visited.contains(next) && canPassForPath(map.getTile(next))) {
                    visited.add(next);
                    queue.add(next);
                }
            }
        }
        return visited;
    }

    private boolean canPassForPath(Tile tile) {
        if (tile instanceof Block block) {
            if (!block.isActive()) {
                return true;
            }
            for (BombType type : BombType.values()) {
                if (block.isDestructibleBy(type)) {
                    return true;
                }
            }
            return false;
        }
        return tile.isWalkable();
    }

    private static String at(Position p) {
        return "(baris " + (p.row() + 1) + ", kolom " + (p.col() + 1) + ")";
    }
}