package bomberman.view;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

public final class AnsiTerminalRenderer implements GameRenderer {

    private static final String ESC = "\u001B[";
    private static final String ALT_SCREEN_ON = ESC + "?1049h";
    private static final String ALT_SCREEN_OFF = ESC + "?1049l";
    private static final String CURSOR_HIDE = ESC + "?25l";
    private static final String CURSOR_SHOW = ESC + "?25h";
    private static final String CLEAR = ESC + "2J";

    private final PrintStream out;
    private ScreenBuffer previous;
    private boolean started;
    private boolean closed;

    public AnsiTerminalRenderer(PrintStream out) {
        this.out = out;
    }

    public static AnsiTerminalRenderer forSystemOut() {
        return new AnsiTerminalRenderer(
            new PrintStream(new FileOutputStream(FileDescriptor.out), false, StandardCharsets.UTF_8));
    }

    @Override
    public synchronized void init() {
        if (started) {
            return;
        }
        started = true;
        closed = false;
        enableWindowsAnsi();
        out.print(ALT_SCREEN_ON + CURSOR_HIDE + CLEAR);
        out.flush();
    }

    private static void enableWindowsAnsi() {
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
            return;
        }
        try {
            new ProcessBuilder("cmd", "/c", "").inheritIO().start().waitFor();
        } catch (java.io.IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public synchronized void render(RenderSnapshot snapshot) {
        if (!started || closed) {
            throw new IllegalStateException("Renderer belum diinisialisasi atau sudah ditutup");
        }
        ScreenBuffer next = FrameComposer.compose(snapshot);
        StringBuilder sb = new StringBuilder();
        boolean full = previous == null || previous.rows() != next.rows() || previous.cols() != next.cols();
        if (full) {
            sb.append(CLEAR);
        }
        AnsiColor current = null;
        for (int r = 0; r < next.rows(); r++) {
            int c = 0;
            while (c < next.cols()) {
                if (!full && previous.get(r, c).equals(next.get(r, c))) {
                    c++;
                    continue;
                }
                
                sb.append(ESC).append(r + 1).append(';').append(c + 1).append('H');
                while (c < next.cols() && (full || !previous.get(r, c).equals(next.get(r, c)))) {
                    ScreenBuffer.Cell cell = next.get(r, c);
                    if (cell.color() != current) {
                        sb.append(cell.color().code());
                        current = cell.color();
                    }
                    sb.append(cell.ch());
                    c++;
                }
            }
        }
        if (sb.length() > 0) {
            sb.append(AnsiColor.DEFAULT.code());
            out.print(sb);
            out.flush();
        }
        previous = next;
    }

    @Override
    public synchronized void close() {
        if (!started || closed) {
            return;
        }
        closed = true;
        out.print(AnsiColor.DEFAULT.code() + CURSOR_SHOW + ALT_SCREEN_OFF);
        out.flush();
    }
}