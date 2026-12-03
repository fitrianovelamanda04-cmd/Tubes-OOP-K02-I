package bomberman.model.powerup.type;

import bomberman.model.Position;
import bomberman.model.PowerUpType;
import bomberman.model.powerup.PowerUp;
import bomberman.model.powerup.PowerUpTarget;

// Fire Up: menambah jangkauan ledakan 1 (maksimum 5).
public class FireUp extends PowerUp {
    public FireUp(Position position) {
        super(position);
    }

    @Override
    public PowerUpType getType() {
        return PowerUpType.FIRE_UP;
    }

    @Override
    protected void applyEffect(PowerUpTarget target) {
        target.increaseBlastRange();
    }
}