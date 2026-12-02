package bomberman;

import java.util.logging.Logger;

public class BombAndMapLoop implements Runnable {
    private static final long TICK_MILLIS = 100L;

    private final Logger logger;
    private final GameSystem gameSystem;

    public BombAndMapLoop(GameSystem gameSystem) {
        this.logger = Logger.getLogger(BombAndMapLoop.class.getName());
        this.gameSystem = gameSystem;
    }

    @Override
    public void run() {
        logger.info("BombAndMapLoop thread started.");
        double dt = TICK_MILLIS / 1000.0;

        while (gameSystem.getGameState() == GameState.PLAYING || gameSystem.getGameState() == GameState.PAUSED) {
            try {
                if (gameSystem.getGameState() == GameState.PLAYING) {
                    gameSystem.updateWorld(dt);
                }
                Thread.sleep(TICK_MILLIS);
            } catch (InterruptedException e) {
                logger.warning("BombAndMapLoop interrupted.");
                Thread.currentThread().interrupt();
                break;
            }
        }
        logger.info("BombAndMapLoop thread stopped.");
    }
}