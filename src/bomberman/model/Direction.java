package bomberman.model;

/**
 * ASUMSI INTEGRASI A/B: arah dipakai bersama oleh Player dan Enemy.
 * File ini bersifat sementara karena branch yang diberikan belum menyediakan Direction.
 * Jika anggota A/B sudah membuat enum Direction, gunakan milik kelompok dan hapus
 * versi ini agar tidak ada dua kelas dengan nama yang sama.
 */
public enum Direction {
    UP(-1, 0), DOWN(1, 0), LEFT(0, -1), RIGHT(0, 1);

    private final int deltaRow;
    private final int deltaCol;

    Direction(int deltaRow, int deltaCol) {
        this.deltaRow = deltaRow;
        this.deltaCol = deltaCol;
    }

    public int deltaRow() { return deltaRow; }
    public int deltaCol() { return deltaCol; }

    public Position step(Position p) {
        return p.plus(deltaRow, deltaCol);
    }

    /**
     * Arah hadap disimpulkan dari selisih terbesar terhadap target.
     * ASUMSI INTEGRASI C: jika selisih seimbang, sumbu vertikal didahulukan.
     */
    public static Direction towards(Position origin, Position target, Direction fallback) {
        int row = target.row() - origin.row();
        int col = target.col() - origin.col();
        if (row == 0 && col == 0) {
            return fallback;
        }
        if (Math.abs(row) >= Math.abs(col)) {
            return row < 0 ? UP : DOWN;
        }
        return col < 0 ? LEFT : RIGHT;
    }
}
