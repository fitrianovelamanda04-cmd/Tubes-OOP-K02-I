package bomberman.model.powerup;

import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.PowerUpType;
import bomberman.model.bomb.Bomb;
import bomberman.model.bomb.Explosion;
import bomberman.model.bomb.NormalBomb;
import bomberman.model.map.DestructibleBlock;
import bomberman.model.map.FloorTile;
import bomberman.model.map.GameMap;
import bomberman.model.player.Player;
import bomberman.model.powerup.type.*;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/*
 * Pengujian sederhana tanpa framework.
 * Jalankan dengan main(); program berhenti dengan error jika ada yang gagal.
 */
public class PowerUpTest {
    private static int passed = 0;

    public static void main(String[] args) {
        factoryDanPolymorphism();
        efekSetiapJenis();
        hanyaBisaDiambilSekali();
        itemTersembunyiSelaluMuncul();
        peluangDrop30Persen();
        pilihanJenisAcak();
        fieldSatuItemPerTile();
        fieldAmbilLaluHapus();
        fieldClearSaatRestart();
        dariLedakanSampaiDiambil();
        System.out.println("Semua " + passed + " pengujian lulus.");
    }

    // ===== Alat bantu =====

    /*
     * Penerima palsu: hanya mencatat method yang dipanggil.
     * Player asli belum mengimplementasikan PowerUpTarget.
     */
    private static class FakeTarget implements PowerUpTarget {
        int bombCapacity, blastRange, speed, remote, lives;

        @Override public void increaseBombCapacity() { bombCapacity++; }
        @Override public void increaseBlastRange() { blastRange++; }
        @Override public void increaseSpeed() { speed++; }
        @Override public void unlockRemote() { remote++; }
        @Override public void addLife() { lives++; }

        int total() {
            return bombCapacity + blastRange + speed + remote + lives;
        }
    }

    /*
     * Random yang hasilnya diatur sendiri, agar undian bisa diuji.
     * nextDouble() dan nextInt() mengambil nilai dari antrean.
     */
    private static class FixedRandom extends Random {
        private final Deque<Double> doubles = new ArrayDeque<>();
        private final Deque<Integer> ints = new ArrayDeque<>();

        FixedRandom nextDoubles(double... values) {
            for (double v : values) doubles.add(v);
            return this;
        }

        FixedRandom nextInts(int... values) {
            for (int v : values) ints.add(v);
            return this;
        }

        @Override public double nextDouble() { return doubles.remove(); }
        @Override public int nextInt(int bound) { return ints.remove(); }
    }

    private static final Position P = new Position(1, 1);

    // ===== Pengujian =====

    private static void factoryDanPolymorphism() {
        for (PowerUpType type : PowerUpType.values()) {
            PowerUp p = PowerUp.create(type, P);
            check(p.getType() == type, "Factory membuat jenis " + type);
            check(p.getPosition().equals(P), "Posisi " + type + " benar");
            check(p.isActive(), type + " aktif saat dibuat");
        }
        check(PowerUp.create(PowerUpType.BOMB_UP, P) instanceof BombUp, "BOMB_UP -> BombUp");
        check(PowerUp.create(PowerUpType.FIRE_UP, P) instanceof FireUp, "FIRE_UP -> FireUp");
        check(PowerUp.create(PowerUpType.SPEED_UP, P) instanceof SpeedUp, "SPEED_UP -> SpeedUp");
        check(PowerUp.create(PowerUpType.REMOTE_DETONATOR, P) instanceof RemoteDetonator,
                "REMOTE_DETONATOR -> RemoteDetonator");
        check(PowerUp.create(PowerUpType.HEART, P) instanceof Heart, "HEART -> Heart");
    }

    private static void efekSetiapJenis() {
        FakeTarget t = new FakeTarget();
        PowerUp.create(PowerUpType.BOMB_UP, P).collect(t);
        check(t.bombCapacity == 1 && t.total() == 1, "Bomb Up hanya menambah kapasitas");

        t = new FakeTarget();
        PowerUp.create(PowerUpType.FIRE_UP, P).collect(t);
        check(t.blastRange == 1 && t.total() == 1, "Fire Up hanya menambah jangkauan");

        t = new FakeTarget();
        PowerUp.create(PowerUpType.SPEED_UP, P).collect(t);
        check(t.speed == 1 && t.total() == 1, "Speed Up hanya menambah kecepatan");

        t = new FakeTarget();
        PowerUp.create(PowerUpType.REMOTE_DETONATOR, P).collect(t);
        check(t.remote == 1 && t.total() == 1, "Remote Detonator hanya membuka Remote");

        t = new FakeTarget();
        PowerUp.create(PowerUpType.HEART, P).collect(t);
        check(t.lives == 1 && t.total() == 1, "Heart hanya menambah nyawa");
    }

    private static void hanyaBisaDiambilSekali() {
        FakeTarget t = new FakeTarget();
        PowerUp p = PowerUp.create(PowerUpType.HEART, P);
        p.collect(t);
        check(!p.isActive(), "Tidak aktif setelah diambil");

        boolean thrown = false;
        try {
            p.collect(t);
        } catch (IllegalStateException e) {
            thrown = true;
        }
        check(thrown, "Mengambil dua kali melempar exception");
        check(t.lives == 1, "Efek tidak diterapkan dua kali");
    }

    private static void itemTersembunyiSelaluMuncul() {
        // Random kosong: jika dipakai, test langsung gagal.
        PowerUpDropper dropper = new PowerUpDropper(new FixedRandom());
        Optional<PowerUp> drop = dropper.drop(P, Optional.of(PowerUpType.REMOTE_DETONATOR));
        check(drop.isPresent(), "Item tersembunyi selalu muncul");
        check(drop.get().getType() == PowerUpType.REMOTE_DETONATOR, "Jenisnya sesuai item tersembunyi");
    }

    private static void peluangDrop30Persen() {
        // 0.29 < 0.30 -> muncul, 0.30 -> tidak muncul.
        PowerUpDropper dropper = new PowerUpDropper(new FixedRandom().nextDoubles(0.29, 0.30).nextInts(0));
        check(dropper.drop(P, Optional.empty()).isPresent(), "Undian 0,29 menghasilkan item");
        check(dropper.drop(P, Optional.empty()).isEmpty(), "Undian 0,30 tidak menghasilkan item");

        // Dengan Random asli, sekitar 30% dari banyak block.
        PowerUpDropper real = new PowerUpDropper(new Random(42));
        int count = 0;
        int trials = 10000;
        for (int i = 0; i < trials; i++) {
            if (real.drop(P, Optional.empty()).isPresent()) {
                count++;
            }
        }
        double rate = (double) count / trials;
        check(rate > 0.27 && rate < 0.33, "Peluang drop sekitar 30% (hasil " + rate + ")");
    }

    private static void pilihanJenisAcak() {
        PowerUpType[] types = PowerUpType.values();
        for (int i = 0; i < types.length; i++) {
            PowerUpDropper dropper = new PowerUpDropper(new FixedRandom().nextDoubles(0.0).nextInts(i));
            check(dropper.drop(P, Optional.empty()).get().getType() == types[i],
                    "Indeks acak " + i + " memilih " + types[i]);
        }

        // Dengan Random asli, kelima jenis bisa muncul.
        PowerUpDropper real = new PowerUpDropper(new Random(7));
        Set<PowerUpType> seen = EnumSet.noneOf(PowerUpType.class);
        for (int i = 0; i < 2000; i++) {
            real.drop(P, Optional.empty()).ifPresent(p -> seen.add(p.getType()));
        }
        check(seen.size() == types.length, "Kelima jenis dapat muncul dari undian");
    }

    private static void fieldSatuItemPerTile() {
        PowerUpField field = new PowerUpField();
        check(field.add(PowerUp.create(PowerUpType.HEART, P)), "Item pertama masuk");
        check(!field.add(PowerUp.create(PowerUpType.FIRE_UP, P)), "Item kedua di tile sama ditolak");
        check(field.getAt(P).get().getType() == PowerUpType.HEART, "Item pertama tetap ada");

        int added = field.addAll(List.of(
                PowerUp.create(PowerUpType.BOMB_UP, new Position(2, 2)),
                PowerUp.create(PowerUpType.SPEED_UP, P)));
        check(added == 1 && field.size() == 2, "addAll hanya menghitung yang berhasil");

        boolean thrown = false;
        try {
            field.getAll().clear();
        } catch (UnsupportedOperationException e) {
            thrown = true;
        }
        check(thrown, "getAll() tidak bisa diubah dari luar");
    }

    private static void fieldAmbilLaluHapus() {
        PowerUpField field = new PowerUpField();
        PowerUp heart = PowerUp.create(PowerUpType.HEART, P);
        field.add(heart);
        FakeTarget t = new FakeTarget();

        check(field.collectAt(new Position(0, 0), t).isEmpty(), "Tile kosong tidak memberi apa-apa");
        check(field.collectAt(P, t).orElse(null) == PowerUpType.HEART, "collectAt mengembalikan jenis");
        check(t.lives == 1, "Efek diterapkan saat diambil");
        check(!heart.isActive() && !field.hasPowerUpAt(P), "Item dihapus dari map");
        check(field.collectAt(P, t).isEmpty() && t.lives == 1, "Masuk lagi tidak memberi efek lagi");

        boolean thrown = false;
        try {
            field.add(heart);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        check(thrown, "Item yang sudah diambil tidak bisa ditaruh lagi");
    }

    private static void fieldClearSaatRestart() {
        PowerUpField field = new PowerUpField();
        field.add(PowerUp.create(PowerUpType.HEART, P));
        field.clear();
        check(field.size() == 0 && field.getAll().isEmpty(), "clear() mengosongkan map");
    }

    private static void dariLedakanSampaiDiambil() {
        GameMap map = new GameMap("test", 5, 9);
        for (int r = 0; r < map.rows(); r++) {
            for (int c = 0; c < map.cols(); c++) {
                map.setTile(new Position(r, c), new FloorTile(new Position(r, c)));
            }
        }
        Position hiddenPos = new Position(2, 5);
        DestructibleBlock hidden = new DestructibleBlock(hiddenPos);
        hidden.setHiddenPowerUp(PowerUpType.REMOTE_DETONATOR);
        map.setTile(hiddenPos, hidden);
        Position emptyPos = new Position(2, 3);
        map.setTile(emptyPos, new DestructibleBlock(emptyPos));

        Bomb bomb = new NormalBomb(new Position(2, 4), new Player(new Position(0, 0), Direction.DOWN), 1);
        bomb.trigger();
        Explosion explosion = bomb.explode(map);

        // Block tanpa item: undian 0,9 -> tidak muncul.
        PowerUpDropper dropper = new PowerUpDropper(new FixedRandom().nextDoubles(0.9));
        PowerUpField field = new PowerUpField();
        field.addAll(dropper.dropFrom(explosion.getDestroyedBlocks()));

        check(field.size() == 1, "Hanya block dengan item tersembunyi yang menjatuhkan item");
        check(field.hasPowerUpAt(hiddenPos), "Item muncul di tile block yang hancur");
        check(map.isWalkable(hiddenPos), "Tile item dapat dilalui");

        FakeTarget t = new FakeTarget();
        check(field.collectAt(hiddenPos, t).orElse(null) == PowerUpType.REMOTE_DETONATOR,
                "Player mendapat Remote Detonator");
        check(t.remote == 1, "Remote terbuka");
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("GAGAL: " + name);
        }
        passed++;
    }
}
