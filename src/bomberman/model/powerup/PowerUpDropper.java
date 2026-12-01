package bomberman.model.powerup;

import bomberman.model.Position;
import bomberman.model.PowerUpType;
import bomberman.model.bomb.Explosion.DestroyedBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/*
 * Menentukan Power-Up yang muncul dari Destructible Block yang hancur (F06.3).
 *
 * Aturan:
 * - Block yang menyimpan Power-Up tersembunyi selalu menjatuhkan item itu
 *   (dipakai untuk Remote Detonator yang dijamin ada di map).
 * - Block tanpa item tersembunyi: peluang 30%, lalu pilih tepat satu
 *   jenis secara acak dari semua jenis Power-Up.
 * - Satu block menghasilkan paling banyak satu Power-Up.
 */
public class PowerUpDropper {
    public static final double DROP_CHANCE = 0.30;

    private static final PowerUpType[] TYPES = PowerUpType.values();

    private final Random random;

    // Untuk permainan biasa.
    public PowerUpDropper() {
        this(new Random());
    }

    // Untuk pengujian: Random dengan hasil yang bisa diatur.
    public PowerUpDropper(Random random) {
        this.random = Objects.requireNonNull(random, "Random tidak boleh null.");
    }

    /*
     * Mengubah daftar block yang hancur dari Explosion.getDestroyedBlocks()
     * menjadi daftar Power-Up yang muncul. Urutannya mengikuti urutan block.
     */
    public List<PowerUp> dropFrom(List<DestroyedBlock> destroyedBlocks) {
        Objects.requireNonNull(destroyedBlocks, "Daftar block tidak boleh null.");

        List<PowerUp> drops = new ArrayList<>();
        for (DestroyedBlock block : destroyedBlocks) {
            drop(block.position(), block.hiddenPowerUp()).ifPresent(drops::add);
        }
        return drops;
    }

    // Hasil untuk satu block: item tersembunyi, hasil undian, atau kosong.
    public Optional<PowerUp> drop(Position position, Optional<PowerUpType> hidden) {
        Objects.requireNonNull(position, "Posisi tidak boleh null.");
        Objects.requireNonNull(hidden, "Optional tidak boleh null.");

        if (hidden.isPresent()) {
            return Optional.of(PowerUp.create(hidden.get(), position));
        }

        if (random.nextDouble() >= DROP_CHANCE) {
            return Optional.empty();
        }

        PowerUpType type = TYPES[random.nextInt(TYPES.length)];
        return Optional.of(PowerUp.create(type, position));
    }
}