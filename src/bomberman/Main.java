package bomberman;

import java.util.logging.Logger;

public class Main {
    private static final Logger logger = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        logger.info("Starting Nangor Blast...");

        MainMenu mainMenu = new MainMenu();
        mainMenu.showMainMenu();
    }
}