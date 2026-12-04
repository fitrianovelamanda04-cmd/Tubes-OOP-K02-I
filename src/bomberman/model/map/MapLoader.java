package bomberman.model.map;

import bomberman.model.Position;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class MapLoader {
    private final TileFactory factory;

    public MapLoader(TileFactory factory) {
        this.factory = factory;
    }

    public GameMap load(Path path) throws MapException {
        return parse(path.getFileName().toString(), readLines(path));
    }

    // Bangun map dari daftar baris teks (dipakai load dan Map Maker)
    public GameMap parse(String name, List<String> lines) throws MapException {
        if (lines.isEmpty()) {
            throw new MapFormatException("Map kosong: " + name);
        }

        int cols = lines.get(0).length();
        for (int r = 0; r < lines.size(); r++) {
            if (lines.get(r).length() != cols) {
                throw new MapFormatException("Panjang baris " + (r + 1) + " ("
                    + lines.get(r).length() + ") berbeda dari baris pertama (" + cols + ")");
            }
        }

        GameMap map = new GameMap(name, lines.size(), cols);
        for (int r = 0; r < lines.size(); r++) {
            for (int c = 0; c < cols; c++) {
                char symbol = lines.get(r).charAt(c);
                Position p = new Position(r, c);
                map.setTile(p, factory.create(symbol, p));
                switch (symbol) {
                    case 'P' -> map.addPlayerSpawn(p);
                    case 'E' -> map.addEnemySpawn(p);
                    case 'C' -> map.addChaseSpawn(p);
                    case 'B' -> map.addBossSpawn(p);
                    case 'X' -> map.addExit(p);
                    default -> { }
                }
            }
        }
        return map;
    }

    private List<String> readLines(Path path) throws MapFormatException {
        try {
            List<String> result = new ArrayList<>();
            for (String line : Files.readAllLines(path)) {
                String trimmed = line.strip();
                if (!trimmed.isEmpty()) {
                    result.add(trimmed);
                }
            }
            return result;
        } catch (IOException e) {
            throw new MapFormatException("Gagal membaca file map: " + path, e);
        }
    }
}