package bomberman.model.powerup.type;

import bomberman.model.Position;
import bomberman.model.PowerUpType;
import bomberman.model.powerup.PowerUp;
import bomberman.model.powerup.PowerUpTarget;

// Bomb Up: menambah kapasitas bom 1 (maksimum 3).
public class BombUp extends PowerUp {
    public BombUp(Position position) {
        super(position);
    }

    @Override
    public PowerUpType getType() {
        return PowerUpType.BOMB_UP;
    }

    @Override
    protected void applyEffect(PowerUpTarget target) {
        target.increaseBombCapacity();
    }
}