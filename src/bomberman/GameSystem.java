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
import bomberman.view.AnsiColor;
import bomberman.view.AnsiTerminalRenderer;
import bomberman.view.GameRenderer;
import bomberman.view.BossView;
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
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public class GameSystem {
    private static final String DEFAULT_MAP_PATH = "config/red-mountain.txt";
    private static final int DEFAULT_TIME_SECONDS = 180;
    private static final String DEFAULT_STATUS = "W/A/S/D: Gerak | SPACE: Bom | R: Detonate | 1/2/3: Tipe Bom | P: Pause";
    private static final String DEFAULT_STATUS_MULTI = "P1: WASD/B/R/123 | P2: Arrows/Enter/O/789 | P: Pause";
    private static final long STATUS_DURATION_MS = 3000L;

    private final Logger logger;
    private final Scanner scanner;

    private GameMap currentMap;
    private EnvironmentManager environmentManager;
    private final List<PlayerSlot> players = new ArrayList<>();
    private Position playerSpawn;
    private int playerCount = 1;

    private static final class PlayerSlot {
        private final Player player;
        private final EnemyHitTracker hitTracker = new EnemyHitTracker();
        private final Map<LavaTile, Integer> lastLavaEruptionHit = new IdentityHashMap<>();
        private long lastMoveTimeMillis;

        private PlayerSlot(Position spawn) {
            player = new Player(spawn, Direction.DOWN);
        }
    }

    private final List<Enemy> enemies;
    private final List<Bomb> bombs;
    private final List<Explosion> explosions;
    private final PowerUpField powerUpField;
    private final PowerUpDropper powerUpDropper;
    private long nextExplosionId = 1L;

    private int score;
    private double timeRemaining;
    private String statusMessage;
    private long statusSeq;
    // Pesan status hanya tampil sebentar, lalu kembali ke petunjuk tombol.
    private long statusExpiresAt = 0L;
    private volatile GameState gameState;

    private GameRenderer renderer;
    private String mapPath; 

    // Pembuat renderer. Terminal: AnsiTerminalRenderer baru tiap kali dibuka. GUI: renderer Swing yang sama.
    private final Supplier<GameRenderer> rendererFactory;
    // true = mode terminal (thread input terminal + menu teks). false = mode GUI (input dari jendela).
    private final boolean terminalMode;
    private final List<GameStateListener> stateListeners = new CopyOnWriteArrayList<>();
    // Hanya dipakai mode GUI, supaya restart tidak menjalankan thread loop ganda.
    private Thread enemyThread;
    private Thread bombAndMapThread;

    /** Mode terminal (perilaku lama, tidak berubah). */
    public GameSystem() {
        this(new Scanner(System.in));
    }

    /** Mode terminal dengan Scanner bersama (dipakai MainMenu agar tidak ada dua Scanner). */
    GameSystem(Scanner scanner) {
        this(AnsiTerminalRenderer::forSystemOut, true, scanner);
    }

    /**
     * @param rendererFactory pembuat renderer yang dipakai game
     * @param terminalMode    true: baca keyboard dari terminal dan pakai menu teks; false: mode GUI
     */
    public GameSystem(Supplier<GameRenderer> rendererFactory, boolean terminalMode) {
        this(rendererFactory, terminalMode, new Scanner(System.in));
    }

    private GameSystem(Supplier<GameRenderer> rendererFactory, boolean terminalMode, Scanner scanner) {
        this.rendererFactory = rendererFactory;
        this.terminalMode = terminalMode;
        this.logger = Logger.getLogger(GameSystem.class.getName());
        this.scanner = scanner;
        this.enemies = new ArrayList<>();
        this.bombs = new ArrayList<>();
        this.explosions = new ArrayList<>();
        this.powerUpField = new PowerUpField();
        this.powerUpDropper = new PowerUpDropper();
        this.score = 0;
        this.timeRemaining = DEFAULT_TIME_SECONDS;
        this.statusMessage = "PLAYING";
        this.gameState = GameState.MENU;
    }

    public synchronized void initializeGame() {
        initializeGame(1);
    }

    public synchronized void initializeGame(int playerCount) {
        if (playerCount != 1 && playerCount != 2) {
            throw new IllegalArgumentException("Player count must be 1 or 2.");
        }
        this.playerCount = playerCount;
        logger.info("Initializing Nangor Blast game system...");
        this.score = 0;
        this.timeRemaining = DEFAULT_TIME_SECONDS;
        this.enemies.clear();
        this.bombs.clear();
        this.explosions.clear();
        this.powerUpField.clear();
        this.players.clear();
        this.nextExplosionId = 1L;
        this.statusMessage = defaultStatus();
        this.statusExpiresAt = 0L;

        this.currentMap = loadMap(mapPath != null ? mapPath : DEFAULT_MAP_PATH); //B03
        if (this.currentMap != null) {
            this.environmentManager = EnvironmentManager.fromMap(this.currentMap);
            this.playerSpawn = this.currentMap.playerSpawns().get(0);
            for (int i = 0; i < playerCount; i++) {
                players.add(new PlayerSlot(playerSpawn));
            }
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
        initializeGame(playerCount);
        startGameProcess();
    }

    public GameState getGameState() {
        return this.gameState;
    }

    public void setGameState(GameState gameState) {
        GameState old = this.gameState;
        logger.info("Changing GameState from " + old + " to " + gameState);
        this.gameState = gameState;
        if (old != gameState) {
            for (GameStateListener listener : stateListeners) {
                listener.onStateChanged(old, gameState);
            }
        }
    }

    public void addStateListener(GameStateListener listener) {
        stateListeners.add(listener);
    }

    public void startGameProcess() {
        if (this.gameState != GameState.PLAYING) {
            logger.warning("Cannot start game process. Current state: " + this.gameState);
            return;
        }

        initRenderer();
        renderFrame();

        if (!terminalMode) {
            startLoopThreadsForGui();
            return;
        }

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

    // Mode GUI: hanya thread enemy dan bomb/map; input datang dari event keyboard jendela.
    // Method kembali segera (tidak join), jadi aman dipanggil dari thread Swing.
    private synchronized void startLoopThreadsForGui() {
        logger.info("Starting game threads for GUI (EnemyLoop, BombAndMapLoop)...");
        if (enemyThread == null || !enemyThread.isAlive()) {
            enemyThread = new Thread(new EnemyLoop(this), "EnemyLoopThread");
            enemyThread.setDaemon(true);
            enemyThread.start();
        }
        if (bombAndMapThread == null || !bombAndMapThread.isAlive()) {
            bombAndMapThread = new Thread(new BombAndMapLoop(this), "BombAndMapThread");
            bombAndMapThread.setDaemon(true);
            bombAndMapThread.start();
        }
    }

    // ===== Input Player =====

    public synchronized int getPlayerCount() {
        return playerCount;
    }

    private boolean isActive(Player player) {
        return player.isAlive() && !player.needsRespawn();
    }

    private String playerLabel(Player player) {
        if (playerCount == 1) {
            return "";
        }
        return player == players.get(0).player ? "P1: " : "P2: ";
    }

    public synchronized void handlePlayerMove(Direction direction) {
        handlePlayerMove(0, direction);
    }

    public synchronized void handlePlayerMove(int playerIndex, Direction direction) {
        if (gameState != GameState.PLAYING || playerIndex < 0 || playerIndex >= players.size()) {
            return;
        }
        PlayerSlot slot = players.get(playerIndex);
        Player player = slot.player;
        if (!isActive(player)) {
            return;
        }

        long now = System.currentTimeMillis();
        long minIntervalMillis = (long) (1000.0 / player.getSpeed());
        if (now - slot.lastMoveTimeMillis < minIntervalMillis) {
            return;
        }

        Position current = player.getPosition();
        Position target = direction.step(current);

        // Cek apakah tile target ditempati musuh aktif (blocked entry tetap dihitung kontak oleh EnemyHitTracker)
        for (Enemy enemy : enemies) {
            if (enemy.isActive() && enemy.getPosition().equals(target)) {
                if (slot.hitTracker.tryContactHit(enemy, current, true, player.isInvulnerable())) {
                    damagePlayer(player);
                }
                checkGameOver();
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
            if (player.canKickBomb() && !targetBomb.isSliding()
                    && canBombMoveTo(direction.step(target))) {
                targetBomb.kick(direction);
                slot.lastMoveTimeMillis = now;
                setStatus(playerLabel(player) + "Bom ditendang ke arah " + direction + "!");
            }
            renderFrame();
            return;
        }

        player.moveTo(target);
        slot.lastMoveTimeMillis = now;

        // Ambil Power-Up jika ada di tile tujuan
        Optional<PowerUpType> collected = powerUpField.collectAt(target, player);
        if (collected.isPresent()) {
            addScore(50);
            setStatus(playerLabel(player) + "Power-Up didapat: " + collected.get());
        }

        checkHazard(slot);
        checkGameOver();
        renderFrame();
    }

    public synchronized void handlePlaceBomb() {
        handlePlaceBomb(0);
    }

    public synchronized void handlePlaceBomb(int playerIndex) {
        if (gameState != GameState.PLAYING || playerIndex < 0 || playerIndex >= players.size()) {
            return;
        }
        PlayerSlot slot = players.get(playerIndex);
        Player player = slot.player;
        if (!isActive(player)) {
            return;
        }
        Position pos = player.getPosition();
        if (isOccupiedByBomb(pos)) {
            setStatus(playerLabel(player) + "Sudah ada bom di posisi ini!");
            renderFrame();
            return;
        }
        Optional<Bomb> placed = player.placeBomb();
        if (placed.isPresent()) {
            bombs.add(placed.get());
            setStatus(playerLabel(player) + "Bom " + placed.get().getType() + " dipasang!");
        } else {
            setStatus(playerLabel(player) + "Kapasitas bom penuh!");
        }
        renderFrame();
    }

    public synchronized void handleDetonateRemote() {
        handleDetonateRemote(0);
    }

    public synchronized void handleDetonateRemote(int playerIndex) {
        if (gameState != GameState.PLAYING || playerIndex < 0 || playerIndex >= players.size()) {
            return;
        }
        PlayerSlot slot = players.get(playerIndex);
        Player player = slot.player;
        if (!isActive(player)) {
            return;
        }
        int triggered = ChainReaction.detonateRemote(bombs, player);
        if (triggered > 0) {
            setStatus(playerLabel(player) + "Remote Bomb diledakkan!");
            resolveExplosions();
        } else {
            setStatus(playerLabel(player) + "Tidak ada Remote Bomb aktif.");
        }
        renderFrame();
    }

    public synchronized void handleSelectBombType(BombType type) {
        handleSelectBombType(0, type);
    }

    public synchronized void handleSelectBombType(int playerIndex, BombType type) {
        if (gameState != GameState.PLAYING || playerIndex < 0 || playerIndex >= players.size()) {
            return;
        }
        PlayerSlot slot = players.get(playerIndex);
        Player player = slot.player;
        if (!isActive(player)) {
            return;
        }
        if (player.selectBombType(type)) {
            setStatus(playerLabel(player) + "Tipe bom dipilih: " + type);
        } else {
            setStatus(playerLabel(player) + "Remote Bomb belum terbuka (butuh Remote Detonator)!");
        }
        renderFrame();
    }

    private boolean isOccupiedByBomb(Position p) {
        return getBombAt(p) != null;
    }

    private Bomb getBombAt(Position p) {
        for (int i = 0; i < bombs.size(); i++) {
            Bomb bomb = bombs.get(i);
            if (bomb.occupies(p)) {
                return bomb;
            }
        }
        return null;
    }

    private boolean canBombMoveTo(Position nextPos) {
        if (currentMap == null || !currentMap.isWalkable(nextPos) || isOccupiedByBomb(nextPos)) {
            return false;
        }
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i).player;
            if (isActive(player) && player.getPosition().equals(nextPos)) {
                return false;
            }
        }
        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (enemy.isActive() && enemy.getPosition().equals(nextPos)) {
                return false;
            }
        }
        return true;
    }

    private void updateSlidingBombs(double dt) {
        for (int i = 0; i < bombs.size(); i++) {
            Bomb bomb = bombs.get(i);
            if (bomb.isSliding() && bomb.advanceSlideTimer(dt)) {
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
        if (gameState != GameState.PLAYING || players.isEmpty() || currentMap == null) {
            return;
        }

        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (!enemy.isActive()) {
                continue;
            }
            Player target = nearestPlayer(enemy.getPosition());
            if (target != null) {
                enemy.update(dt, currentMap, target.getPosition());
            }

            for (int j = 0; j < players.size(); j++) {
                PlayerSlot slot = players.get(j);
                Player player = slot.player;
                if (!isActive(player)) {
                    continue;
                }
                Position playerPos = player.getPosition();
                if (slot.hitTracker.tryContactHit(enemy, playerPos, false, player.isInvulnerable())) {
                    damagePlayer(player);
                }
                if (isActive(player) && enemy instanceof BossEnemy boss
                        && slot.hitTracker.tryBossAttackHit(boss, playerPos, player.isInvulnerable())) {
                    damagePlayer(player);
                }
            }
        }

        cleanupDefeatedEnemies();
        checkGameOver();
        renderFrame();
    }

    private Player nearestPlayer(Position position) {
        Player nearest = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i).player;
            if (!isActive(player)) {
                continue;
            }
            Position p = player.getPosition();
            int distance = Math.abs(position.row() - p.row()) + Math.abs(position.col() - p.col());
            if (distance < bestDistance) {
                nearest = player;
                bestDistance = distance;
            }
        }
        return nearest;
    }

    // ===== Update Loop: Bomb, Explosion, Lava, Timer, Respawn =====

    public synchronized void updateWorld(double dt) {
        if (this.gameState != GameState.PLAYING || players.isEmpty() || currentMap == null) {
            return;
        }

        // 1. Update timer permainan & timer invulnerability player
        timeRemaining = Math.max(0.0, timeRemaining - dt);
        for (int i = 0; i < players.size(); i++) {
            PlayerSlot slot = players.get(i);
            Player player = slot.player;
            player.update(dt);

            // Respawn player jika sedang menunggu respawn
            if (player.needsRespawn() && player.isAlive()) {
                player.respawn(findSafeRespawnPosition());
                slot.hitTracker.reset();
                setStatus(playerLabel(player) + "Respawn! Kebal sementara.");
            }
        }

        // 2. Update Environment (LavaTile siklus DORMANT -> WARNING -> ERUPTING)
        if (environmentManager != null) {
            environmentManager.updateAll(dt);
        }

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

            for (int i = 0; i < players.size(); i++) {
                Player player = players.get(i).player;
                if (isActive(player) && exp.covers(player.getPosition()) && exp.registerHit(player)) {
                    damagePlayer(player);
                }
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
        for (int i = 0; i < players.size(); i++) {
            checkHazard(players.get(i));
        }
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
                setStatus("Musuh dikalahkan! +" + enemy.getScoreValue() + " poin");
                it.remove();
            }
        }
    }

    private void checkHazard(PlayerSlot slot) {
        Player player = slot.player;
        if (!isActive(player)) {
            return;
        }

        Position playerPos = player.getPosition();
        Tile currentTile = currentMap.getTile(playerPos);

        // Cek bahaya LavaTile saat ERUPTING (maksimal 1 damage per nomor erupsi)
        if (currentTile instanceof LavaTile lava && lava.isHazardous()) {
            int eruptionId = lava.eruptionCount();
            Integer lastHit = slot.lastLavaEruptionHit.get(lava);
            if (lastHit == null || lastHit != eruptionId) {
                slot.lastLavaEruptionHit.put(lava, eruptionId);
                damagePlayer(player);
            }
        }
    }

    private void damagePlayer(Player player) {
        if (player.takeDamage(1)) {
            setStatus(playerLabel(player) + "Terkena serangan! Sisa nyawa: " + player.getLives());
            if (playerCount == 2 && !player.isAlive()) {
                ChainReaction.detonateRemote(bombs, player);
            }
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
            renderer = rendererFactory.get();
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
        if (renderer == null || currentMap == null || players.isEmpty()) {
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
                char bombSymbol = 'o';
                if (!terminalMode) {
                    // Hanya mode GUI: 'u' = bom Pumped, 'm' = bom Remote (terminal tetap 'o')
                    bombSymbol = switch (b.getType()) {
                        case PUMPED -> 'u';
                        case REMOTE -> 'm';
                        default -> 'o';
                    };
                }
                sprites.add(new Sprite(b.getPosition(), bombSymbol, AnsiColor.WHITE, Sprite.LAYER_BOMB));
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
                        // Mode GUI: 'x' = area serangan boss (digambar berbeda dari ledakan bom '*')
                        sprites.add(terminalMode ? Sprite.explosion(atk)
                                : new Sprite(atk, 'x', AnsiColor.BRIGHT_RED, Sprite.LAYER_EXPLOSION));
                    }
                }
            } else if (e instanceof NormalEnemy normal && normal.isChaseEnemy()) {
                sprites.add(Sprite.chaseEnemy(e.getPosition()));
            } else {
                sprites.add(Sprite.enemy(e.getPosition()));
            }
        }

        // 4. Player
        Player first = players.get(0).player;
        Player second = playerCount == 2 ? players.get(1).player : null;
        if (!terminalMode) {
            // Mode GUI: tiap pemain selalu punya sprite sendiri (juga saat menumpuk), dengan simbol
            // khusus saat kebal supaya GUI bisa membuatnya berkedip.
            // P1: 'P' / 'Q' (kebal). P2: '2' / '@' (kebal).
            if (isActive(first)) {
                sprites.add(new Sprite(first.getPosition(), first.isInvulnerable() ? 'Q' : 'P',
                        AnsiColor.GREEN, Sprite.LAYER_PLAYER));
            }
            if (second != null && isActive(second)) {
                sprites.add(new Sprite(second.getPosition(), second.isInvulnerable() ? '@' : '2',
                        AnsiColor.BLUE, Sprite.LAYER_PLAYER));
            }
        } else if (second != null && isActive(first) && isActive(second)
                && first.getPosition().equals(second.getPosition())) {
            sprites.add(Sprite.overlap(first.getPosition()));
        } else {
            if (isActive(first)) {
                sprites.add(second == null ? Sprite.player(first.getPosition()) : Sprite.playerOne(first.getPosition()));
            }
            if (second != null && isActive(second)) {
                sprites.add(Sprite.playerTwo(second.getPosition()));
            }
        }

        // 5. Explosions
        for (Explosion exp : explosions) {
            if (exp.isActive()) {
                for (Position cell : exp.getArea()) {
                    sprites.add(Sprite.explosion(cell));
                }
            }
        }

        int bossHp = 0;
        int bossMaxHp = 0;
        double bossVulnLeft = 0.0;
        BossView bossView = null;
        for (Enemy e : enemies) {
            if (e instanceof BossEnemy boss && boss.isActive()) {
                bossHp = Math.max(0, boss.getHealth());
                bossMaxHp = boss.getMaxHealth();
                bossView = buildBossView(boss);
                if (boss.isVulnerable()) {
                    // jendela rentan berakhir saat sisa cooldown tinggal (COOLDOWN - VULNERABLE) detik
                    bossVulnLeft = Math.max(0.05, boss.getStateTimeRemaining()
                            - (BossEnemy.COOLDOWN_SECONDS - BossEnemy.VULNERABLE_SECONDS));
                }
                break;
            }
        }
        HudInfo hud = new HudInfo(
                first.getLives(),
                score,
                (int) Math.ceil(timeRemaining),
                first.getSelectedBombType().name(),
                currentStatus(),
                statusSeq,
                bossHp,
                bossMaxHp,
                bossVulnLeft,
                bossView,
                second == null ? -1 : second.getLives(),
                second == null ? "" : second.getSelectedBombType().name()
        );

        renderer.render(new RenderSnapshot(currentMap, sprites, hud));
    }

    private BossView buildBossView(BossEnemy boss) {
        BossState st = boss.getState();
        var attack = boss.getCurrentAttack();
        int phase = boss.getCurrentPhase();
        var dir = (st == BossState.WARNING || st == BossState.ATTACKING) ? boss.getLockedDirection() : boss.getDirection();
        double total = switch (st) {
            case WARNING -> BossEnemy.WARNING_SECONDS;
            case ATTACKING -> attack != null ? attack.durationSeconds(phase) : 1.0;
            case COOLDOWN -> BossEnemy.COOLDOWN_SECONDS;
            default -> 0.0;
        };
        return new BossView(st.name(), attack == null ? "" : attack.getClass().getSimpleName(), phase,
                dir.deltaRow(), dir.deltaCol(), boss.getStateTimeRemaining(), total);
    }

    private void setStatus(String message) {
        this.statusMessage = message;
        this.statusSeq++;
        this.statusExpiresAt = System.currentTimeMillis() + STATUS_DURATION_MS;
    }

    private String currentStatus() {
        return System.currentTimeMillis() < statusExpiresAt ? statusMessage : defaultStatus();
    }

    // Petunjuk tombol bawaan, mengikuti jumlah pemain.
    private String defaultStatus() {
        return playerCount == 2 ? DEFAULT_STATUS_MULTI : DEFAULT_STATUS;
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
        if (gameState != GameState.PLAYING || players.isEmpty()) {
            return;
        }

        int totalLives = 0;
        boolean atExit = false;
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i).player;
            totalLives += player.getLives();
            if (isActive(player) && currentMap.exits().contains(player.getPosition())) {
                atExit = true;
            }
        }
        if (totalLives == 0 || timeRemaining <= 0) {
            setGameState(GameState.LOSE);
            return;
        }

        boolean enemiesDefeated = true;
        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (enemy.isActive() && (playerCount == 1 || enemy instanceof BossEnemy)) {
                enemiesDefeated = false;
                break;
            }
        }
        if (enemiesDefeated && atExit) {
            calculateTimeBonus();
            addScore(totalLives * 100);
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
        synchronized (this) {
            if (gameState != GameState.PLAYING) {
                return;
            }
            logger.info("Game paused.");
            setGameState(GameState.PAUSED);
            closeRenderer();
        }
        showPauseMenu();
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
            initializeGame(playerCount);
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

    synchronized void returnToMenu() {
        logger.info("Returning to main menu.");
        setGameState(GameState.MENU);
        closeRenderer();
    }

    // ===== Kontrol non-blocking (dipakai GUI; tidak membaca Scanner / System.out) =====

    /** Mulai game baru dari awal (state MENU/WIN/LOSE/PAUSED). */
    public synchronized void startNewGame() {
        startNewGame(playerCount);
    }

    /** Mulai game baru dengan 1 (Single Player) atau 2 pemain (Local Multiplayer co-op). */
    public synchronized void startNewGame(int playerCount) {
        initializeGame(playerCount);
        if (getGameState() == GameState.PLAYING) {
            startGameProcess();
        }
    }

    public synchronized void pauseGame() {
        if (this.gameState == GameState.PLAYING) {
            logger.info("Game paused (GUI).");
            setGameState(GameState.PAUSED);
        }
    }

    public synchronized void resumeGame() {
        if (this.gameState == GameState.PAUSED) {
            logger.info("Game resumed (GUI).");
            setGameState(GameState.PLAYING);
            renderFrame();
        }
    }

    public synchronized void returnToMainMenu() {
        logger.info("Returning to main menu (GUI).");
        setGameState(GameState.MENU);
    }
}
