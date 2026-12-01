package bomberman.model.bomb;

import bomberman.model.BombType;
import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.PowerUpType;
import bomberman.model.map.DestructibleBlock;
import bomberman.model.map.FloorTile;
import bomberman.model.map.GameMap;
import bomberman.model.map.IndestructibleBlock;
import bomberman.model.map.ReinforcedBlock;
import bomberman.model.player.Player;
import java.util.ArrayList;
import java.util.List;

/*
 * Pengujian sederhana tanpa framework.
 * Jalankan dengan main(); program berhenti dengan error jika ada yang gagal.
 */
public class BombExplosionTest {
    private static int passed = 0;

    public static void main(String[] args) {
        fuseNormalDanPumped();
        remoteTidakMeledakSendiri();
        jangkauanPumpedDanBatasnya();
        satuBomSatuLedakan();
        ledakanBerhentiDiBlock();
        reinforcedHanyaHancurOlehPumped();
        powerUpTersembunyiDicatat();
        chainReaction();
        detonateHanyaRemoteMilikSendiri();
        satuHitPerTarget();
        durasiLedakan();
        factoryDanPolymorphism();
        System.out.println("Semua " + passed + " pengujian lulus.");
    }

    // Map kosong 5 x 9 berisi FloorTile.
    private static GameMap emptyMap() {
        GameMap map = new GameMap("test", 5, 9);
        for (int r = 0; r < map.rows(); r++) {
            for (int c = 0; c < map.cols(); c++) {
                map.setTile(new Position(r, c), new FloorTile(new Position(r, c)));
            }
        }
        return map;
    }

    private static Player player() {
        return new Player(new Position(0, 0), Direction.DOWN);
    }

    private static void fuseNormalDanPumped() {
        Bomb normal = new NormalBomb(new Position(2, 4), player(), 1);
        normal.update(2.9);
        check(!normal.isReadyToExplode(), "Normal belum meledak di 2,9 detik");
        normal.update(0.1);
        check(normal.isReadyToExplode(), "Normal meledak di 3 detik");

        Bomb pumped = new PumpedBomb(new Position(2, 4), player(), 1);
        pumped.update(4.4);
        check(!pumped.isReadyToExplode(), "Pumped belum meledak di 4,4 detik");
        pumped.update(0.1);
        check(pumped.isReadyToExplode(), "Pumped meledak di 4,5 detik");
    }

    private static void remoteTidakMeledakSendiri() {
        Bomb remote = new RemoteBomb(new Position(2, 4), player(), 1);
        remote.update(100.0);
        check(!remote.isReadyToExplode(), "Remote tidak memakai fuse");
        remote.trigger();
        check(remote.isReadyToExplode(), "Remote meledak setelah dipicu");
    }

    private static void jangkauanPumpedDanBatasnya() {
        check(new NormalBomb(new Position(0, 0), player(), 3).getBlastRange() == 3,
                "Normal mengikuti blastRange player");
        check(new PumpedBomb(new Position(0, 0), player(), 3).getBlastRange() == 5,
                "Pumped = blastRange + 2");
        check(new PumpedBomb(new Position(0, 0), player(), 5).getBlastRange() == 7,
                "Pumped maksimum 7");
    }

    private static void satuBomSatuLedakan() {
        GameMap map = emptyMap();
        Bomb bomb = new NormalBomb(new Position(2, 4), player(), 1);
        bomb.trigger();
        bomb.explode(map);
        check(!bomb.isActive(), "Bom tidak aktif setelah meledak");
        try {
            bomb.explode(map);
            check(false, "Ledakan kedua harus ditolak");
        } catch (IllegalStateException expected) {
            passed++;
        }
    }

    private static void ledakanBerhentiDiBlock() {
        GameMap map = emptyMap();
        Position center = new Position(2, 4);
        map.setTile(new Position(2, 6), new IndestructibleBlock(new Position(2, 6)));
        map.setTile(new Position(2, 2), new DestructibleBlock(new Position(2, 2)));

        Bomb bomb = new NormalBomb(center, player(), 3);
        bomb.trigger();
        Explosion e = bomb.explode(map);

        check(e.covers(center), "Tengah terkena api");
        check(e.covers(new Position(2, 5)), "Tile sebelum Indestructible terkena");
        check(!e.covers(new Position(2, 6)), "Tile Indestructible bukan area api");
        check(!e.covers(new Position(2, 7)), "Api berhenti di Indestructible");
        check(e.covers(new Position(2, 3)), "Tile sebelum Destructible terkena");
        check(!e.covers(new Position(2, 2)), "Tile Destructible bukan area api");
        check(!e.covers(new Position(2, 1)), "Api tidak menembus Destructible yang hancur");
        check(map.getTile(new Position(2, 2)) instanceof FloorTile, "Destructible jadi lantai");
        check(e.covers(new Position(0, 4)) && !e.covers(new Position(-1, 4)),
                "Api berhenti di batas map");
        check(e.getDestroyedBlocks().size() == 1, "Satu block tercatat hancur");
    }

    private static void reinforcedHanyaHancurOlehPumped() {
        GameMap map = emptyMap();
        Position r = new Position(2, 5);
        map.setTile(r, new ReinforcedBlock(r));

        Bomb normal = new NormalBomb(new Position(2, 4), player(), 3);
        normal.trigger();
        Explosion e1 = normal.explode(map);
        check(map.getTile(r) instanceof ReinforcedBlock, "Normal tidak menghancurkan Reinforced");
        check(!e1.covers(new Position(2, 6)), "Reinforced menghentikan api Normal");

        Bomb pumped = new PumpedBomb(new Position(2, 4), player(), 1);
        pumped.trigger();
        Explosion e2 = pumped.explode(map);
        check(map.getTile(r) instanceof FloorTile, "Pumped menghancurkan Reinforced");
        check(!e2.covers(r) && !e2.covers(new Position(2, 6)),
                "Api Pumped tetap berhenti di Reinforced");
    }

    private static void powerUpTersembunyiDicatat() {
        GameMap map = emptyMap();
        Position p = new Position(2, 5);
        DestructibleBlock block = new DestructibleBlock(p);
        block.setHiddenPowerUp(PowerUpType.REMOTE_DETONATOR);
        map.setTile(p, block);

        Bomb bomb = new NormalBomb(new Position(2, 4), player(), 1);
        bomb.trigger();
        Explosion e = bomb.explode(map);
        Explosion.DestroyedBlock d = e.getDestroyedBlocks().get(0);
        check(d.position().equals(p), "Posisi block hancur benar");
        check(d.hiddenPowerUp().orElse(null) == PowerUpType.REMOTE_DETONATOR,
                "Power-up tersembunyi ikut dicatat");
    }

    private static void chainReaction() {
        GameMap map = emptyMap();
        Player owner = player();
        List<Bomb> bombs = new ArrayList<>();
        Bomb first = new NormalBomb(new Position(2, 1), owner, 2);
        Bomb second = new RemoteBomb(new Position(2, 3), owner, 2);
        Bomb third = new PumpedBomb(new Position(2, 5), owner, 1);
        Bomb far = new NormalBomb(new Position(0, 8), owner, 1);
        bombs.add(first);
        bombs.add(second);
        bombs.add(third);
        bombs.add(far);

        first.update(3.0);
        List<Explosion> explosions = ChainReaction.resolve(bombs, map);

        check(explosions.size() == 3, "Tiga bom meledak berantai");
        check(!second.isActive() && !third.isActive(), "Remote dan Pumped ikut terpicu");
        check(far.isActive(), "Bom di luar jangkauan tidak meledak");
        check(ChainReaction.resolve(bombs, map).isEmpty(), "Tidak ada bom yang diproses dua kali");
    }

    private static void detonateHanyaRemoteMilikSendiri() {
        Player me = player();
        Player other = player();
        List<Bomb> bombs = new ArrayList<>();
        Bomb mine = new RemoteBomb(new Position(1, 1), me, 1);
        Bomb normal = new NormalBomb(new Position(3, 3), me, 1);
        Bomb theirs = new RemoteBomb(new Position(1, 7), other, 1);
        bombs.add(mine);
        bombs.add(normal);
        bombs.add(theirs);

        check(ChainReaction.detonateRemote(bombs, me) == 1, "Hanya satu Remote milik sendiri");
        check(mine.isReadyToExplode(), "Remote milik sendiri terpicu");
        check(!normal.isReadyToExplode() && !theirs.isReadyToExplode(),
                "Bom lain tidak terpicu");
        check(ChainReaction.detonateRemote(new ArrayList<>(), me) == 0,
                "DETONATE gagal tanpa Remote Bomb");
    }

    private static void satuHitPerTarget() {
        GameMap map = emptyMap();
        Player target = player();
        Bomb bomb = new NormalBomb(new Position(0, 1), target, 1);
        bomb.trigger();
        Explosion e = bomb.explode(map);
        check(e.covers(target.getPosition()), "Player di area api");
        check(e.registerHit(target), "Hit pertama diterima");
        check(!e.registerHit(target), "Hit kedua dari ledakan sama ditolak");
        check(e.bossDamage() == 1, "Normal memberi 1 damage ke boss");
    }

    private static void durasiLedakan() {
        GameMap map = emptyMap();
        Bomb bomb = new PumpedBomb(new Position(2, 4), player(), 1);
        bomb.trigger();
        Explosion e = bomb.explode(map);
        check(e.bossDamage() == 2, "Pumped memberi 2 damage ke boss");
        e.update(0.4);
        check(e.isActive(), "Ledakan masih aktif di 0,4 detik");
        e.update(0.1);
        check(!e.isActive(), "Ledakan selesai di 0,5 detik");
    }

    private static void factoryDanPolymorphism() {
        // Semua jenis dipakai lewat tipe Bomb, tanpa if per jenis.
        for (BombType type : BombType.values()) {
            Bomb bomb = Bomb.create(type, new Position(2, 4), player(), 1);
            check(bomb.getType() == type, "Factory membuat jenis " + type);
            check(bomb.canBeDetonated() == (type == BombType.REMOTE),
                    "Hanya Remote yang bisa di-detonate (" + type + ")");
        }
        check(Bomb.create(BombType.PUMPED, new Position(0, 0), player(), 1) instanceof PumpedBomb,
                "Factory PUMPED menghasilkan PumpedBomb");
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("GAGAL: " + name);
        }
        passed++;
    }
}
