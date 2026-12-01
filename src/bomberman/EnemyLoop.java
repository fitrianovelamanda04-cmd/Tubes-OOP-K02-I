package bomberman;

import java.util.logging.Logger;

public class EnemyLoop implements Runnable {
    private static final long TICK_MILLIS = 100L;

    private final Logger logger;
    private final GameSystem gameSystem;

    public EnemyLoop(GameSystem gameSystem) {
        this.logger = Logger.getLogger(EnemyLoop.class.getName());
        this.gameSystem = gameSystem;
    }

    @Override
    public void run() {
        logger.info("EnemyLoop thread started.");
        double dt = TICK_MILLIS / 1000.0;

        while (gameSystem.getGameState() == GameState.PLAYING || gameSystem.getGameState() == GameState.PAUSED) {
            try {
                if (gameSystem.getGameState() == GameState.PLAYING) {
                    gameSystem.updateEnemies(dt);
                }
                Thread.sleep(TICK_MILLIS);
            } catch (InterruptedException e) {
                logger.warning("EnemyLoop interrupted.");
                Thread.currentThread().interrupt();
                break;
            }
        }
        logger.info("EnemyLoop thread stopped.");
    }
}
