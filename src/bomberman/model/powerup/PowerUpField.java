package bomberman.model.powerup;
 
import bomberman.model.Position;
import bomberman.model.PowerUpType;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
 
/*
 * Menyimpan semua Power-Up yang sedang ada di map.
 *
 * Satu tile berisi paling banyak satu Power-Up, sehingga
 * disimpan dalam Map dengan kunci Position.
 * Dipakai oleh GameWorld (A): menambah item hasil ledakan,
 * memanggil collectAt() saat player masuk tile, dan clear() saat restart.
 * Renderer cukup membaca getAll().
 */
public class PowerUpField {
    // LinkedHashMap: urutan tetap sesuai urutan item ditambahkan.
    private final Map<Position, PowerUp> powerUps = new LinkedHashMap<>();
 
    /*
     * Menaruh Power-Up di map.
     * false jika tile sudah berisi Power-Up lain (item baru diabaikan).
     */
    public boolean add(PowerUp powerUp) {
        Objects.requireNonNull(powerUp, "Power-Up tidak boleh null.");
 
        if (!powerUp.isActive()) {
            throw new IllegalArgumentException("Power-Up yang sudah diambil tidak bisa ditaruh lagi.");
        }
 
        return powerUps.putIfAbsent(powerUp.getPosition(), powerUp) == null;
    }
 
    // Menaruh banyak Power-Up sekaligus. Hasil: jumlah yang berhasil ditaruh.
    public int addAll(Collection<? extends PowerUp> items) {
        Objects.requireNonNull(items, "Daftar Power-Up tidak boleh null.");
 
        int added = 0;
        for (PowerUp item : items) {
            if (add(item)) {
                added++;
            }
        }
        return added;
    }
 
    /*
     * Dipanggil saat player memasuki tile.
     * Jika ada Power-Up: efek diterapkan, item dihapus dari map,
     * dan jenisnya dikembalikan (misalnya untuk pesan/HUD).
     * Jika tidak ada: Optional kosong.
     */
    public Optional<PowerUpType> collectAt(Position position, PowerUpTarget target) {
        Objects.requireNonNull(position, "Posisi tidak boleh null.");
        Objects.requireNonNull(target, "Penerima Power-Up tidak boleh null.");
 
        PowerUp powerUp = powerUps.remove(position);
        if (powerUp == null) {
            return Optional.empty();
        }
 
        powerUp.collect(target);
        return Optional.of(powerUp.getType());
    }
 
    public Optional<PowerUp> getAt(Position position) {
        return Optional.ofNullable(powerUps.get(position));
    }
 
    public boolean hasPowerUpAt(Position position) {
        return powerUps.containsKey(position);
    }
 
    // Daftar baca-saja untuk renderer.
    public Collection<PowerUp> getAll() {
        return Collections.unmodifiableCollection(powerUps.values());
    }
 
    public int size() {
        return powerUps.size();
    }
 
    // Menghapus semua Power-Up, dipakai saat restart.
    public void clear() {
        powerUps.clear();
    }
}
 