package bomberman.model.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Editor map untuk fitur Map Maker (B03). Menyimpan grid karakter,
 * lalu memakai MapLoader dan MapValidator yang sama dengan game.
 * Posisi memakai indeks 0, tampilan ke pemain memakai 1.
 */
public class MapEditor {
    
    public static final String SYMBOLS = "#DR.HPECBX";

    private final int rows = MapValidator.EXPECTED_ROWS;
    private final int cols = MapValidator.EXPECTED_COLS;
    private final char[][] grid = new char[rows][cols];
    private final TileFactory factory;

    public MapEditor(TileFactory factory) {
        this.factory = factory;
        clear();
    }

    public int rows() { return rows; }
    public int cols() { return cols; }
    public char get(int r, int c) { return grid[r][c]; }

    // Map baru: pinggir tembok, dalamnya lantai kosong
    public void clear() {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                boolean edge = r == 0 || c == 0 || r == rows - 1 || c == cols - 1;
                grid[r][c] = edge ? '#' : '.';
            }
        }
    }

    public void set(int r, int c, char symbol) throws MapFormatException {
        checkCell(r, c);
        checkSymbol(symbol);
        grid[r][c] = symbol;
    }

    public void fill(int r1, int c1, int r2, int c2, char symbol) throws MapFormatException {
        checkCell(r1, c1);
        checkCell(r2, c2);
        checkSymbol(symbol);
        for (int r = Math.min(r1, r2); r <= Math.max(r1, r2); r++) {
            for (int c = Math.min(c1, c2); c <= Math.max(c1, c2); c++) {
                grid[r][c] = symbol;
            }
        }
    }

    public List<String> lines() {
        List<String> result = new ArrayList<>();
        for (char[] row : grid) {
            result.add(new String(row));
        }
        return result;
    }

    // Validasi dengan aturan yang sama seperti game
    public void validate() throws MapException {
        GameMap map = new MapLoader(factory).parse("editor", lines());
        new MapValidator().validate(map);
    }

    // Hanya map valid yang disimpan
    public void save(Path path) throws MapException {
        validate();
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            Files.write(path, lines());
        } catch (IOException e) {
            throw new MapFormatException("Gagal menyimpan map: " + path, e);
        }
    }

    // Muat file map ke editor 
    public void load(Path path) throws MapException {
        List<String> lines = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(path)) {
                if (!line.isBlank()) {
                    lines.add(line.strip());
                }
            }
        } catch (IOException e) {
            throw new MapFormatException("Gagal membaca map: " + path, e);
        }
        if (lines.size() != rows) {
            throw new MapFormatException("Map harus " + rows + " baris, ditemukan " + lines.size());
        }
        char[][] loaded = new char[rows][cols];
        for (int r = 0; r < rows; r++) {
            if (lines.get(r).length() != cols) {
                throw new MapFormatException("Baris " + (r + 1) + " harus " + cols + " karakter");
            }
            for (int c = 0; c < cols; c++) {
                checkSymbol(lines.get(r).charAt(c));
                loaded[r][c] = lines.get(r).charAt(c);
            }
        }
        for (int r = 0; r < rows; r++) {
            grid[r] = loaded[r];
        }
    }

    private void checkCell(int r, int c) throws MapFormatException {
        if (r < 0 || r >= rows || c < 0 || c >= cols) {
            throw new MapFormatException("Posisi di luar map (baris 1-" + rows + ", kolom 1-" + cols + ")");
        }
    }

    private void checkSymbol(char symbol) throws MapFormatException {
        if (SYMBOLS.indexOf(symbol) < 0) {
            throw new MapFormatException("Simbol '" + symbol + "' tidak dikenal. Pilih salah satu: " + SYMBOLS);
        }
    }
}