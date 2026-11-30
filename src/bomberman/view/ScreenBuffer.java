package bomberman.view;

public final class ScreenBuffer {

    public record Cell(char ch, AnsiColor color) {
        static final Cell EMPTY = new Cell(' ', AnsiColor.DEFAULT);
    }

    private final int rows;
    private final int cols;
    private final Cell[][] cells;

    public ScreenBuffer(int rows, int cols) {
        if (rows <= 0 || cols <= 0) {
            throw new IllegalArgumentException("Ukuran buffer harus positif");
        }
        this.rows = rows;
        this.cols = cols;
        this.cells = new Cell[rows][cols];
        for (Cell[] row : cells) {
            java.util.Arrays.fill(row, Cell.EMPTY);
        }
    }

    public int rows() { return rows; }
    public int cols() { return cols; }

    public Cell get(int row, int col) {
        return cells[row][col];
    }

    public void put(int row, int col, char ch, AnsiColor color) {
        if (row >= 0 && row < rows && col >= 0 && col < cols) {
            cells[row][col] = new Cell(ch, color);
        }
    }

    public void putText(int row, int col, String text, AnsiColor color) {
        for (int i = 0; i < text.length(); i++) {
            put(row, col + i, text.charAt(i), color);
        }
    }

    public String toPlainText() {
        StringBuilder sb = new StringBuilder();
        for (Cell[] row : cells) {
            StringBuilder line = new StringBuilder();
            for (Cell c : row) {
                line.append(c.ch());
            }
            sb.append(line.toString().stripTrailing()).append('\n');
        }
        return sb.toString();
    }
}