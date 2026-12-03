package bomberman.model.bomb;

import bomberman.model.BombType;
import bomberman.model.Position;
import bomberman.model.player.Player;

/*
 * Normal Bomb (F02.2.1): jenis bawaan saat permainan dimulai.
 */
public class NormalBomb extends Bomb {
    public static final double FUSE_SECONDS = 3.0;

    public NormalBomb(Position position, Player owner, int playerBlastRange) {
        super(position, owner, playerBlastRange);
    }

    @Override
    public BombType getType() {
        return BombType.NORMAL;
    }

    @Override
    protected double fuseSeconds() {
        return FUSE_SECONDS;
    }

    @Override
    protected int calculateBlastRange(int playerBlastRange) {
        return playerBlastRange;
    }
}