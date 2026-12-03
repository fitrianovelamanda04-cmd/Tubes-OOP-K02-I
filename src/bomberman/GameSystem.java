package bomberman;

import bomberman.model.BombType;
import bomberman.model.Direction;
import bomberman.model.Position;
import bomberman.model.PowerUpType;
import bomberman.model.bomb.Bomb;
import bomberman.model.bomb.ChainReaction;
import bomberman.model.bomb.Explosion;
import bomberman.model.enemy.BossEnemy;
import bomberman.model.enemy.BossState;
import bomberman.model.enemy.Enemy;
import bomberman.model.enemy.EnemyHitTracker;
import bomberman.model.enemy.EnemySpawner;
import bomberman.model.enemy.NormalEnemy;
import bomberman.model.environment.EnvironmentManager;
import bomberman.model.environment.LavaTile;
import bomberman.model.environment.RedMountainTiles;
import bomberman.model.map.GameMap;
import bomberman.model.map.MapException;
import bomberman.model.map.MapLoader;
import bomberman.model.map.MapPowerUpPlacer;
import bomberman.model.map.MapValidator;
import bomberman.model.map.Tile;
import bomberman.model.map.TileFactory;
import bomberman.model.player.Player;
import bomberman.model.powerup.PowerUp;
import bomberman.model.powerup.PowerUpDropper;
import bomberman.model.powerup.PowerUpField;
import bomberman.view.AnsiTerminalRenderer;
import bomberman.view.GameRenderer;
import bomberman.view.HudInfo;
import bomberman.view.RenderSnapshot;
import bomberman.view.Sprite;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;

public class GameSystem {
    private static final String DEFAULT_MAP_PATH = "config/red-mountain.txt";
    private static final int DEFAULT_TIME_SECONDS = 180;

    private final Logger logger;
    private final Scanner scanner;

    private GameMap currentMap;
    private EnvironmentManager environmentManager;
    private Player player;
    private Position playerSpawn;

    private final List<Enemy> enemies;
    private final List<Bomb> bombs;
    private final List<Explosion> explosions;
    private final PowerUpField powerUpField;
    private final PowerUpDropper powerUpDropper;
    private final EnemyHitTracker hitTracker;

    private final Map<LavaTile, Integer> lastLavaEruptionHit;
    private long nextExplosionId = 1L;
    private long lastMoveTimeMillis = 0L;

    private int score;
    private double timeRemaining;
    private String statusMessage;
    private volatile GameState gameState;

    private GameRenderer renderer;
    private String mapPath; 

    public GameSystem() {
        this.logger = Logger.getLogger(GameSystem.class.getName());
        this.scanner = new Scanner(System.in);
        this.enemies = new ArrayList<>();
        this.bombs = new ArrayList<>();
        this.explosions = new ArrayList<>();
        this.powerUpField = new PowerUpField();
        this.powerUpDropper = new PowerUpDropper();
        this.hitTracker = new EnemyHitTracker();
        this.lastLavaEruptionHit = new IdentityHashMap<>();
        this.score = 0;
        this.timeRemaining = DEFAULT_TIME_SECONDS;
        this.statusMessage = "PLAYING";
        this.gameState = GameState.MENU;
    }

    public synchronized void initializeGame() {
        logger.info("Initializing Nangor Blast game system...");
        this.score = 0;
        this.timeRemaining = DEFAULT_TIME_SECONDS;
        this.enemies.clear();
        this.bombs.clear();
        this.explosions.clear();
        this.powerUpField.clear();
        this.hitTracker.reset();
        this.lastLavaEruptionHit.clear();
        this.nextExplosionId = 1L;
        this.lastMoveTimeMillis = 0L;
        this.statusMessage = "W/A/S/D: Gerak | SPACE: Bom | R: Detonate | 1/2/3: Tipe Bom | P: Pause";

        this.currentMap = loadMap(mapPath != null ? mapPath : DEFAULT_MAP_PATH); //B03
        if (this.currentMap != null) {
            this.environmentManager = EnvironmentManager.fromMap(this.currentMap);
            this.playerSpawn = this.currentMap.playerSpawns().get(0);
            this.player = new Player(this.playerSpawn, Direction.DOWN);
            this.enemies.addAll(EnemySpawner.spawn(this.currentMap));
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
            TileFactory factory = new TileFactory();
            RedMountainTiles.registerOn(factory);
            GameMap loadedMap = new MapLoader(factory).load(Path.of(filePath));
            new MapValidator().validate(loadedMap);
            MapPowerUpPlacer.placeRemoteDetonator(loadedMap, new java.util.Random());
            logger.info("Map validated successfully.");
            logger.info("Map validated successfully.");
            return loadedMap;
        } catch (MapException e) {
            logger.log(Level.SEVERE, "Map error occurred: " + e.getMessage(), e);
            System.out.println("Error loading map: " + e.getMessage());
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Unexpected error while loading map.", e);
            System.out.println("Unexpected error occurred while loading the map.");
        }
        return null;
    }

    public void setMapPath(String mapPath) {
        this.mapPath = mapPath;
    } //B03

    public void restart() {
        logger.info("Restarting game...");
        closeRenderer();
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

        initRenderer();
        renderFrame();

        logger.info("Starting game threads (UserInputHandler, EnemyLoop, BombAndMapLoop)...");
        Thread inputThread = new Thread(new UserInputHandler(this), "UserInputThread");
        Thread enemyThread = new Thread(new EnemyLoop(this), "EnemyLoopThread");
        Thread bombAndMapThread = new Thread(new BombAndMapLoop(this), "BombAndMapThread");

        inputThread.start();
        enemyThread.start();
        bombAndMapThread.start();

        try {
            inputThread.join();
            enemyThread.join();
            bombAndMapThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            closeRenderer();
        }

        if (this.gameState == GameState.WIN || this.gameState == GameState.LOSE) {
            showGameOver();
        }
    }

    // ===== Input Player =====

    public synchronized void handlePlayerMove(Direction direction) {
        if (this.gameState != GameState.PLAYING || player == null || !player.isAlive() || player.needsRespawn()) {
            return;
        }

        long now = System.currentTimeMillis();
        long minIntervalMillis = (long) (1000.0 / player.getSpeed());
        if (now - lastMoveTimeMillis < minIntervalMillis) {
            return;
        }

        Position current = player.getPosition();
        Position target = direction.step(current);

        // Cek apakah tile target ditempati musuh aktif (blocked entry tetap dihitung kontak oleh EnemyHitTracker)
        for (Enemy enemy : enemies) {
            if (enemy.isActive() && enemy.getPosition().equals(target)) {
                if (hitTracker.tryContactHit(enemy, current, true, player.isInvulnerable())) {
                    damagePlayer();
                }
                renderFrame();
                return;
            }
        }

        // Cek batas map, walkability tile, dan bom aktif
        if (!currentMap.isWalkable(target)) {
            return;
        }

        Bomb targetBomb = getBombAt(target);
        if (targetBomb != null) {
            if (player.canKickBomb() && canBombMoveTo(direction.step(target))) {
                targetBomb.kick(direction);
                statusMessage = "Bom ditendang ke arah " + direction + "!";
            }
            renderFrame();
            return;
        }

        player.moveTo(target);
        lastMoveTimeMillis = now;

        // Ambil Power-Up jika ada di tile tujuan
        Optional<PowerUpType> collected = powerUpField.collectAt(target, player);
        if (collected.isPresent()) {
            addScore(50);
            statusMessage = "Power-Up didapat: " + collected.get();
        }

        checkHazardsAndVictory();
        checkGameOver();
        renderFrame();
    }

    public synchronized void handlePlaceBomb() {
        if (this.gameState != GameState.PLAYING || player == null) {
            return;
        }
        Position pos = player.getPosition();
        if (isOccupiedByBomb(pos)) {
            statusMessage = "Sudah ada bom di posisi ini!";
            renderFrame();
            return;
        }
        Optional<Bomb> placed = player.placeBomb();
        if (placed.isPresent()) {
            bombs.add(placed.get());
            statusMessage = "Bom " + placed.get().getType() + " dipasang!";
        } else {
            statusMessage = "Kapasitas bom penuh!";
        }
        renderFrame();
    }

    public synchronized void handleDetonateRemote() {
        if (this.gameState != GameState.PLAYING || player == null) {
            return;
        }
        int triggered = ChainReaction.detonateRemote(bombs, player);
        if (triggered > 0) {
            statusMessage = "Remote Bomb diledakkan!";
            resolveExplosions();
        } else {
            statusMessage = "Tidak ada Remote Bomb aktif.";
        }
        renderFrame();
    }

    public synchronized void handleSelectBombType(BombType type) {
        if (this.gameState != GameState.PLAYING || player == null) {
            return;
        }
        if (player.selectBombType(type)) {
            statusMessage = "Tipe bom dipilih: " + type;
        } else {
            statusMessage = "Remote Bomb belum terbuka (butuh Remote Detonator)!";
        }
        renderFrame();
    }

    private boolean isOccupiedByBomb(Position p) {
        for (Bomb b : bombs) {
            if (b.occupies(p)) {
                return true;
            }
        }
        return false;
    }

    private Bomb getBombAt(Position p) {
        for (Bomb b : bombs) {
            if (b.occupies(p)) {
                return b;
            }
        }
        return null;
    }

    private boolean canBombMoveTo(Position nextPos) {
         if (currentMap == null || !currentMap.isWalkable(nextPos)) {
             return false;
        }
        if (isOccupiedByBomb(nextPos)) {
             return false;
        }
        if (player != null && player.isAlive() && !player.needsRespawn() && player.getPosition().equals(nextPos)) {
             return false;
        }
        for (Enemy enemy : enemies) {
             if (enemy.isActive() && enemy.getPosition().equals(nextPos)) {
                 return false;
            }
        }
        return true;
    }

    private void updateSlidingBombs(double dt) {
         for (Bomb bomb : bombs) {
             if (!bomb.isSliding()) {
                 continue;
            }
            if (bomb.advanceSlideTimer(dt)) {
                 Position nextPos = bomb.getSlideDirection().step(bomb.getPosition());
                if (canBombMoveTo(nextPos)) {
                     bomb.setPosition(nextPos);
                } else {
                     bomb.stopSliding();
                }
            }
        }
    }

    // ===== Update Loop: Enemy =====

    public synchronized void updateEnemies(double dt) {
        if (this.gameState != GameState.PLAYING || player == null || currentMap == null) {
            return;
        }

        Position playerPos = player.getPosition();
        for (Enemy enemy : enemies) {
            if (!enemy.isActive()) {
                continue;
            }
            enemy.update(dt, currentMap, playerPos);

            // Cek kontak langsung musuh -> player
            if (hitTracker.tryContactHit(enemy, playerPos, false, player.isInvulnerable())) {
                damagePlayer();
            }

            // Cek serangan area Boss -> player
            if (enemy instanceof BossEnemy boss) {
                if (hitTracker.tryBossAttackHit(boss, playerPos, player.isInvulnerable())) {
                    damagePlayer();
                }
            }
        }

        cleanupDefeatedEnemies();
        checkGameOver();
        renderFrame();
    }

    // ===== Update Loop: Bomb, Explosion, Lava, Timer, Respawn =====

    public synchronized void updateWorld(double dt) {
        if (this.gameState != GameState.PLAYING || player == null || currentMap == null) {
            return;
        }

        // 1. Update timer permainan & timer invulnerability player
        timeRemaining = Math.max(0.0, timeRemaining - dt);
        player.update(dt);

        // Respawn player jika sedang menunggu respawn
        if (player.needsRespawn() && player.isAlive()) {
            Position safeSpot = findSafeRespawnPosition();
            player.respawn(safeSpot);
            hitTracker.reset();
            statusMessage = "Respawn! Kebal sementara.";
        }

        // 2. Update Environment (LavaTile siklus DORMANT -> WARNING -> ERUPTING)
        if (environmentManager != null) {
            environmentManager.updateAll(dt);
        }

        // 2.5. Update pergerakan bom yang ditendang (Bomb Kick - B02)
        updateSlidingBombs(dt);
        // 3. Update fuse semua bom aktif & proses chain reaction
        for (Bomb bomb : bombs) {
            bomb.update(dt);
        }
        resolveExplosions();

        // 4. Update durasi ledakan yang sedang berlangsung & cek damage
        Iterator<Explosion> expIt = explosions.iterator();
        while (expIt.hasNext()) {
            Explosion exp = expIt.next();
            long explosionId = nextExplosionId++;

            // Cek hit ke player
            if (exp.covers(player.getPosition()) && exp.registerHit(player)) {
                damagePlayer();
            }

            // Cek hit ke semua musuh & boss
            for (Enemy enemy : enemies) {
                if (enemy.isActive() && exp.covers(enemy.getPosition()) && exp.registerHit(enemy)) {
                    if (enemy instanceof BossEnemy boss) {
                        boss.takeBombDamage(exp.getBombType(), explosionId);
                    } else {
                        enemy.takeDamage(1);
                    }
                }
            }

            exp.update(dt);
            if (!exp.isActive()) {
                expIt.remove();
            }
        }

        // 5. Hapus bom yang sudah meledak & kembalikan kapasitas bom player
        Iterator<Bomb> bombIt = bombs.iterator();
        while (bombIt.hasNext()) {
            Bomb bomb = bombIt.next();
            if (!bomb.isActive()) {
                bomb.getOwner().onBombFinished();
                bombIt.remove();
            }
        }

        cleanupDefeatedEnemies();
        checkHazardsAndVictory();
        checkGameOver();
        renderFrame();
    }

    private void resolveExplosions() {
        List<Explosion> newExplosions = ChainReaction.resolve(bombs, currentMap);
        for (Explosion exp : newExplosions) {
            explosions.add(exp);
            // Munculkan Power-Up dari block yang hancur
            List<PowerUp> drops = powerUpDropper.dropFrom(exp.getDestroyedBlocks());
            powerUpField.addAll(drops);
        }
    }

    private void cleanupDefeatedEnemies() {
        Iterator<Enemy> it = enemies.iterator();
        while (it.hasNext()) {
            Enemy enemy = it.next();
            if (!enemy.isActive()) {
                addScore(enemy.getScoreValue());
                statusMessage = "Musuh dikalahkan! +" + enemy.getScoreValue() + " poin";
                it.remove();
            }
        }
    }

    private void checkHazardsAndVictory() {
        if (player == null || !player.isAlive() || player.needsRespawn()) {
            return;
        }

        Position playerPos = player.getPosition();
        Tile currentTile = currentMap.getTile(playerPos);

        // Cek bahaya LavaTile saat ERUPTING (maksimal 1 damage per nomor erupsi)
        if (currentTile instanceof LavaTile lava && lava.isHazardous()) {
            int eruptionId = lava.eruptionCount();
            Integer lastHit = lastLavaEruptionHit.get(lava);
            if (lastHit == null || lastHit != eruptionId) {
                lastLavaEruptionHit.put(lava, eruptionId);
                damagePlayer();
            }
        }
    }

    private void damagePlayer() {
        if (player != null && player.takeDamage(1)) {
            statusMessage = "Terkena serangan! Sisa nyawa: " + player.getLives();
        }
    }

    private Position findSafeRespawnPosition() {
        if (currentMap.isWalkable(playerSpawn) && !currentMap.getTile(playerSpawn).isHazardous()) {
            return playerSpawn;
        }
        for (int r = 0; r < currentMap.rows(); r++) {
            for (int c = 0; c < currentMap.cols(); c++) {
                Position p = new Position(r, c);
                if (currentMap.isWalkable(p) && !currentMap.getTile(p).isHazardous()) {
                    return p;
                }
            }
        }
        return playerSpawn;
    }

    // ===== Rendering (bomberman.view) =====

    private synchronized void initRenderer() {
        if (renderer == null) {
            renderer = AnsiTerminalRenderer.forSystemOut();
            renderer.init();
        }
    }

    private synchronized void closeRenderer() {
        if (renderer != null) {
            try {
                renderer.close();
            } catch (Exception ignored) {
            }
            renderer = null;
        }
    }

    public synchronized void renderFrame() {
        if (renderer == null || currentMap == null || player == null) {
            return;
        }

        List<Sprite> sprites = new ArrayList<>();

        // 1. Power-Ups
        for (PowerUp pu : powerUpField.getAll()) {
            if (pu.isActive()) {
                sprites.add(Sprite.powerUp(pu.getPosition(), symbolForPowerUp(pu.getType())));
            }
        }

        // 2. Bom aktif
        for (Bomb b : bombs) {
            if (b.isActive()) {
                sprites.add(Sprite.bomb(b.getPosition()));
            }
        }

        // 3. Enemies & Boss (beserta warning/attack tiles)
        for (Enemy e : enemies) {
            if (!e.isActive()) {
                continue;
            }
            if (e instanceof BossEnemy boss) {
                sprites.add(Sprite.boss(boss.getPosition()));
                if (boss.getState() == BossState.WARNING) {
                    for (Position w : boss.getWarningTiles()) {
                        sprites.add(Sprite.warning(w));
                    }
                } else if (boss.getState() == BossState.ATTACKING) {
                    for (Position atk : boss.getActiveAttackTiles()) {
                        sprites.add(Sprite.explosion(atk));
                    }
                }
            } else if (e instanceof NormalEnemy normal && normal.isChaseEnemy()) {
                sprites.add(Sprite.chaseEnemy(e.getPosition()));
            } else {
                sprites.add(Sprite.enemy(e.getPosition()));
            }
        }

        // 4. Player
        if (player.isAlive() && !player.needsRespawn()) {
            sprites.add(Sprite.player(player.getPosition()));
        }

        // 5. Explosions
        for (Explosion exp : explosions) {
            if (exp.isActive()) {
                for (Position cell : exp.getArea()) {
                    sprites.add(Sprite.explosion(cell));
                }
            }
        }

        HudInfo hud = new HudInfo(
                player.getLives(),
                score,
                (int) Math.ceil(timeRemaining),
                player.getSelectedBombType().name(),
                statusMessage
        );

        renderer.render(new RenderSnapshot(currentMap, sprites, hud));
    }

    private char symbolForPowerUp(PowerUpType type) {
        return switch (type) {
            case BOMB_UP -> '+';
            case FIRE_UP -> 'f';
            case SPEED_UP -> 's';
            case REMOTE_DETONATOR -> 'r';
            case HEART -> 'h';
        };
    }

    // ===== Skor, Game Over, dan Pause =====

    public synchronized void addScore(int points) {
        this.score += points;
        logger.info("Added " + points + " points. Current score: " + this.score);
    }

    public void calculateTimeBonus() {
        int timeBonus = ((int) Math.ceil(this.timeRemaining)) * 10;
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
        } else if (timeRemaining <= 0) {
            logger.info("Time is up. Game Over.");
            setGameState(GameState.LOSE);
        } else if (enemies.isEmpty() && player != null && currentMap.exits().contains(player.getPosition())) {
            logger.info("All enemies defeated and player reached exit! Victory!");
            calculateTimeBonus();
            int lifeBonus = player.getLives() * 100;
            addScore(lifeBonus);
            setGameState(GameState.WIN);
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
            closeRenderer();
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
            initializeGame();
            if (getGameState() == GameState.PLAYING) {
                resume();
            }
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
        initRenderer();
        renderFrame();
    }

    private void returnToMenu() {
        logger.info("Returning to main menu.");
        closeRenderer();
        setGameState(GameState.MENU);
    }
}