package core;

import java.util.logging.Logger;

public class EnemyLoop implements Runnable {
    private Logger logger;
    private GameSystem gameSystem;

    public EnemyLoop(GameSystem gameSystem) {
        this.logger = Logger.getLogger(EnemyLoop.class.getName());
        this.gameSystem = gameSystem;
    }

    @Override
    public void run() {
        logger.info("EnemyLoop thread started.");

        while (gameSystem.getGameState() == GameState.PLAYING || gameSystem.getGameState() == GameState.PAUSED) {
            try {
                if (gameSystem.getGameState() == GameState.PLAYING) {
                    logger.fine("Updating enemy positions...");
                    // Logika pergerakan musuh & pengecekan tabrakan dengan player
                    gameSystem.checkGameOver();
                }
                Thread.sleep(800); // Musuh bergerak setiap 0.8 detik
            } catch (InterruptedException e) {
                logger.warning("EnemyLoop interrupted.");
                Thread.currentThread().interrupt();
                break;
            }
        }
        logger.info("EnemyLoop thread stopped.");
    }
}