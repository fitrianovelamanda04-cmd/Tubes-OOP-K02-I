package bomberman.model.powerup.type;

import bomberman.model.Position;
import bomberman.model.PowerUpType;
import bomberman.model.powerup.PowerUp;
import bomberman.model.powerup.PowerUpTarget;

// Speed Up: menambah kecepatan 50% dari kecepatan awal (tambahan maksimum 100%).
public class SpeedUp extends PowerUp {
    public SpeedUp(Position position) {
        super(position);
    }

    @Override
    public PowerUpType getType() {
        return PowerUpType.SPEED_UP;
    }

    @Override
    protected void applyEffect(PowerUpTarget target) {
        target.increaseSpeed();
    }
}