package bomberman;

import bomberman.model.BombType;
import bomberman.model.Direction;
import java.io.IOException;
import java.io.InputStream;
import java.util.logging.Level;
import java.util.logging.Logger;

public class UserInputHandler implements Runnable {
    private final Logger logger;
    private final GameSystem gameSystem;
    private final boolean isWindows;
    private Process keyboardProcess;
    private String unixTerminalMode;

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
                    closeKeyboard();
                    System.exit(0);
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

    private void processKey(char key) {
        String action = String.valueOf(key).toUpperCase();
        logger.fine("Player input received: " + action);

        if ("W".equals(action)) {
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

    private InputStream openKeyboard() throws IOException, InterruptedException {
        if (isWindows) {
            String script = "$ErrorActionPreference = 'Stop'; "
                    + "while ($true) { $key = [Console]::ReadKey($true); "
                    + "if ($key.KeyChar -ne [char]0) { "
                    + "[Console]::Out.Write($key.KeyChar); [Console]::Out.Flush() } }";
            keyboardProcess = new ProcessBuilder("powershell.exe", "-NoProfile", "-Command", script)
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
