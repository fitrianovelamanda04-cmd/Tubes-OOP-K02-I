package bomberman.model.map;

import bomberman.model.Position;

public abstract class Tile {
    protected final Position position;

    protected Tile(Position position) {
        this.position = position;
    }

    public Position position() { return position; }
    public abstract boolean isWalkable();
    public abstract boolean blocksExplosion();
    public boolean isHazardous() { return false; }
    public abstract char symbol();
}