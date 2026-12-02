package bomberman.model.map;

import bomberman.model.Position;
import bomberman.model.PowerUpType;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Memastikan Remote Detonator ada di map (F06)
public final class MapPowerUpPlacer {
    private MapPowerUpPlacer() { }

    public static boolean placeRemoteDetonator(GameMap map, Random random) {
        List<DestructibleBlock> candidates = new ArrayList<>();
        for (int r = 0; r < map.rows(); r++) {
            for (int c = 0; c < map.cols(); c++) {
                if (map.getTile(new Position(r, c)) instanceof DestructibleBlock block) {
                    if (block.hiddenPowerUp().filter(p -> p == PowerUpType.REMOTE_DETONATOR).isPresent()) {
                        return true; // sudah ada, tidak perlu menambah lagi
                    }
                    if (block.isActive() && block.hiddenPowerUp().isEmpty()) {
                        candidates.add(block);
                    }
                }
            }
        }
        if (candidates.isEmpty()) {
            return false;
        }
        candidates.get(random.nextInt(candidates.size())).setHiddenPowerUp(PowerUpType.REMOTE_DETONATOR);
        return true;
    }
}
