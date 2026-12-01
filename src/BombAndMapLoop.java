package core;

import java.util.logging.Logger;

public class BombAndMapLoop implements Runnable {
    private Logger logger;
    private GameSystem gameSystem;

    public BombAndMapLoop(GameSystem gameSystem) {
        this.logger = Logger.getLogger(BombAndMapLoop.class.getName());
        this.gameSystem = gameSystem;
    }

    @Override
    public void run() {
        logger.info("BombAndMapLoop thread started.");

        while (gameSystem.getGameState() == GameState.PLAYING || gameSystem.getGameState() == GameState.PAUSED) {
            try {
                if (gameSystem.getGameState() == GameState.PLAYING) {
                    logger.fine("Updating bombs, explosions, and map environment...");
                    // Logika hitung mundur bom, durasi ledakan, timer, dan environmentManager
                    gameSystem.checkGameOver();
                }
                Thread.sleep(1000); // Update setiap 1 detik
            } catch (InterruptedException e) {
                logger.warning("BombAndMapLoop interrupted.");
                Thread.currentThread().interrupt();
                break;
            }
        }
        logger.info("BombAndMapLoop thread stopped.");
    }
}