package bomberman.model.map;

import bomberman.model.BombType;
import bomberman.model.Position;

//(F04)
public abstract class Block extends Tile {
    protected boolean active = true;
    protected Block(Position position) {
        super(position);
    }

    public boolean isActive() { return active; }
    public abstract boolean isDestructibleBy(BombType type);
    public boolean onExplosion(BombType type) {
        if (active && isDestructibleBy(type)) {
            active = false;
            return true;
        }
        return false;
    }

    @Override public boolean isWalkable() { return !active; }
    @Override public boolean blocksExplosion() { return active; }
}