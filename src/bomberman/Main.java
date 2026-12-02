package bomberman;

import java.util.logging.Logger;

public class Main {
    private static final Logger logger = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        try {
    java.util.logging.LogManager.getLogManager().reset();
    java.util.logging.FileHandler fh = new java.util.logging.FileHandler("nangor-blast.log", true);
    fh.setFormatter(new java.util.logging.SimpleFormatter());
    java.util.logging.Logger.getLogger("").addHandler(fh);
} catch (Exception ignored) {}
        logger.info("Starting Nangor Blast...");

        MainMenu mainMenu = new MainMenu();
        mainMenu.showMainMenu();
    }
}