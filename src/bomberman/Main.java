package bomberman;

import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public class Main {
    private static final Logger logger = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        configureFileLogging();
        logger.info("Starting Nangor Blast...");

        MainMenu mainMenu = new MainMenu();
        mainMenu.showMainMenu();
    }

    private static void configureFileLogging() {
        Logger rootLogger = Logger.getLogger("");
        for (Handler handler : rootLogger.getHandlers()) {
            rootLogger.removeHandler(handler);
        }

        try {
            FileHandler fileHandler = new FileHandler("nangor-blast.log", true);
            fileHandler.setFormatter(new SimpleFormatter());
            fileHandler.setLevel(Level.ALL);
            rootLogger.addHandler(fileHandler);
            rootLogger.setLevel(Level.INFO);
        } catch (IOException e) {
            // Jika gagal membuat file log, biarkan log tetap sunyi agar tidak merusak tampilan terminal
            rootLogger.setLevel(Level.OFF);
        }
    }
}