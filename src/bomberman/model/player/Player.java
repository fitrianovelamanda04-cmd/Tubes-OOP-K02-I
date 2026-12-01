package bomberman.model.player;

import bomberman.model.Position;
import bomberman.model.Direction;
import java.util.Objects;

/*
 * Menyimpan keadaan pemain dan aturan perubahan keadaan tersebut.
 *
 * Versi ini menangani:
 * - Posisi dan arah hadap.
 * - Nyawa.
 * - Penerimaan damage.
 * - Respawn dan waktu kebal.
 *
 * Pemeriksaan map, input keyboard, dan tampilan GUI
 * ditangani oleh bagian lain.
 */
public class Player {
    // Konstanta aturan pemain.
    private static final int INITIAL_LIVES = 3;
    private static final int MAX_LIVES = 5;

    // Durasi kekebalan setelah respawn, dalam detik.
    private static final double RESPAWN_INVULNERABILITY = 1.5;

    /*
     * Semua atribut dibuat private agar perubahan keadaan
     * harus melalui method yang menjaga aturan pemain.
     */
    private Position position;
    private Direction direction;
    private int lives = INITIAL_LIVES;

    // Jika bernilai 0, waktu kebal telah habis.
    private double invulnerabilityRemaining = 0.0;

    /*
     * true jika pemain kehilangan nyawa tetapi masih hidup
     * dan sedang menunggu penempatan ulang oleh Core.
     */
    private boolean awaitingRespawn = false;

    /* 
     * KONSTRUKTOR
     *
     * Membuat pemain dengan posisi dan arah awal dari pemanggil.
     * Posisi awal harus sudah dipastikan valid oleh Core.
     */
    public Player(Position initialPosition, Direction initialDirection) {
        position = Objects.requireNonNull(
                initialPosition, "Posisi tidak boleh null.");

        direction = Objects.requireNonNull(
                initialDirection, "Arah tidak boleh null.");
    }

    /*
     * Memindahkan pemain satu tile ke salah satu dari empat arah.
     *
     * Sebelum memanggil method ini, GameWorld harus memeriksa:
     * - Apakah waktunya pemain boleh bergerak.
     * - Batas map dan tile penghalang.
     * - Enemy, boss, dan bom yang menghalangi.
     */
    public void moveTo(Position destination) {
        Objects.requireNonNull(destination, "Tujuan tidak boleh null.");

        // Pemain yang mati atau menunggu respawn tidak dapat bergerak.
        if (!isAlive() || awaitingRespawn) {
            return;
        }

        // Tujuan sama dengan posisi sekarang: tidak ada perubahan.
        if (position.equals(destination)) {
            return;
        }

        /*
         * Cari arah yang menghasilkan posisi tujuan.
         * Cara ini sekaligus membatasi gerakan menjadi satu tile
         * ke atas, bawah, kiri, atau kanan.
         */
        for (Direction candidate : Direction.values()) {
            if (candidate.step(position).equals(destination)) {
                position = destination;
                direction = candidate;
                return;
            }
        }

        // Menolak perpindahan diagonal atau lompatan beberapa tile.
        throw new IllegalArgumentException(
                "Player hanya dapat bergerak satu tile ke empat arah.");
    }

    /*
     * Menerapkan kehilangan satu nyawa.
     *
     * Hasil:
     * - true  : damage diterima dan nyawa berkurang.
     * - false : damage ditolak karena pemain tidak rentan.
     *
     * Sesuai kontrak Player, pemanggil menggunakan takeDamage(1).
     */
    public boolean takeDamage(int damage) {
        if (damage != 1) {
            throw new IllegalArgumentException(
                    "Damage ke Player harus 1 nyawa.");
        }

        if (!isVulnerable()) {
            return false;
        }

        lives--;

        /*
         * Jika masih hidup, tunggu respawn.
         * Jika nyawa habis, pemain tetap mati dan tidak menunggu respawn.
         */
        awaitingRespawn = isAlive();

        return true;
    }

    /*
     * Menempatkan kembali pemain setelah kehilangan nyawa.
     *
     * GameWorld memilih posisi yang aman terlebih dahulu.
     * Method ini menerapkan posisi tersebut dan memberi kekebalan.
     */
    public void respawn(Position destination) {
        Objects.requireNonNull(
                destination, "Posisi respawn tidak boleh null.");

        // Mencegah respawn tanpa kehilangan nyawa atau setelah mati.
        if (!awaitingRespawn) {
            throw new IllegalStateException(
                    "Player tidak sedang menunggu respawn.");
        }

        position = destination;
        awaitingRespawn = false;
        invulnerabilityRemaining = RESPAWN_INVULNERABILITY;
    }

    /*
     * Memperbarui timer pemain berdasarkan waktu permainan yang berlalu.
     * deltaTime memakai satuan detik.
     *
     * Contoh: update(0.5) mengurangi waktu kebal sebanyak 0,5 detik.
     * Method ini dipanggil game loop; tidak menunggu atau membuat thread.
     */
    public void update(double deltaTime) {
        // Menolak nilai negatif, NaN, dan tak hingga.
        if (!Double.isFinite(deltaTime) || deltaTime < 0) {
            throw new IllegalArgumentException(
                    "deltaTime harus finite dan tidak negatif.");
        }

        // Math.max memastikan sisa waktu tidak turun di bawah 0.
        invulnerabilityRemaining =
                Math.max(0.0, invulnerabilityRemaining - deltaTime);
    }

    /*
     * Menambah satu nyawa, misalnya ketika mengambil Heart.
     * Maksimum lima nyawa dan tidak menghidupkan pemain yang sudah mati.
     */
    public void addLife() {
        if (isAlive()) {
            lives = Math.min(MAX_LIVES, lives + 1);
        }
    }

    // Pemain dianggap hidup selama masih memiliki nyawa.
    public boolean isAlive() {
        return lives > 0;
    }

    /*
     * Pemain dapat menerima damage jika:
     * - Masih hidup.
     * - Tidak sedang menunggu respawn.
     * - Waktu kebalnya telah habis.
     */
    public boolean isVulnerable() {
        return isAlive()
                && !awaitingRespawn
                && invulnerabilityRemaining == 0.0;
    }

    // Dipakai Core untuk mengetahui kapan harus mengatur respawn.
    public boolean needsRespawn() {
        return awaitingRespawn;
    }

    /*
     * Getter menyediakan akses baca untuk Core atau renderer GUI.
     * Position adalah record immutable, sehingga koordinat objek
     * yang dikembalikan tidak dapat diubah langsung oleh pemanggil.
     */
    public Position getPosition() {
        return position;
    }

    public Direction getDirection() {
        return direction;
    }

    public int getLives() {
        return lives;
    }
}