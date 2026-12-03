package bomberman.model.powerup.type;

import bomberman.model.Position;
import bomberman.model.PowerUpType;
import bomberman.model.powerup.PowerUp;
import bomberman.model.powerup.PowerUpTarget;

// Remote Detonator: membuka pemakaian Remote Bomb.
public class RemoteDetonator extends PowerUp {
    public RemoteDetonator(Position position) {
        super(position);
    }

    @Override
    public PowerUpType getType() {
        return PowerUpType.REMOTE_DETONATOR;
    }

    @Override
    protected void applyEffect(PowerUpTarget target) {
        target.unlockRemote();
    }
}