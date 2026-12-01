package core;

import entity.*;
import exception.*;
import map.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;

public class GameSystem {
    private Logger logger;
    private GameMap currentMap;
    private Player player;
    private List<Enemy> enemies;
    private List<Bomb> bombs;
    private List<Explosion> explosions;
    private List<Block> blocks;
    private List<PowerUp> powerUps;
    private int score;
    private int timer;
    private GameState gameState;
    private EnvironmentManager environmentManager;

    private Scanner scanner;

    public GameSystem() {
        this.logger = Logger.getLogger(GameSystem.class.getName());
        this.enemies = new ArrayList<>();
        this.bombs = new ArrayList<>();
        this.explosions = new ArrayList<>();
        this.blocks = new ArrayList<>();
        this.powerUps = new ArrayList<>();
        this.score = 0;
        this.timer = 180; // Default 180 seconds
        this.gameState = GameState.MENU;
        this.scanner = new Scanner(System.in);
    }

    public void initializeGame() {
        logger.info("Initializing Nangor Blast game system...");
        this.score = 0;
        this.timer = 180;
        this.enemies.clear();
        this.bombs.clear();
        this.explosions.clear();
        this.blocks.clear();
        this.powerUps.clear();

        this.currentMap = loadMap("resources/maps/level1.txt");
        if (this.currentMap != null) {
            this.environmentManager = new EnvironmentManager(this.currentMap);
            // Spawn default player & entities from map
            this.player = new Player(1, 1);
            setGameState(GameState.PLAYING);
            logger.info("Game initialized successfully.");
        } else {
            logger.severe("Failed to initialize game due to map loading error.");
            setGameState(GameState.LOSE);
        }
    }

    private GameMap loadMap(String filePath) {
        logger.info("Loading map from: " + filePath);
        try {
            MapLoader mapLoader = new MapLoader();
            GameMap loadedMap = mapLoader.load(filePath);

            MapValidator validator = new MapValidator();
            if (validator.validate(loadedMap)) {
                logger.info("Map validated successfully.");
                return loadedMap;
            }
        } catch (InvalidMapException | MapFormatException e) {
            logger.log(Level.SEVERE, "Map error occurred: " + e.getMessage(), e);
            System.out.println("Error loading map: " + e.getMessage());
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Unexpected error while loading map.", e);
            System.out.println("Unexpected error occurred while loading the map.");
        }
        return null;
    }

    public void restart() {
        logger.info("Restarting game...");
        System.out.println("\nRestarting game...");
        initializeGame();
        startGameProcess();
    }

    public GameState getGameState() {
        return this.gameState;
    }

    public void setGameState(GameState gameState) {
        logger.info("Changing GameState from " + this.gameState + " to " + gameState);
        this.gameState = gameState;
    }

    public void startGameProcess() {
        if (this.gameState != GameState.PLAYING) {
            logger.warning("Cannot start game process. Current state: " + this.gameState);
            return;
        }

        logger.info("Starting game threads (UserInputHandler, EnemyLoop, BombAndMapLoop)...");
        Thread inputThread = new Thread(new UserInputHandler(this), "UserInputThread");
        Thread enemyThread = new Thread(new EnemyLoop(this), "EnemyLoopThread");
        Thread bombAndMapThread = new Thread(new BombAndMapLoop(this), "BombAndMapThread");

        inputThread.start();
        enemyThread.start();
        bombAndMapThread.start();

        printMap();
    }

    public synchronized void processPlayerAction() {
        if (this.gameState != GameState.PLAYING) {
            return;
        }
        logger.fine("Processing player action...");
        checkGameOver();
        printMap();
    }

    public synchronized void printMap() {
        System.out.println("\n========================================");
        System.out.println("SCORE: " + score + " | TIME: " + timer + "s | STATE: " + gameState);
        System.out.println("========================================");
        if (currentMap != null) {
            currentMap.render();
        } else {
            System.out.println("[Map not loaded]");
        }
        System.out.println("Controls: [W/A/S/D] Move | [SPACE] Bomb | [P] Pause");
    }

    public synchronized void addScore(int points) {
        this.score += points;
        logger.info("Added " + points + " points. Current score: " + this.score);
    }

    public void calculateTimeBonus() {
        int timeBonus = this.timer * 10;
        addScore(timeBonus);
        logger.info("Time bonus calculated: " + timeBonus);
    }

    public int getScore() {
        return this.score;
    }

    public synchronized void checkGameOver() {
        if (this.gameState == GameState.LOSE || this.gameState == GameState.WIN) {
            return;
        }

        if (player != null && !player.isAlive()) {
            logger.info("Player died. Game Over.");
            setGameState(GameState.LOSE);
            showGameOver();
        } else if (timer <= 0) {
            logger.info("Time is up. Game Over.");
            setGameState(GameState.LOSE);
            showGameOver();
        } else if (enemies.isEmpty()) {
            logger.info("All enemies defeated! Victory!");
            calculateTimeBonus();
            if (player != null) {
                int lifeBonus = player.getLives() * 100; 
                addScore(lifeBonus);
                logger.info("Remaining lives bonus calculated: " + lifeBonus);
            }
            setGameState(GameState.WIN);
            showGameOver();
        }
    }

    public void showGameOver() {
        System.out.println("\n===============================");
        if (this.gameState == GameState.WIN) {
            System.out.println("           VICTORY!            ");
        } else {
            System.out.println("          GAME OVER!           ");
        }
        System.out.println("Final Score: " + this.score);
        System.out.println("===============================");
        System.out.println("1. Restart Game");
        System.out.println("2. Return to Main Menu");
        System.out.print("Select option (1-2): ");

        String choice = scanner.nextLine().trim();
        if ("1".equals(choice)) {
            restart();
        } else {
            returnToMenu();
        }
    }

    public void pause() {
        if (this.gameState == GameState.PLAYING) {
            logger.info("Game paused.");
            setGameState(GameState.PAUSED);
            showPauseMenu();
        }
    }

    private void showPauseMenu() {
        System.out.println("\n--- GAME PAUSED ---");
        System.out.println("1. Resume");
        System.out.println("2. Restart");
        System.out.println("3. Return to Main Menu");
        System.out.print("Select option (1-3): ");

        String choice = scanner.nextLine().trim();
        if ("1".equals(choice)) {
            resume();
        } else if ("2".equals(choice)) {
            restart();
        } else if ("3".equals(choice)) {
            returnToMenu();
        } else {
            System.out.println("Invalid choice! Resuming game...");
            resume();
        }
    }

    private void resume() {
        logger.info("Resuming game.");
        setGameState(GameState.PLAYING);
        printMap();
    }

    private void returnToMenu() {
        logger.info("Returning to main menu.");
        setGameState(GameState.MENU);
    }

    public List<Entity> getEntities() {
        List<Entity> allEntities = new ArrayList<>();
        if (player != null) {
            allEntities.add(player);
        }
        allEntities.addAll(enemies);
        return allEntities;
    }

    public List<Bomb> getBombs() {
        return this.bombs;
    }

    public List<Block> getBlocks() {
        return this.blocks;
    }
}