import java.util.Scanner;
import java.util.logging.Logger;

public class MainMenu {
    private Logger logger;
    private GameSystem gameSystem;
    private Scanner scanner;
    private boolean isRunning;

    public MainMenu() {
        this.logger = Logger.getLogger(MainMenu.class.getName());
        this.gameSystem = new GameSystem();
        this.scanner = new Scanner(System.in);
        this.isRunning = true;
    }

    public void showMainMenu() {
        logger.info("Displaying main menu.");
        
        while (isRunning) {
            System.out.println("\n===============================");
            System.out.println("         NANGOR BLAST          ");
            System.out.println("===============================");
            System.out.println("1. Start Game");
            System.out.println("2. How To Play");
            System.out.println("3. Exit");
            System.out.print("Select menu (1-3): ");

            String input = scanner.nextLine().trim();
            handleMenuInput(input);
        }
    }

    public void handleMenuInput(String input) {
        logger.info("Menu input received: " + input);

        if (input.equals("1")) {
            System.out.println("\nStarting game...");
            gameSystem.initializeGame();
            gameSystem.startGameProcess();
        } else if (input.equals("2")) {
            showHowToPlay();
        } else if (input.equals("3")) {
            exitGame();
        } else {
            logger.warning("Invalid menu input: " + input);
            System.out.println("Invalid input! Please enter 1, 2, or 3.");
        }
    }

    public void showHowToPlay() {
        logger.info("Displaying how to play guide.");
        
        System.out.println("\n--- HOW TO PLAY ---");
        System.out.println("- Use W / A / D / S keys to move your character.");
        System.out.println("- Press SPACE to place a bomb.");
        System.out.println("- Destroy destructible blocks to find Power-Ups.");
        System.out.println("- Defeat all enemies and avoid bomb explosions and lava!");
        System.out.println("-------------------");
        System.out.print("Press ENTER to return to the main menu...");
        scanner.nextLine();
    }

    public void exitGame() {
        logger.info("Exiting Nangor Blast Game.");
        System.out.println("Thank u for playing Nangor Blast!");
        isRunning = false;
        scanner.close();
        System.exit(0);
    }
}