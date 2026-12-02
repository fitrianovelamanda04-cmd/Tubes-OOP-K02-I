package bomberman;

import bomberman.model.BombType;
import bomberman.model.Direction;
import java.io.IOException;
import java.io.InputStream;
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
        boolean rawModeEnabled = enableRawMode();

        try {
            InputStream in = System.in;
            while (gameSystem.getGameState() == GameState.PLAYING || gameSystem.getGameState() == GameState.PAUSED) {
                if (gameSystem.getGameState() == GameState.PLAYING) {
                    if (in.available() > 0) {
                        int ch = in.read();
                        if (ch == -1) {
                            break;
                        }

                        if (ch == '\r' || ch == '\n') {
                            continue;
                        }
                        handleKey((char) ch);
                    } else {
                        Thread.sleep(20);
                    }
                } else {
                    Thread.sleep(100);
                }
            }
        } catch (IOException e) {
            logger.warning("Error reading user input: " + e.getMessage());
        } catch (InterruptedException e) {
            logger.warning("UserInputHandler interrupted.");
            Thread.currentThread().interrupt();
        } finally {
            if (rawModeEnabled) {
                disableRawMode();
            }
            logger.info("UserInputHandler thread stopped.");
        }
    }

    private void handleKey(char key) {
        char upper = Character.toUpperCase(key);
        logger.fine("Player key pressed: " + upper);

        if (upper == 'P') {
            if (rawModeEnabledCheck()) {
                disableRawMode();
            }
            gameSystem.pause();
            if (gameSystem.getGameState() == GameState.PLAYING) {
                enableRawMode();
            }
        } else if (upper == 'W') {
            gameSystem.handlePlayerMove(Direction.UP);
        } else if (upper == 'S') {
            gameSystem.handlePlayerMove(Direction.DOWN);
        } else if (upper == 'A') {
            gameSystem.handlePlayerMove(Direction.LEFT);
        } else if (upper == 'D') {
            gameSystem.handlePlayerMove(Direction.RIGHT);
        } else if (key == ' ' || upper == 'B') {
            gameSystem.handlePlaceBomb();
        } else if (upper == 'R') {
            gameSystem.handleDetonateRemote();
        } else if (upper == '1') {
            gameSystem.handleSelectBombType(BombType.NORMAL);
        } else if (upper == '2') {
            gameSystem.handleSelectBombType(BombType.PUMPED);
        } else if (upper == '3') {
            gameSystem.handleSelectBombType(BombType.REMOTE);
        }
    }

    private boolean isRaw = false;

    private boolean rawModeEnabledCheck() {
        return isRaw;
    }

    
    private boolean enableRawMode() {
        String os = System.getProperty("os.name", "").toLowerCase();
        try {
            if (os.contains("win")) {
                String psScript =
                    "$signature = '[DllImport(\"kernel32.dll\")] public static extern IntPtr GetStdHandle(int nStdHandle);" +
                    "[DllImport(\"kernel32.dll\")] public static extern bool GetConsoleMode(IntPtr hConsoleHandle, out uint lpMode);" +
                    "[DllImport(\"kernel32.dll\")] public static extern bool SetConsoleMode(IntPtr hConsoleHandle, uint dwMode);';" +
                    "$k32 = Add-Type -MemberDefinition $signature -Name 'Win32Console' -Namespace 'Native' -PassThru;" +
                    "$h = $k32::GetStdHandle(-10); $m = 0; $k32::GetConsoleMode($h, [ref]$m) | Out-Null;" +
                    "$k32::SetConsoleMode($h, ($m -band (-bnot 6))) | Out-Null;";
                Process p = new ProcessBuilder("powershell", "-NoProfile", "-Command", psScript)
                        .inheritIO()
                        .start();
                isRaw = (p.waitFor() == 0);
            } else {
                Process p = new ProcessBuilder("sh", "-c", "stty -icanon -echo min 1 < /dev/tty")
                        .inheritIO()
                        .start();
                isRaw = (p.waitFor() == 0);
            }
        } catch (Exception e) {
            logger.fine("Raw mode tidak didukung di terminal ini, fallback ke mode standar.");
            isRaw = false;
        }
        return isRaw;
    }
    private void disableRawMode() {
        String os = System.getProperty("os.name", "").toLowerCase();
        try {
            if (os.contains("win")) {
                String psScript =
                    "$signature = '[DllImport(\"kernel32.dll\")] public static extern IntPtr GetStdHandle(int nStdHandle);" +
                    "[DllImport(\"kernel32.dll\")] public static extern bool GetConsoleMode(IntPtr hConsoleHandle, out uint lpMode);" +
                    "[DllImport(\"kernel32.dll\")] public static extern bool SetConsoleMode(IntPtr hConsoleHandle, uint dwMode);';" +
                    "$k32 = Add-Type -MemberDefinition $signature -Name 'Win32Console' -Namespace 'Native' -PassThru;" +
                    "$h = $k32::GetStdHandle(-10); $m = 0; $k32::GetConsoleMode($h, [ref]$m) | Out-Null;" +
                    "$k32::SetConsoleMode($h, ($m -bor 6)) | Out-Null;";
                new ProcessBuilder("powershell", "-NoProfile", "-Command", psScript)
                        .inheritIO()
                        .start()
                        .waitFor();
            } else {
                new ProcessBuilder("sh", "-c", "stty icanon echo < /dev/tty")
                        .inheritIO()
                        .start()
                        .waitFor();
            }
        } catch (Exception ignored) {
        } finally {
            isRaw = false;
        }
    }
}