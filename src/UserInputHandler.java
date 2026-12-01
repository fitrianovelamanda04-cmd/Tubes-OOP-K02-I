public class UserInputHandler implements Runnable {
    private Logger logger;
    private GameSystem gameSystem;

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
                    String action = inputScanner.nextLine().trim().toUpperCase();
                    logger.fine("Player input received: " + action);

                    if ("P".equals(action)) {
                        gameSystem.pause();
                    } else if ("W".equals(action) || "A".equals(action) || "S".equals(action) || "D".equals(action) || " ".equals(action) || "B".equals(action)) {
                        gameSystem.processPlayerAction();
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