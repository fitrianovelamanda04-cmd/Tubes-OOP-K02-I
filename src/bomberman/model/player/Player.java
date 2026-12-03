package bomberman.model.player;

import bomberman.model.BombType;
import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.bomb.Bomb;
import bomberman.model.powerup.PowerUpTarget;
import java.util.Objects;
import java.util.Optional;

/*
 * Menyimpan keadaan pemain dan aturan perubahan keadaan tersebut.
 *
 * Versi ini menangani:
 * - Posisi dan arah hadap.
 * - Nyawa.
 * - Penerimaan damage.
 * - Respawn dan waktu kebal.
 * - Kapasitas bom, jangkauan ledakan, dan jenis bom yang dipilih (F01, F02).
 * - Efek Power-Up lewat interface PowerUpTarget (F06).
 *
 * Efek Power-Up tidak di-reset saat respawn. Restart permainan
 * membuat objek Player baru, sehingga semua nilai kembali ke awal.
 *
 * Pemeriksaan map, input keyboard, dan tampilan GUI
 * ditangani oleh bagian lain.
 */
public class Player implements PowerUpTarget {
    // Konstanta aturan pemain (F01).
    private static final int INITIAL_LIVES = 3;
    private static final int MAX_LIVES = 5;

    private static final int INITIAL_BOMB_CAPACITY = 1;
    private static final int MAX_BOMB_CAPACITY = 3;

    private static final int INITIAL_BLAST_RANGE = Bomb.MIN_PLAYER_RANGE;
    private static final int MAX_BLAST_RANGE = Bomb.MAX_PLAYER_RANGE;

    /*
     * Kecepatan awal dalam tile/detik.
     * ASUMSI: angka 4.0 belum disepakati tim (kontrak bagian 8),
     * cukup ubah konstanta ini bila sudah ada keputusan.
     */
    public static final double BASE_SPEED = 4.0;

    // Speed Up: +50% kecepatan awal per level, maksimum 2 level (+100%).
    private static final double SPEED_BONUS_PER_LEVEL = 0.5;
    private static final int MAX_SPEED_LEVEL = 2;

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

    // Atribut bom dan Power-Up. Tidak berubah saat respawn.
    private int bombCapacity = INITIAL_BOMB_CAPACITY;
    private int activeBombs = 0;
    private int blastRange = INITIAL_BLAST_RANGE;
    private int speedLevel = 0;
    private boolean remoteUnlocked = false;
    private boolean bombKickUnlocked = true;
    private BombType selectedBombType = BombType.NORMAL;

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

    // ===== Bom (F01.2.5, F02) =====

    /*
     * Memilih jenis bom untuk pemasangan berikutnya.
     * Bom yang sudah terpasang tidak berubah jenisnya.
     *
     * Hasil:
     * - true  : jenis bom berhasil dipilih.
     * - false : Remote dipilih sebelum Remote Detonator diperoleh.
     */
    public boolean selectBombType(BombType type) {
        Objects.requireNonNull(type, "Jenis bom tidak boleh null.");

        if (!isBombTypeAvailable(type)) {
            return false;
        }

        selectedBombType = type;
        return true;
    }

    // Normal dan Pumped tersedia sejak awal; Remote butuh Remote Detonator.
    public boolean isBombTypeAvailable(BombType type) {
        Objects.requireNonNull(type, "Jenis bom tidak boleh null.");
        return type != BombType.REMOTE || remoteUnlocked;
    }

    /*
     * true jika pemain boleh memasang bom sekarang:
     * masih hidup, tidak menunggu respawn, dan kapasitas masih ada.
     * Pemeriksaan tile (sudah ada bom atau tidak) dilakukan GameWorld.
     */
    public boolean canPlaceBomb() {
        return isAlive() && !awaitingRespawn && activeBombs < bombCapacity;
    }

    /*
     * Memasang bom jenis terpilih di posisi pemain.
     *
     * Pembuatan bom dan penambahan activeBombs dilakukan dalam
     * satu method, sehingga kegagalan tidak menghabiskan kapasitas.
     * blastRange disalin saat ini, jadi Fire Up yang diambil
     * sesudahnya tidak mengubah bom ini.
     *
     * Hasil: bom baru, atau Optional kosong jika canPlaceBomb() false.
     * GameWorld lalu menyimpan bom tersebut di daftar bom aktif.
     */
    public Optional<Bomb> placeBomb() {
        if (!canPlaceBomb()) {
            return Optional.empty();
        }

        Bomb bomb = Bomb.create(selectedBombType, position, this, blastRange);
        activeBombs++;
        return Optional.of(bomb);
    }

    /*
     * Dipanggil GameWorld tepat sekali setelah Explosion
     * dari bom milik pemain ini selesai. Kapasitas kembali satu.
     */
    public void onBombFinished() {
        if (activeBombs == 0) {
            throw new IllegalStateException(
                    "Player tidak memiliki bom aktif.");
        }

        activeBombs--;
    }

    // ===== Efek Power-Up (PowerUpTarget, F06.2) =====

    // Bomb Up: kapasitas bom + 1, maksimum 3.
    @Override
    public void increaseBombCapacity() {
        bombCapacity = Math.min(MAX_BOMB_CAPACITY, bombCapacity + 1);
    }

    // Fire Up: jangkauan ledakan + 1, maksimum 5.
    @Override
    public void increaseBlastRange() {
        blastRange = Math.min(MAX_BLAST_RANGE, blastRange + 1);
    }

    // Speed Up: + 50% kecepatan awal, tambahan maksimum 100%.
    @Override
    public void increaseSpeed() {
        speedLevel = Math.min(MAX_SPEED_LEVEL, speedLevel + 1);
    }

    // Remote Detonator: Remote Bomb boleh dipilih.
    @Override
    public void unlockRemote() {
        remoteUnlocked = true;
    }

    /*
     * Heart: menambah satu nyawa.
     * Maksimum lima nyawa dan tidak menghidupkan pemain yang sudah mati.
     */
    @Override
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

    // true selama waktu kebal setelah respawn belum habis.
    public boolean isInvulnerable() {
        return invulnerabilityRemaining > 0.0;
    }

    // Getter untuk HUD dan GameWorld.
    public int getBombCapacity() {
        return bombCapacity;
    }

    public int getActiveBombs() {
        return activeBombs;
    }

    public int getBlastRange() {
        return blastRange;
    }

    // Kecepatan sekarang dalam tile/detik.
    public double getSpeed() {
        return BASE_SPEED * (1.0 + SPEED_BONUS_PER_LEVEL * speedLevel);
    }

    public boolean isRemoteUnlocked() {
        return remoteUnlocked;
    }

    public BombType getSelectedBombType() {
        return selectedBombType;
    }

    // ===== Mekanisme Bomb Kick (B02) =====

    public boolean canKickBomb() {
        return isAlive() && !awaitingRespawn && bombKickUnlocked;
    }

    public void unlockBombKick() {
        this.bombKickUnlocked = true;
    }
}
