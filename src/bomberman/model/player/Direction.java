package bomberman.model.player;

import bomberman.model.Position;
import java.util.Objects;

/*
 * Menyimpan empat arah gerak beserta perubahan koordinatnya.
 *
 * Koordinat memakai baris (row) dan kolom (col):
 * - Atas  : baris berkurang.
 * - Bawah : baris bertambah.
 * - Kiri  : kolom berkurang.
 * - Kanan : kolom bertambah.
 *
 * Direction menghitung posisi tujuan.
 * Posisi pemain yang sebenarnya tetap disimpan oleh Player.
 */
public enum Direction {
    UP(-1, 0),
    DOWN(1, 0),
    LEFT(0, -1),
    RIGHT(0, 1);

    // Perubahan baris dan kolom untuk arah ini.
    // final berarti nilainya tidak berubah setelah diinisialisasi.
    private final int deltaRow;
    private final int deltaCol;

    /*
     * Constructor enum.
     * Contoh: UP(-1, 0) mengisi deltaRow = -1 dan deltaCol = 0.
     */
    Direction(int deltaRow, int deltaCol) {
        this.deltaRow = deltaRow;
        this.deltaCol = deltaCol;
    }

    /*
     * Menghasilkan posisi baru, satu tile dari posisi current.
     *
     * Contoh:
     * UP.nextPosition(new Position(3, 2))
     * menghasilkan Position(2, 2).
     *
     * Method ini tidak memindahkan Player dan tidak memeriksa penghalang.
     */
    public Position nextPosition(Position current) {
        // Menolak null agar perhitungan selalu memiliki posisi awal.
        Objects.requireNonNull(current, "Posisi tidak boleh null.");

        // plus() menghasilkan objek Position baru.
        return current.plus(deltaRow, deltaCol);
    }
}