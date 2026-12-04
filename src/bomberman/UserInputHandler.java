package bomberman;

import bomberman.model.BombType;
import bomberman.model.Direction;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.logging.Level;
import java.util.logging.Logger;

public class UserInputHandler implements Runnable {
    private static final char ARROW_UP = 28;
    private static final char ARROW_DOWN = 29;
    private static final char ARROW_LEFT = 30;
    private static final char ARROW_RIGHT = 31;

    private final Logger logger;
    private final GameSystem gameSystem;
    private final boolean isWindows;
    private Process keyboardProcess;
    private String unixTerminalMode;
    private int escapeState;

    public UserInputHandler(GameSystem gameSystem) {
        this.logger = Logger.getLogger(UserInputHandler.class.getName());
        this.gameSystem = gameSystem;
        this.isWindows = System.getProperty("os.name").toLowerCase().contains("win");
    }

    @Override
    public void run() {
        logger.info("UserInputHandler thread started.");
        try {
            InputStream input = openKeyboard();
            while (gameSystem.getGameState() == GameState.PLAYING) {
                if (input.available() == 0) {
                    if (isWindows && !keyboardProcess.isAlive()) {
                        throw new IOException("Windows keyboard reader stopped.");
                    }
                    Thread.sleep(5);
                    continue;
                }

                int ch = input.read();
                if (ch == -1) {
                    break;
                }
                if (ch == 3) {
                    gameSystem.returnToMenu();
                    closeKeyboard();
                    System.exit(0);
                }
                ch = decodeKey(ch);
                if (ch == 0) {
                    continue;
                }
                if (ch == 'p' || ch == 'P') {
                    closeKeyboard();
                    gameSystem.pause();
                    if (gameSystem.getGameState() == GameState.PLAYING) {
                        input = openKeyboard();
                    }
                } else {
                    processKey((char) ch);
                }
            }
        } catch (Exception e) {
            logger.log(Level.WARNING, "Input loop interrupted", e);
            gameSystem.setGameState(GameState.MENU);
            System.err.println("Keyboard input unavailable. Use a real terminal (PowerShell/CMD or Linux/macOS terminal).");
        } finally {
            closeKeyboard();
        }
        logger.info("UserInputHandler thread stopped.");
    }

    private int decodeKey(int ch) {
        if (isWindows) {
            return ch;
        }
        if (ch == 27) {
            escapeState = 1;
            return 0;
        }
        if (escapeState == 1) {
            escapeState = 0;
            if (ch == '[' || ch == 'O') {
                escapeState = 2;
                return 0;
            }
        } else if (escapeState == 2) {
            if (ch >= '0' && ch <= '9' || ch == ';') {
                return 0;
            }
            escapeState = 0;
            return switch (ch) {
                case 'A' -> ARROW_UP;
                case 'B' -> ARROW_DOWN;
                case 'C' -> ARROW_RIGHT;
                case 'D' -> ARROW_LEFT;
                default -> 0;
            };
        }
        return ch;
    }

    private void processKey(char key) {
        char action = Character.toUpperCase(key);
        logger.fine("Player input received: " + action);

        switch (action) {
            case 'W' -> gameSystem.handlePlayerMove(0, Direction.UP);
            case 'S' -> gameSystem.handlePlayerMove(0, Direction.DOWN);
            case 'A' -> gameSystem.handlePlayerMove(0, Direction.LEFT);
            case 'D' -> gameSystem.handlePlayerMove(0, Direction.RIGHT);
            case ' ', 'B' -> gameSystem.handlePlaceBomb(0);
            case 'R' -> gameSystem.handleDetonateRemote(0);
            case '1' -> gameSystem.handleSelectBombType(0, BombType.NORMAL);
            case '2' -> gameSystem.handleSelectBombType(0, BombType.PUMPED);
            case '3' -> gameSystem.handleSelectBombType(0, BombType.REMOTE);
            case ARROW_UP -> gameSystem.handlePlayerMove(1, Direction.UP);
            case ARROW_DOWN -> gameSystem.handlePlayerMove(1, Direction.DOWN);
            case ARROW_LEFT -> gameSystem.handlePlayerMove(1, Direction.LEFT);
            case ARROW_RIGHT -> gameSystem.handlePlayerMove(1, Direction.RIGHT);
            case '\r', '\n' -> gameSystem.handlePlaceBomb(1);
            case 'O' -> gameSystem.handleDetonateRemote(1);
            case '7' -> gameSystem.handleSelectBombType(1, BombType.NORMAL);
            case '8' -> gameSystem.handleSelectBombType(1, BombType.PUMPED);
            case '9' -> gameSystem.handleSelectBombType(1, BombType.REMOTE);
            default -> { }
        }
    }

    private InputStream openKeyboard() throws IOException, InterruptedException {
        if (isWindows) {
            String script = "$ErrorActionPreference = 'Stop'; "
                    + "while ($true) { $key = [Console]::ReadKey($true); "
                    + "if ($key.KeyChar -ne [char]0) { "
                    + "[Console]::Out.Write($key.KeyChar); [Console]::Out.Flush() } }";
            String command = "-Command";
            if (gameSystem.getPlayerCount() == 2) {
                command = "-EncodedCommand";
                script = Base64.getEncoder().encodeToString(
                        multiplayerKeyboardScript().getBytes(StandardCharsets.UTF_16LE));
            }
            keyboardProcess = new ProcessBuilder("powershell.exe", "-NoProfile", command, script)
                    .redirectInput(ProcessBuilder.Redirect.INHERIT)
                    .redirectError(ProcessBuilder.Redirect.INHERIT)
                    .start();
            return keyboardProcess.getInputStream();
        }

        Process mode = new ProcessBuilder("sh", "-c", "stty -g < /dev/tty").start();
        unixTerminalMode = new String(mode.getInputStream().readAllBytes()).trim();
        if (mode.waitFor() != 0 || unixTerminalMode.isEmpty()) {
            throw new IOException("Cannot read terminal mode.");
        }
        Process raw = new ProcessBuilder("sh", "-c", "stty -icanon -echo -isig min 1 time 0 < /dev/tty")
                .inheritIO().start();
        if (raw.waitFor() != 0) {
            throw new IOException("Cannot enable immediate keyboard input.");
        }
        return System.in;
    }

    private String multiplayerKeyboardScript() {
        return """
                $ErrorActionPreference = 'Stop'
                Add-Type -Namespace Nangor -Name Keyboard -MemberDefinition @'
                [System.Runtime.InteropServices.DllImport("user32.dll")]
                public static extern short GetAsyncKeyState(int key);
                [System.Runtime.InteropServices.DllImport("user32.dll")]
                public static extern System.IntPtr GetForegroundWindow();
                '@
                $held = [System.Collections.Generic.HashSet[int]]::new()
                $movement = @{ 87 = 87; 65 = 65; 83 = 83; 68 = 68;
                               38 = 28; 40 = 29; 37 = 30; 39 = 31 }
                $focus = [IntPtr]::Zero
                while ($true) {
                    if ($focus -ne [Nangor.Keyboard]::GetForegroundWindow()) {
                        $held.Clear()
                    }
                    while ([Console]::KeyAvailable) {
                        $key = [Console]::ReadKey($true)
                        $vk = [int]$key.Key
                        if ($movement.ContainsKey($vk)) {
                            $focus = [Nangor.Keyboard]::GetForegroundWindow()
                            [void]$held.Add($vk)
                            [Console]::Out.Write([char]($movement[$vk]))
                        } elseif ($key.KeyChar -ne [char]0) {
                            [Console]::Out.Write([char]::ToUpperInvariant($key.KeyChar))
                        }
                    }
                    foreach ($vk in @($held)) {
                        if (([Nangor.Keyboard]::GetAsyncKeyState($vk) -band 0x8000) -ne 0) {
                            [Console]::Out.Write([char]($movement[$vk]))
                        } else {
                            [void]$held.Remove($vk)
                        }
                    }
                    [Console]::Out.Flush()
                    Start-Sleep -Milliseconds 40
                }
                """;
    }

    private void closeKeyboard() {
        if (keyboardProcess != null) {
            keyboardProcess.destroyForcibly();
            try {
                keyboardProcess.waitFor();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            keyboardProcess = null;
        }
        if (unixTerminalMode != null && !unixTerminalMode.isEmpty()) {
            try {
                new ProcessBuilder("sh", "-c", "stty " + unixTerminalMode + " < /dev/tty")
                        .inheritIO().start().waitFor();
            } catch (IOException e) {
                logger.log(Level.WARNING, "Cannot restore terminal mode", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            unixTerminalMode = null;
        }
    }
}
