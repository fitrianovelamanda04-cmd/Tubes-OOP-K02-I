package bomberman.model.player;

import bomberman.model.BombType;
import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.PowerUpType;
import bomberman.model.bomb.Bomb;
import bomberman.model.powerup.PowerUp;
import java.util.Optional;

/*
 * Pengujian Player bersama Bomb dan Power-Up, tanpa framework.
 * Jalankan dengan main(); program berhenti dengan error jika ada yang gagal.
 */
public class PlayerPowerUpTest {
    private static final Position START = new Position(1, 1);
    private static int passed = 0;

    public static void main(String[] args) {
        nilaiAwal();
        pasangBomDanKapasitas();
        pilihJenisBom();
        efekPowerUpDanBatas();
        efekTetapSetelahRespawn();
        blastRangeDisalinSaatPasang();
        System.out.println("Semua " + passed + " pengujian lulus.");
    }

    private static Player player() {
        return new Player(START, Direction.DOWN);
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("GAGAL: " + name);
        }
        passed++;
    }

    private static void collect(PowerUpType type, Player p) {
        PowerUp.create(type, START).collect(p);
    }

    private static void nilaiAwal() {
        Player p = player();
        check(p.getLives() == 3, "nyawa awal 3");
        check(p.getBombCapacity() == 1, "kapasitas awal 1");
        check(p.getActiveBombs() == 0, "belum ada bom aktif");
        check(p.getBlastRange() == 1, "blastRange awal 1");
        check(p.getSpeed() == Player.BASE_SPEED, "speed awal = BASE_SPEED");
        check(!p.isRemoteUnlocked(), "Remote belum terbuka");
        check(p.getSelectedBombType() == BombType.NORMAL, "bom awal Normal");
        check(!p.isInvulnerable(), "awal tidak kebal");
    }

    private static void pasangBomDanKapasitas() {
        Player p = player();
        Optional<Bomb> first = p.placeBomb();
        check(first.isPresent(), "bom pertama terpasang");
        check(first.get().getType() == BombType.NORMAL, "jenis bom Normal");
        check(first.get().getPosition().equals(START), "bom di posisi player");
        check(first.get().getOwner() == p, "pemilik bom = player");
        check(p.getActiveBombs() == 1, "activeBombs jadi 1");
        check(!p.canPlaceBomb(), "kapasitas penuh");
        check(p.placeBomb().isEmpty(), "bom kedua ditolak");
        check(p.getActiveBombs() == 1, "penolakan tidak menambah activeBombs");

        p.onBombFinished();
        check(p.getActiveBombs() == 0, "kapasitas kembali setelah ledakan selesai");
        check(p.canPlaceBomb(), "boleh pasang lagi");

        boolean thrown = false;
        try {
            p.onBombFinished();
        } catch (IllegalStateException e) {
            thrown = true;
        }
        check(thrown, "onBombFinished tanpa bom aktif ditolak");
    }

    private static void pilihJenisBom() {
        Player p = player();
        check(p.selectBombType(BombType.PUMPED), "Pumped tersedia sejak awal");
        check(p.placeBomb().get().getType() == BombType.PUMPED, "bom berikutnya Pumped");
        check(!p.selectBombType(BombType.REMOTE), "Remote ditolak sebelum Detonator");
        check(p.getSelectedBombType() == BombType.PUMPED, "pilihan tetap Pumped");

        collect(PowerUpType.REMOTE_DETONATOR, p);
        check(p.isRemoteUnlocked(), "Remote Detonator membuka Remote");
        check(p.selectBombType(BombType.REMOTE), "Remote bisa dipilih");
        check(p.selectBombType(BombType.NORMAL), "Normal bisa dipilih lagi");
    }

    private static void efekPowerUpDanBatas() {
        Player p = player();
        for (int i = 0; i < 5; i++) {
            collect(PowerUpType.BOMB_UP, p);
            collect(PowerUpType.FIRE_UP, p);
            collect(PowerUpType.SPEED_UP, p);
            collect(PowerUpType.HEART, p);
        }
        check(p.getBombCapacity() == 3, "kapasitas maksimum 3");
        check(p.getBlastRange() == 5, "blastRange maksimum 5");
        check(p.getSpeed() == Player.BASE_SPEED * 2.0, "speed maksimum +100%");
        check(p.getLives() == 5, "nyawa maksimum 5");

        Player q = player();
        collect(PowerUpType.SPEED_UP, q);
        check(q.getSpeed() == Player.BASE_SPEED * 1.5, "satu Speed Up = +50%");
    }

    private static void efekTetapSetelahRespawn() {
        Player p = player();
        collect(PowerUpType.BOMB_UP, p);
        collect(PowerUpType.FIRE_UP, p);
        collect(PowerUpType.SPEED_UP, p);
        collect(PowerUpType.REMOTE_DETONATOR, p);
        p.selectBombType(BombType.PUMPED);
        p.placeBomb();

        check(p.takeDamage(1), "damage diterima");
        check(!p.canPlaceBomb(), "tidak bisa pasang bom saat menunggu respawn");
        p.respawn(new Position(2, 2));

        check(p.isInvulnerable(), "kebal setelah respawn");
        check(p.getBombCapacity() == 2, "kapasitas tetap setelah respawn");
        check(p.getBlastRange() == 2, "blastRange tetap setelah respawn");
        check(p.getSpeed() == Player.BASE_SPEED * 1.5, "speed tetap setelah respawn");
        check(p.isRemoteUnlocked(), "Remote tetap terbuka setelah respawn");
        check(p.getSelectedBombType() == BombType.PUMPED, "pilihan bom tetap");
        check(p.getActiveBombs() == 1, "bom aktif tetap tercatat");
    }

    private static void blastRangeDisalinSaatPasang() {
        Player p = player();
        Bomb bomb = p.placeBomb().get();
        collect(PowerUpType.FIRE_UP, p);
        check(bomb.getBlastRange() == 1, "Fire Up sesudah pasang tidak mengubah bom");
        check(p.getBlastRange() == 2, "blastRange player naik");
    }
}
