package bomberman.model.powerup;

import bomberman.model.Position;
import bomberman.model.PowerUpType;
import bomberman.model.powerup.type.BombUp;
import bomberman.model.powerup.type.FireUp;
import bomberman.model.powerup.type.Heart;
import bomberman.model.powerup.type.RemoteDetonator;
import bomberman.model.powerup.type.SpeedUp;
import java.util.Objects;

/*
 * Item Power-Up di map (F06).
 *
 * Kelas abstrak: setiap jenis Power-Up adalah subclass
 * yang menentukan efeknya sendiri di applyEffect().
 * Kode lain cukup memanggil collect() tanpa tahu jenisnya.
 */
public abstract class PowerUp {
    private final Position position;

    // true selama item masih ada di map dan belum diambil.
    private boolean active = true;

    protected PowerUp(Position position) {
        this.position = Objects.requireNonNull(position, "Posisi tidak boleh null.");
    }

    /*
     * Membuat Power-Up sesuai jenisnya.
     * Hanya di sini ada switch per jenis.
     */
    public static PowerUp create(PowerUpType type, Position position) {
        Objects.requireNonNull(type, "Jenis Power-Up tidak boleh null.");
        switch (type) {
            case BOMB_UP:
                return new BombUp(position);
            case FIRE_UP:
                return new FireUp(position);
            case SPEED_UP:
                return new SpeedUp(position);
            case REMOTE_DETONATOR:
                return new RemoteDetonator(position);
            case HEART:
                return new Heart(position);
            default:
                throw new IllegalArgumentException("Jenis Power-Up tidak dikenal: " + type);
        }
    }

    // ===== Method WAJIB untuk subclass =====

    public abstract PowerUpType getType();

    // Efek khusus jenis ini ke penerima.
    protected abstract void applyEffect(PowerUpTarget target);

    // ===== Perilaku yang sama untuk semua Power-Up =====

    /*
     * Dipanggil saat player memasuki tile Power-Up.
     * Efek diterapkan tepat sekali, lalu item menjadi tidak aktif
     * (harus dihapus dari map oleh pemanggil).
     *
     * Item tetap terambil walaupun atribut player sudah maksimum;
     * dalam kasus itu efeknya tidak menambah apa pun.
     */
    public final void collect(PowerUpTarget target) {
        Objects.requireNonNull(target, "Penerima Power-Up tidak boleh null.");

        if (!active) {
            throw new IllegalStateException("Power-Up ini sudah diambil.");
        }

        active = false;
        applyEffect(target);
    }

    public Position getPosition() {
        return position;
    }

    public boolean isActive() {
        return active;
    }
}