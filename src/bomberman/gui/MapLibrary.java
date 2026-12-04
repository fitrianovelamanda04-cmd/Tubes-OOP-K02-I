package bomberman.gui;

import bomberman.model.environment.RedMountainTiles;
import bomberman.model.map.InvalidMapException;
import bomberman.model.map.MapEditor;
import bomberman.model.map.MapException;
import bomberman.model.map.TileFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Daftar map yang bisa dimainkan dari GUI: map bawaan dan map buatan di config/custom
 * (folder yang sama dengan Map Maker versi terminal). Setiap map dibaca dan divalidasi lewat
 * MapEditor, jadi aturannya sama dengan saat game dimulai.
 */
final class MapLibrary {
    static final String DEFAULT_MAP = "config/red-mountain.txt";
    static final Path CUSTOM_DIR = Path.of("config", "custom");

    /** Satu map: lines berisi grid (null jika file tidak bisa dibaca), error null berarti valid. */
    record Entry(String path, String name, List<String> lines, String error) {
        boolean valid() {
            return error == null;
        }

        boolean builtIn() {
            return DEFAULT_MAP.equals(path);
        }
    }

    private MapLibrary() { }

    static TileFactory factory() {
        TileFactory factory = new TileFactory();
        RedMountainTiles.registerOn(factory);
        return factory;
    }

    static MapEditor newEditor() {
        return new MapEditor(factory());
    }

    /** Map bawaan lebih dulu, lalu map buatan urut nama. */
    static List<Entry> list() {
        List<Entry> result = new ArrayList<>();
        result.add(read(DEFAULT_MAP));
        if (Files.isDirectory(CUSTOM_DIR)) {
            try (Stream<Path> files = Files.list(CUSTOM_DIR)) {
                files.filter(f -> f.toString().endsWith(".txt"))
                        .map(f -> f.toString().replace('\\', '/'))
                        .sorted()
                        .forEach(p -> result.add(read(p)));
            } catch (IOException e) {
                // folder tidak bisa dibaca: tampilkan map bawaan saja
            }
        }
        return result;
    }

    static Entry read(String path) {
        String name = displayName(path);
        MapEditor editor = newEditor();
        try {
            editor.load(Path.of(path));
        } catch (MapException e) {
            return new Entry(path, name, null, e.getMessage());
        }
        List<String> lines = editor.lines();
        try {
            editor.validate();
            return new Entry(path, name, lines, null);
        } catch (InvalidMapException e) {
            return new Entry(path, name, lines, e.errors().isEmpty() ? e.getMessage() : String.join("; ", e.errors()));
        } catch (MapException e) {
            return new Entry(path, name, lines, e.getMessage());
        }
    }

    static String displayName(String path) {
        if (DEFAULT_MAP.equals(path)) {
            return "Red Mountain";
        }
        String file = Path.of(path).getFileName().toString();
        return file.endsWith(".txt") ? file.substring(0, file.length() - 4) : file;
    }

    /** Nama file yang boleh dipakai (sama dengan aturan Map Maker terminal). */
    static boolean validName(String name) {
        return name != null && name.matches("[A-Za-z0-9_-]+");
    }

    static Path pathFor(String name) {
        return CUSTOM_DIR.resolve(name + ".txt");
    }
}
