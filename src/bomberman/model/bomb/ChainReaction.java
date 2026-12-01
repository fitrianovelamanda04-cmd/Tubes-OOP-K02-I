package bomberman.model.bomb;

import bomberman.model.map.GameMap;
import bomberman.model.player.Player;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/*
 * Memproses semua bom yang siap meledak dalam satu tick,
 * termasuk rantai ledakan (chain reaction, F02.3 dan F03).
 *
 * Cara kerja (antrean, bukan rekursi):
 * 1. Masukkan semua bom yang sudah terpicu ke antrean.
 * 2. Ambil satu bom, ledakkan, dapat satu Explosion.
 * 3. Bom aktif lain yang berada di area Explosion itu ikut dipicu
 *    dan dimasukkan ke antrean.
 * 4. Ulangi sampai antrean kosong atau batas per tick tercapai.
 *
 * Bom yang sudah meledak menjadi tidak aktif, jadi tidak mungkin
 * diproses dua kali. Jika batas tercapai, bom sisanya tetap
 * berstatus terpicu dan diproses pada tick berikutnya (tidak dibuang).
 */
public final class ChainReaction {
    /*
     * Batas ledakan per tick agar permainan tidak macet (F03).
     * ASUMSI: 32 sudah jauh di atas jumlah bom yang mungkin ada
     * (kapasitas maksimum 3 per player).
     */
    public static final int MAX_EXPLOSIONS_PER_TICK = 32;

    private ChainReaction() {
    }

    /*
     * Meledakkan semua bom yang siap, beserta rantainya.
     * bombs adalah daftar bom milik GameWorld; bom yang meledak
     * menjadi tidak aktif, lalu GameWorld yang menghapusnya dari daftar.
     *
     * @return daftar Explosion baru dari tick ini
     */
    public static List<Explosion> resolve(Collection<Bomb> bombs, GameMap map) {
        Objects.requireNonNull(bombs, "Daftar bom tidak boleh null.");
        Objects.requireNonNull(map, "Map tidak boleh null.");

        Deque<Bomb> queue = new ArrayDeque<>();
        for (Bomb bomb : bombs) {
            if (bomb.isReadyToExplode()) {
                queue.add(bomb);
            }
        }

        List<Explosion> explosions = new ArrayList<>();

        while (!queue.isEmpty() && explosions.size() < MAX_EXPLOSIONS_PER_TICK) {
            Bomb bomb = queue.poll();

            // Bisa saja bom sudah meledak lebih dulu lewat jalur lain.
            if (!bomb.isReadyToExplode()) {
                continue;
            }

            Explosion explosion = bomb.explode(map);
            explosions.add(explosion);

            // Picu bom lain yang terkena api ledakan ini.
            for (Bomb other : bombs) {
                if (other.isActive() && !other.isReadyToExplode()
                        && explosion.covers(other.getPosition())) {
                    other.trigger();
                    queue.add(other);
                }
            }
        }

        return explosions;
    }

    /*
     * Perintah DETONATE (F02.3.3): memicu semua bom aktif milik owner
     * yang bisa di-detonate (saat ini hanya RemoteBomb).
     * Bom baru benar-benar meledak saat resolve() dipanggil.
     *
     * @return jumlah bom yang dipicu; 0 berarti aksi gagal
     */
    public static int detonateRemote(Collection<Bomb> bombs, Player owner) {
        Objects.requireNonNull(bombs, "Daftar bom tidak boleh null.");
        Objects.requireNonNull(owner, "Pemilik tidak boleh null.");

        int count = 0;
        for (Bomb bomb : bombs) {
            if (bomb.isActive() && bomb.canBeDetonated() && bomb.getOwner() == owner
                    && !bomb.isReadyToExplode()) {
                bomb.trigger();
                count++;
            }
        }
        return count;
    }
}