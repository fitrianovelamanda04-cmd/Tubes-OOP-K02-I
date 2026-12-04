package bomberman;

import bomberman.model.environment.RedMountainTiles;
import bomberman.model.map.InvalidMapException;
import bomberman.model.map.MapEditor;
import bomberman.model.map.MapException;
import bomberman.model.map.MapFormatException;
import bomberman.model.map.TileFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Stream;

// Tampilan CLI untuk Map Maker (B03). Perintah diketik lalu ENTER.
public class MapMakerMenu {
    private static final Path CUSTOM_DIR = Path.of("config", "custom");
    private static final String DEFAULT_MAP = "config/red-mountain.txt";

    private final Scanner scanner;
    private final MapEditor editor;

    public MapMakerMenu(Scanner scanner) {
        this.scanner = scanner;
        TileFactory factory = new TileFactory();
        RedMountainTiles.registerOn(factory);
        this.editor = new MapEditor(factory);
    }

    public void run() {
        printHelp();
        boolean running = true;
        while (running) {
            show();
            System.out.print("map> ");
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) {
                continue;
            }
            try {
                running = handle(line.split("\\s+"));
            } catch (InvalidMapException e) {
                System.out.println("Map belum valid:");
                for (String err : e.errors()) {
                    System.out.println(" - " + err);
                }
            } catch (MapException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (NumberFormatException e) {
                System.out.println("Baris dan kolom harus berupa angka.");
            }
        }
    }

    // false kalau pemain keluar dari editor
    private boolean handle(String[] p) throws MapException {
        switch (p[0].toLowerCase()) {
            case "set" -> {
                if (p.length != 4) {
                    System.out.println("Format: set <baris> <kolom> <simbol>");
                } else {
                    editor.set(num(p[1]) - 1, num(p[2]) - 1, p[3].charAt(0));
                }
            }
            case "fill" -> {
                if (p.length != 6) {
                    System.out.println("Format: fill <baris1> <kolom1> <baris2> <kolom2> <simbol>");
                } else {
                    editor.fill(num(p[1]) - 1, num(p[2]) - 1, num(p[3]) - 1, num(p[4]) - 1, p[5].charAt(0));
                }
            }
            case "check" -> {
                editor.validate();
                System.out.println("Map valid, bisa dimainkan.");
            }
            case "save" -> {
                if (p.length != 2) {
                    System.out.println("Format: save <nama>");
                } else {
                    Path path = pathFor(p[1]);
                    editor.save(path);
                    System.out.println("Map disimpan di " + path);
                }
            }
            case "load" -> {
                if (p.length != 2) {
                    System.out.println("Format: load <nama>");
                } else {
                    editor.load(pathFor(p[1]));
                    System.out.println("Map dimuat.");
                }
            }
            case "new" -> editor.clear();
            case "list" -> {
                List<String> maps = customMaps();
                System.out.println(maps.isEmpty() ? "Belum ada map buatan." : String.join("\n", maps));
            }
            case "help" -> printHelp();
            case "exit" -> {
                return false;
            }
            default -> System.out.println("Perintah tidak dikenal. Ketik help.");
        }
        return true;
    }

    // Pilih map yang akan dimainkan, null kalau batal
    public String pickMap() {
        List<String> paths = new ArrayList<>();
        paths.add(DEFAULT_MAP);
        paths.addAll(customMaps());
        for (int i = 0; i < paths.size(); i++) {
            System.out.println((i + 1) + ". " + paths.get(i));
        }
        System.out.print("Pilih map (0 = batal): ");
        try {
            int n = Integer.parseInt(scanner.nextLine().trim());
            return (n >= 1 && n <= paths.size()) ? paths.get(n - 1) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private List<String> customMaps() {
        if (!Files.isDirectory(CUSTOM_DIR)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(CUSTOM_DIR)) {
            return files.filter(f -> f.toString().endsWith(".txt"))
                .map(f -> f.toString().replace('\\', '/'))
                .sorted()
                .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    private Path pathFor(String name) throws MapFormatException {
        if (!name.matches("[A-Za-z0-9_-]+")) {
            throw new MapFormatException("Nama hanya boleh huruf, angka, - dan _");
        }
        return CUSTOM_DIR.resolve(name + ".txt");
    }

    private int num(String s) {
        return Integer.parseInt(s);
    }

    private void show() {
        System.out.println();
        System.out.print("    ");
        for (int c = 0; c < editor.cols(); c++) {
            System.out.printf("%-2d", c + 1);
        }
        System.out.println();
        for (int r = 0; r < editor.rows(); r++) {
            System.out.printf("%2d  ", r + 1);
            for (int c = 0; c < editor.cols(); c++) {
                System.out.print(editor.get(r, c) + " ");
            }
            System.out.println();
        }
    }

    private void printHelp() {
        System.out.println("\n--- MAP MAKER ---");
        System.out.println("Simbol: # tembok  D blok hancur  R blok kuat  . lantai  H lava");
        System.out.println("        P player  E patrol  C chase (E + C harus 5)  B boss  X pintu keluar");
        System.out.println("Perintah:");
        System.out.println("  set <baris> <kolom> <simbol>");
        System.out.println("  fill <baris1> <kolom1> <baris2> <kolom2> <simbol>");
        System.out.println("  check | save <nama> | load <nama> | list | new | help | exit");
        System.out.println("Power-up tersembunyi di blok D dibagikan otomatis saat game dimulai.");
    }
}