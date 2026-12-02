package bomberman;

import bomberman.model.BombType;
import bomberman.model.Direction;
import java.util.logging.Level;
import java.util.logging.Logger;

public class UserInputHandler implements Runnable {
    private final Logger logger;
    private final GameSystem gameSystem;
    private final boolean isWindows;

    public UserInputHandler(GameSystem gameSystem) {
        this.logger = Logger.getLogger(UserInputHandler.class.getName());
        this.gameSystem = gameSystem;
        this.isWindows = System.getProperty("os.name").toLowerCase().contains("win");
    }

    @Override
    public void run() {
        logger.info("UserInputHandler thread started.");
        if (isWindows) {
            setWindowsRawMode(true);
        } else {
            setUnixRawMode(true);
        }

        try {
            while (gameSystem.getGameState() == GameState.PLAYING || gameSystem.getGameState() == GameState.PAUSED) {
                if (gameSystem.getGameState() == GameState.PLAYING) {
                    if (System.in.available() > 0) {
                        int ch = System.in.read();
                        if (ch == -1) break;
                        if (ch == 3) {
                            System.exit(0);
                        }
                        processKey((char) ch);
                    } else {
                        Thread.sleep(15);
                    }
                } else {
                    Thread.sleep(100);
                }
            }
        } catch (Exception e) {
            logger.log(Level.WARNING, "Input loop interrupted", e);
        } finally {
            if (isWindows) {
                setWindowsRawMode(false);
            } else {
                setUnixRawMode(false);
            }
        }
        logger.info("UserInputHandler thread stopped.");
    }

    private void processKey(char key) {
        String action = String.valueOf(key).toUpperCase();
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
        } else if (key == ' ' || "B".equals(action)) {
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

    private void setWindowsRawMode(boolean enable) {
        // Menggunakan script PowerShell dengan inheritIO() langsung ke konsol aktif
        String op = enable ? "($m -band (-bnot 6))" : "($m -bor 6)";
        String ps =
            "$cs = @'\n" +
            "using System;\n" +
            "using System.Runtime.InteropServices;\n" +
            "public class ConMode {\n" +
            "  [DllImport(\"kernel32.dll\")] public static extern IntPtr GetStdHandle(int h);\n" +
            "  [DllImport(\"kernel32.dll\")] public static extern bool GetConsoleMode(IntPtr h, out uint m);\n" +
            "  [DllImport(\"kernel32.dll\")] public static extern bool SetConsoleMode(IntPtr h, uint m);\n" +
            "}\n" +
            "'@\n" +
            "Add-Type -TypeDefinition $cs\n" +
            "$h = [ConMode]::GetStdHandle(-10)\n" +
            "$m = [uint32]0\n" +
            "[ConMode]::GetConsoleMode($h, [ref]$m) | Out-Null\n" +
            "[ConMode]::SetConsoleMode($h, [uint32]" + op + ") | Out-Null";
        try {
            String encoded = java.util.Base64.getEncoder().encodeToString(ps.getBytes(java.nio.charset.StandardCharsets.UTF_16LE));
            new ProcessBuilder("powershell", "-NoProfile", "-EncodedCommand", encoded)
                .inheritIO()
                .start()
                .waitFor();
        } catch (Exception ignored) {}
    }

    private void setUnixRawMode(boolean enable) {
        try {
            String cmd = enable ? "stty raw -echo < /dev/tty" : "stty cooked echo < /dev/tty";
            new ProcessBuilder("sh", "-c", cmd).inheritIO().start().waitFor();
        } catch (Exception ignored) {}
    }
}