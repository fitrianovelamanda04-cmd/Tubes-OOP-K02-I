package bomberman.model.bomb;

import bomberman.model.BombType;
import bomberman.model.Position;
import bomberman.model.player.Player;

/*
 * Remote Bomb (F02.2.3): diledakkan manual lewat perintah DETONATE.
 * - Tidak meledak berdasarkan fuse.
 * - Jangkauan = blastRange player.
 * - Hanya boleh dipasang setelah player punya Remote Detonator
 *   (dicek oleh Player/GameWorld sebelum membuat bom ini).
 */
public class RemoteBomb extends Bomb {
    public RemoteBomb(Position position, Player owner, int playerBlastRange) {
        super(position, owner, playerBlastRange);
    }

    @Override
    public BombType getType() {
        return BombType.REMOTE;
    }

    // Tidak pernah habis, karena Remote menunggu DETONATE.
    @Override
    protected double fuseSeconds() {
        return Double.POSITIVE_INFINITY;
    }

    @Override
    protected int calculateBlastRange(int playerBlastRange) {
        return playerBlastRange;
    }

    @Override
    protected boolean usesFuse() {
        return false;
    }

    @Override
    public boolean canBeDetonated() {
        return true;
    }
}