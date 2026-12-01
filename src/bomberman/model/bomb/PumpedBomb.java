package bomberman.model.bomb;

import bomberman.model.BombType;
import bomberman.model.Position;
import bomberman.model.player.Player;

/*
 * Pumped Bomb (F02.2.2): daya ledak lebih besar.
 * - Meledak 4,5 detik setelah dipasang.
 * - Jangkauan 2 tile lebih jauh dari player, maksimum 7.
 * - Bisa menghancurkan Reinforced Block (diatur ReinforcedBlock lewat getType()).
 * - Memberi 2 damage ke boss yang sedang rentan.
 */
public class PumpedBomb extends Bomb {
    public static final double FUSE_SECONDS = 4.5;
    public static final int EXTRA_RANGE = 2;
    public static final int MAX_RANGE = 7;

    public PumpedBomb(Position position, Player owner, int playerBlastRange) {
        super(position, owner, playerBlastRange);
    }

    @Override
    public BombType getType() {
        return BombType.PUMPED;
    }

    @Override
    protected double fuseSeconds() {
        return FUSE_SECONDS;
    }

    @Override
    protected int calculateBlastRange(int playerBlastRange) {
        return Math.min(MAX_RANGE, playerBlastRange + EXTRA_RANGE);
    }

    @Override
    public int bossDamage() {
        return 2;
    }
}