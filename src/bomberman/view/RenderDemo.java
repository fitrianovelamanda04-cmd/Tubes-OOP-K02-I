package bomberman.view;

import bomberman.model.Position;
import bomberman.model.environment.EnvironmentManager;
import bomberman.model.environment.RedMountainTiles;
import bomberman.model.map.GameMap;
import bomberman.model.map.MapException;
import bomberman.model.map.MapLoader;
import bomberman.model.map.MapValidator;
import bomberman.model.map.TileFactory;
import java.nio.file.Path;
import java.util.List;

public final class RenderDemo {

    private RenderDemo() { }

    public static void main(String[] args) throws Exception {
        String file = args.length > 0 && !args[0].startsWith("--") ? args[0] : "config/red-mountain.txt";
        boolean snapshot = java.util.Arrays.asList(args).contains("--snapshot");
        int seconds = 15;
        if (args.length > 1 && !args[1].startsWith("--")) {
            try {
                seconds = Math.max(1, Integer.parseInt(args[1]));
            } catch (NumberFormatException e) {
                System.err.println("Durasi harus berupa angka (detik): " + args[1]);
                return;
            }
        }

        GameMap map;
        try {
            TileFactory factory = new TileFactory();
            RedMountainTiles.registerOn(factory);
            map = new MapLoader(factory).load(Path.of(file));
            new MapValidator().validate(map);
        } catch (MapException e) {
            System.err.println("Map tidak valid: " + e.getMessage());
            return;
        }
        EnvironmentManager env = EnvironmentManager.fromMap(map);

        if (snapshot) {
            printSnapshots(map, env);
        } else {
            runAnimation(map, env, seconds);
        }
    }

    private static RenderSnapshot snapshotAt(GameMap map, int step, int timeLeft) {
        Position player = map.playerSpawns().get(0).plus(0, Math.min(step, 3));
        List<Sprite> sprites = new java.util.ArrayList<>();
        sprites.add(Sprite.player(player));
        for (int i = 0; i < map.enemySpawns().size(); i++) {
            Position p = map.enemySpawns().get(i);
            sprites.add(map.isChaseSpawn(p) ? Sprite.chaseEnemy(p) : Sprite.enemy(p));
        }
        map.bossSpawns().forEach(p -> sprites.add(Sprite.boss(p)));
        HudInfo hud = new HudInfo(3, step * 10, timeLeft, "NORMAL", "PLAYING");
        return new RenderSnapshot(map, sprites, hud);
    }

    private static void printSnapshots(GameMap map, EnvironmentManager env) {
        double[] advance = {0.0, 3.5, 1.0};
        String[] label = {"t=0.0 s (DORMANT)", "t=3.5 s (WARNING)", "t=4.5 s (ERUPTING)"};
        for (int i = 0; i < advance.length; i++) {
            env.updateAll(advance[i]);
            System.out.println("--- " + label[i]);
            System.out.print(FrameComposer.compose(snapshotAt(map, i, 300 - i)).toPlainText());
        }
    }

    private static void runAnimation(GameMap map, EnvironmentManager env, int seconds) throws InterruptedException {
        try (GameRenderer renderer = AnsiTerminalRenderer.forSystemOut()) {
            renderer.init();
            final long frameMillis = 100;
            double dt = frameMillis / 1000.0;
            int frames = seconds * 10;
            for (int f = 0; f < frames; f++) {
                env.updateAll(dt);
                renderer.render(snapshotAt(map, f / 10, 300 - f / 10));
                Thread.sleep(frameMillis);
            }
        }
    }
}