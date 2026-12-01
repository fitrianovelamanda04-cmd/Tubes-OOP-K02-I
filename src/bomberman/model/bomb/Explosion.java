package bomberman.model.bomb;

import bomberman.model.BombType;
import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.PowerUpType;
import bomberman.model.map.Block;
import bomberman.model.map.DestructibleBlock;
import bomberman.model.map.GameMap;
import bomberman.model.map.Tile;
import bomberman.model.player.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/*
 * Ledakan hasil satu bom (F03).
 *
 * Saat dibuat, Explosion langsung:
 * 1. Menghitung area api: tengah + empat arah sejauh blastRange.
 * 2. Menghancurkan block yang terkena (lewat Block.onExplosion),
 *    lalu mencatatnya di destroyedBlocks.
 *
 * Setelah itu Explosion hanya menghitung mundur 0,5 detik.
 * GameWorld memakai getArea() untuk mengecek siapa yang terkena,
 * dan registerHit() agar satu target hanya kena sekali per ledakan.
 */
public class Explosion {
    // Lama ledakan dalam detik (F03).
    public static final double DURATION = 0.5;

    // Damage ke Player selalu 1 nyawa (F01, kontrak bagian 5).
    public static final int PLAYER_DAMAGE = 1;

    /*
     * Data block yang hancur oleh ledakan ini.
     * hiddenPowerUp diambil SEBELUM block dihapus dari map,
     * supaya bagian Power-Up bisa memunculkan item di posisi itu.
     */
    public record DestroyedBlock(Position position, Optional<PowerUpType> hiddenPowerUp) {
    }

    private final Position center;
    private final int blastRange;
    private final BombType bombType;
    private final int bossDamage;
    private final Player owner;

    // Sisa waktu ledakan dalam detik.
    private double duration = DURATION;
    private boolean active = true;

    // Tile yang terkena api. LinkedHashSet menjaga urutan dan mencegah duplikat.
    private final Set<Position> area;
    private final List<DestroyedBlock> destroyedBlocks;

    // Target yang sudah terkena ledakan ini (dibandingkan berdasarkan objek, bukan equals).
    private final Set<java.lang.Object> hitTargets = Collections.newSetFromMap(new IdentityHashMap<>());

    /*
     * Dibuat oleh Bomb.explode(). Data diambil dari bom sumber,
     * apa pun jenisnya (polymorphism). Konstruktor ini mengubah map:
     * block yang hancur diganti FloorTile.
     */
    Explosion(Bomb source, GameMap map) {
        Objects.requireNonNull(source, "Bom tidak boleh null.");
        Objects.requireNonNull(map, "Map tidak boleh null.");

        this.center = source.getPosition();
        this.blastRange = source.getBlastRange();
        this.bombType = source.getType();
        this.bossDamage = source.bossDamage();
        this.owner = source.getOwner();

        Set<Position> cells = new LinkedHashSet<>();
        List<DestroyedBlock> destroyed = new ArrayList<>();

        // Tile tengah (tempat bom) selalu terkena api.
        cells.add(center);

        for (Direction direction : Direction.values()) {
            spread(direction, map, cells, destroyed);
        }

        this.area = Collections.unmodifiableSet(cells);
        this.destroyedBlocks = Collections.unmodifiableList(destroyed);
    }

    /*
     * Merambatkan api ke satu arah, tile demi tile.
     *
     * Aturan berhenti (F03):
     * - Keluar map: berhenti.
     * - Block aktif (Indestructible, Destructible, Reinforced):
     *   berhenti, dan tile block TIDAK termasuk area api.
     *   Jika jenis bom bisa menghancurkannya, block dihapus dari map.
     *   Api tetap berhenti di situ walaupun block-nya sudah hilang.
     * - Tile lain yang menghalangi ledakan (mis. Gate CLOSED nanti): berhenti.
     * - Selain itu: tile masuk area api, lanjut ke tile berikutnya.
     */
    private void spread(Direction direction, GameMap map,
                        Set<Position> cells, List<DestroyedBlock> destroyed) {
        Position current = center;

        for (int step = 1; step <= blastRange; step++) {
            current = direction.step(current);

            if (!map.inBounds(current)) {
                return;
            }

            Tile tile = map.getTile(current);

            if (tile instanceof Block && ((Block) tile).isActive()) {
                Block block = (Block) tile;
                // Ambil power-up tersembunyi dulu, sebelum block diganti lantai.
                Optional<PowerUpType> hidden = Optional.empty();
                if (block instanceof DestructibleBlock) {
                    hidden = ((DestructibleBlock) block).hiddenPowerUp();
                }

                // onExplosion() bernilai true hanya pada penghancuran pertama.
                if (block.onExplosion(bombType)) {
                    map.removeBlock(current);
                    destroyed.add(new DestroyedBlock(current, hidden));
                }
                return;
            }

            if (tile.blocksExplosion()) {
                return;
            }

            cells.add(current);
        }
    }

    /*
     * Mengurangi sisa waktu ledakan. Dipanggil game loop sekali per tick.
     *
     * Catatan untuk GameWorld: ledakan yang selesai pada tick ini
     * tetap dicek hit-nya dulu, baru dibersihkan. Jadi delta besar
     * tidak membuat ledakan "terlewat" tanpa mengenai siapa pun.
     */
    public void update(double deltaTime) {
        if (!Double.isFinite(deltaTime) || deltaTime < 0) {
            throw new IllegalArgumentException(
                    "deltaTime harus finite dan tidak negatif.");
        }

        if (!active) {
            return;
        }

        duration -= deltaTime;
        if (duration <= Bomb.EPSILON) {
            duration = 0.0;
            active = false;
        }
    }

    // true jika posisi p berada di area api.
    public boolean covers(Position p) {
        return area.contains(p);
    }

    /*
     * Mencatat bahwa target terkena ledakan ini.
     * Hasil true hanya pada pemanggilan pertama untuk target yang sama,
     * sehingga satu ledakan memberi paling banyak satu hit per target.
     *
     * Contoh pemakaian di GameWorld:
     *   if (explosion.covers(player.getPosition()) && explosion.registerHit(player)) {
     *       player.takeDamage(Explosion.PLAYER_DAMAGE);
     *   }
     */
    public boolean registerHit(Object target) {
        Objects.requireNonNull(target, "Target tidak boleh null.");
        return hitTargets.add(target);
    }

    /*
     * Damage untuk boss yang sedang rentan, disalin dari bom sumber
     * (PumpedBomb 2, lainnya 1). Aturan kerentanan boss milik bagian C.
     */
    public int bossDamage() {
        return bossDamage;
    }

    public Position getCenter() {
        return center;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public BombType getBombType() {
        return bombType;
    }

    public Player getOwner() {
        return owner;
    }

    public double getDuration() {
        return duration;
    }

    public boolean isActive() {
        return active;
    }

    // Area api, hanya bisa dibaca (renderer menampilkannya sebagai '*').
    public Set<Position> getArea() {
        return area;
    }

    // Block yang hancur oleh ledakan ini, untuk drop power-up.
    public List<DestroyedBlock> getDestroyedBlocks() {
        return destroyedBlocks;
    }
}