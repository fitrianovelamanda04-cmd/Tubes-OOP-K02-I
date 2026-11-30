package bomberman.model.map;

import bomberman.model.BombType;
import bomberman.model.Position;
import bomberman.model.PowerUpType;
import java.util.Optional;

public class DestructibleBlock extends Block {
    private PowerUpType hiddenPowerUp; // null kalau kosong

    public DestructibleBlock(Position position) {
        super(position);
    }

    public Optional<PowerUpType> hiddenPowerUp() { return Optional.ofNullable(hiddenPowerUp); }
    public void setHiddenPowerUp(PowerUpType type) { this.hiddenPowerUp = type; }

    @Override public boolean isDestructibleBy(BombType type) { return true; }
    @Override public char symbol() { return 'D'; }
}