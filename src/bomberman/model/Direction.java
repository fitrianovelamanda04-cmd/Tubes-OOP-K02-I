package bomberman.model;

import java.util.Objects;

/**
 * Empat arah gerak yang dipakai bersama oleh Player (B) dan Enemy/Boss (C).
 * Ini satu-satunya enum Direction di proyek; jangan membuat salinan di package lain.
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

    /** Posisi satu tile ke arah ini. Tidak memeriksa penghalang. */
    public Position step(Position p) {
        Objects.requireNonNull(p, "Posisi tidak boleh null.");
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