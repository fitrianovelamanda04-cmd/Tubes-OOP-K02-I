package bomberman;

import bomberman.model.BombType;
import bomberman.model.Direction;
import java.util.Scanner;
import java.util.logging.Logger;

public class UserInputHandler implements Runnable {
    private final Logger logger;
    private final GameSystem gameSystem;

    public UserInputHandler(GameSystem gameSystem) {
        this.logger = Logger.getLogger(UserInputHandler.class.getName());
        this.gameSystem = gameSystem;
    }

    @Override
    public void run() {
        logger.info("UserInputHandler thread started.");
        Scanner inputScanner = new Scanner(System.in);

        while (gameSystem.getGameState() == GameState.PLAYING || gameSystem.getGameState() == GameState.PAUSED) {
            if (gameSystem.getGameState() == GameState.PLAYING) {
                if (inputScanner.hasNextLine()) {
                    String raw = inputScanner.nextLine();
                    String action = raw.trim().toUpperCase();
                    logger.fine("Player input received: " + action);

                    if ("P".equals(action)) {
                        gameSystem.pause();
                    } else if ("W".equals(action)) {
                        gameSystem.handlePlayerMove(Direction.UP);
                    } else if ("S".equals(action)) {
                        gameSystem.handlePlayerMove(Direction.DOWN);
                    } else if ("A".equals(action)) {
                        gameSystem.handlePlayerMove(Direction.LEFT);
                    } else if ("D".equals(action)) {
                        gameSystem.handlePlayerMove(Direction.RIGHT);
                    } else if (raw.equals(" ") || "B".equals(action)) {
                        gameSystem.handlePlaceBomb();
                    } else if ("R".equals(action)) {
                        gameSystem.handleDetonateRemote();
                    } else if ("1".equals(action)) {
                        gameSystem.handleSelectBombType(BombType.NORMAL);
                    } else if ("2".equals(action)) {
                        gameSystem.handleSelectBombType(BombType.PUMPED);
                    } else if ("3".equals(action)) {
                        gameSystem.handleSelectBombType(BombType.REMOTE);
                    }
                }
            } else {
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    logger.warning("UserInputHandler interrupted.");
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        logger.info("UserInputHandler thread stopped.");
    }
}