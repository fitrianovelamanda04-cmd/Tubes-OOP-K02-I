package bomberman.model.bomb;

import bomberman.model.BombType;
import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.map.GameMap;
import bomberman.model.player.Player;
import java.util.Objects;

/*
 * Kelas (abstract) untuk semua bom (F02).
 *
 * Bagian yang SAMA untuk semua jenis bom ditulis di sini:
 * posisi, pemilik, fuse, status aktif, dan meledak.
 * Bagian yang BERBEDA ditentukan subclass lewat method abstract:
 * - getType()                  : jenis bom
 * - fuseSeconds()              : lama fuse
 * - calculateBlastRange(range) : jangkauan ledakan
 * Subclass juga boleh meng-override usesFuse(), canBeDetonated(),
 * dan bossDamage() jika perilakunya beda dari bawaan.
 *
 * Subclass: NormalBomb, PumpedBomb, RemoteBomb.
 * Kode lain (Explosion, ChainReaction, GameWorld) cukup memakai tipe Bomb,
 * tanpa if/switch per jenis. Itulah polymorphism.
 *
 * Siklus hidup bom:
 * 1. Dibuat saat Player memasang bom (active = true).
 * 2. update(deltaTime) mengurangi fuse. Saat fuse habis, bom "terpicu".
 *    Bom tanpa fuse (Remote) terpicu lewat trigger().
 * 3. explode(map) menghasilkan tepat satu Explosion, lalu bom tidak aktif.
 */
public abstract class Bomb {
    // Batas blastRange milik player (F01): 1 sampai 5.
    public static final int MIN_PLAYER_RANGE = 1;
    public static final int MAX_PLAYER_RANGE = 5;

    // Toleransi pembulatan double, mis. 3.0 - 2.9 - 0.1 tidak tepat 0.
    static final double EPSILON = 1e-9;

    private Position position;
    private Direction slideDirection = null;
    private double slideTimer = 0.0;
    public static final double SLIDE_STEP_INTERVAL = 0.08;
    private final Player owner;

    // Jangkauan efektif bom ini, dihitung sekali saat bom dipasang.
    private final int blastRange;

    // Sisa waktu sebelum meledak (detik).
    private double fuseTime;

    // true selama bom masih ada di map dan belum meledak.
    private boolean active = true;

    // true jika bom sudah harus meledak (fuse habis, detonate, atau chain).
    private boolean triggered = false;

    /*
     * KONSTRUKTOR
     *
     * playerBlastRange adalah blastRange milik player SAAT bom dipasang.
     * Nilainya disalin, sehingga Fire Up yang diambil sesudahnya
     * tidak mengubah jangkauan bom yang sudah terpasang.
     */
    protected Bomb(Position position, Player owner, int playerBlastRange) {
        this.position = Objects.requireNonNull(position, "Posisi tidak boleh null.");
        this.owner = Objects.requireNonNull(owner, "Pemilik bom tidak boleh null.");

        if (playerBlastRange < MIN_PLAYER_RANGE || playerBlastRange > MAX_PLAYER_RANGE) {
            throw new IllegalArgumentException(
                    "blastRange player harus 1 sampai 5.");
        }

        this.blastRange = calculateBlastRange(playerBlastRange);
        this.fuseTime = fuseSeconds();
    }

    /*
     * Membuat bom sesuai jenis yang sedang dipilih player.
     * Hanya di sini ada switch per jenis; setelah dibuat,
     * semua kode lain cukup memakai tipe Bomb.
     */
    public static Bomb create(BombType type, Position position, Player owner, int playerBlastRange) {
        Objects.requireNonNull(type, "Jenis bom tidak boleh null.");
        switch (type) {
            case NORMAL:
                return new NormalBomb(position, owner, playerBlastRange);
            case PUMPED:
                return new PumpedBomb(position, owner, playerBlastRange);
            case REMOTE:
                return new RemoteBomb(position, owner, playerBlastRange);
            default:
                throw new IllegalArgumentException("Jenis bom tidak dikenal: " + type);
        }
    }

    // ===== Method WAJIB =====

    // Jenis bom. juga dipakai Block.onExplosion(BombType) milik bagian D.
    public abstract BombType getType();

    // Lama fuse dalam detik.
    protected abstract double fuseSeconds();

    // Jangkauan ledakan berdasarkan blastRange player.
    protected abstract int calculateBlastRange(int playerBlastRange);

    // ===== Method dengan perilaku bawaan, boleh di-override =====

    // true jika bom meledak otomatis saat fuse habis.
    protected boolean usesFuse() {
        return true;
    }

    // true jika bom bisa dipicu lewat perintah DETONATE.
    public boolean canBeDetonated() {
        return false;
    }

    // Damage ke boss yang sedang rentan. Bawaan 1 (Normal dan Remote).
    public int bossDamage() {
        return 1;
    }

    // ===== Perilaku yang sama untuk semua bom =====

    /*
     * Memperbarui fuse berdasarkan waktu yang berlalu (detik).
     * Dipanggil game loop sekali per tick.
     */
    public void update(double deltaTime) {
        if (!Double.isFinite(deltaTime) || deltaTime < 0) {
            throw new IllegalArgumentException(
                    "deltaTime harus finite dan tidak negatif.");
        }

        // Bom yang sudah meledak, sudah terpicu, atau tanpa fuse tidak dihitung.
        if (!active || triggered || !usesFuse()) {
            return;
        }

        fuseTime -= deltaTime;
        if (fuseTime <= EPSILON) {
            fuseTime = 0.0;
            triggered = true;
        }
    }

    /*
     * Memicu bom agar meledak pada pemrosesan ledakan berikutnya.
     * Dipakai untuk perintah DETONATE dan chain reaction (F02.3).
     * Memanggil berkali-kali tetap aman.
     */
    public void trigger() {
        if (active) {
            triggered = true;
        }
    }

    // true jika bom masih aktif dan sudah waktunya meledak.
    public boolean isReadyToExplode() {
        return active && triggered;
    }

    /*
     * Meledakkan bom dan menghasilkan Explosion.
     * Bom langsung menjadi tidak aktif, sehingga satu bom
     * hanya bisa menghasilkan satu Explosion (F02.3).
     */
    public Explosion explode(GameMap map) {
        Objects.requireNonNull(map, "Map tidak boleh null.");

        if (!active) {
            throw new IllegalStateException("Bom ini sudah meledak.");
        }

        active = false;
        triggered = false;
        return new Explosion(this, map);
    }

    // true jika bom berada di posisi tersebut dan masih aktif (menghalangi gerak).
    public boolean occupies(Position p) {
        return active && position.equals(p);
    }

    public Position getPosition() {
        return position;
    }

    public Player getOwner() {
        return owner;
    }

    public int getBlastRange() {
        return blastRange;
    }

    // Sisa fuse dalam detik. Untuk bom tanpa fuse nilainya tak hingga.
    public double getFuseTime() {
        return fuseTime;
    }

    public boolean isActive() {
        return active;
    }

        // ===== Mekanisme Bomb Kick (B02) =====

    public void kick(Direction direction) {
        if (active && !triggered && direction != null) {
            this.slideDirection = direction;
            this.slideTimer = 0.0;
        }
    }

    public void stopSliding() {
        this.slideDirection = null;
        this.slideTimer = 0.0;
    }

    public boolean isSliding() {
        return active && !triggered && slideDirection != null;
    }

    public Direction getSlideDirection() {
        return slideDirection;
    }

    public boolean advanceSlideTimer(double deltaTime) {
        if (!isSliding()) {
            return false;
        }
        slideTimer += deltaTime;
        if (slideTimer >= SLIDE_STEP_INTERVAL) {
            slideTimer -= SLIDE_STEP_INTERVAL;
            return true;
        }
        return false;
    }

    public void setPosition(Position newPosition) {
    this.position = Objects.requireNonNull(newPosition, "Posisi tidak boleh null.");
    }
}