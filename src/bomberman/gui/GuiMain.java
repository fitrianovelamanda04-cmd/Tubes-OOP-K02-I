package bomberman.gui;

import java.util.logging.FileHandler;
import java.util.logging.LogManager;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import javax.swing.SwingUtilities;

/** Pintu masuk versi GUI. Jalankan lewat: make run-gui (dari root repo, karena path map relatif). */
public final class GuiMain {
    private GuiMain() { }

    public static void main(String[] args) {
        try {
            LogManager.getLogManager().reset();
            FileHandler handler = new FileHandler("nangor-blast.log", true);
            handler.setFormatter(new SimpleFormatter());
            Logger.getLogger("").addHandler(handler);
        } catch (Exception ignored) {
            // log ke file opsional
        }
        SwingUtilities.invokeLater(() -> new GameWindow().open());
    }
}
