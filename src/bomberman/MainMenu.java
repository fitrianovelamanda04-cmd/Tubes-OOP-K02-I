package bomberman;

import java.util.Scanner;
import java.util.logging.Logger;

public class MainMenu {
    private Logger logger;
    private GameSystem gameSystem;
    private Scanner scanner;
    private boolean isRunning;

    public MainMenu() {
        this.logger = Logger.getLogger(MainMenu.class.getName());
        this.scanner = new Scanner(System.in);
        this.gameSystem = new GameSystem(scanner);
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
            System.out.println("4. Map Maker");
            System.out.println("5. Play Custom Map");//B03
            System.out.print("Select menu (1-5): ");

            String input = scanner.nextLine().trim();
            handleMenuInput(input);
        }
    }

    public void handleMenuInput(String input) {
        logger.info("Menu input received: " + input);

        if (input.equals("1")) {
            selectGameMode();
        } else if (input.equals("2")) {
            showHowToPlay();
        } else if (input.equals("3")) {
            exitGame();
        } else if (input.equals("4")) {
            new MapMakerMenu(scanner).run();
        } else if (input.equals("5")) {
            String path = new MapMakerMenu(scanner).pickMap();
            if (path != null) {
                gameSystem.setMapPath(path);
                selectGameMode();
                gameSystem.setMapPath(null);
            } //b03
        } else {
            logger.warning("Invalid menu input: " + input);
            System.out.println("Invalid input! Please enter 1 to 5.");
        }
    }

    private void selectGameMode() {
        while (true) {
            System.out.println("\n--- SELECT GAME MODE ---");
            System.out.println("1. Single Player");
            System.out.println("2. Local Multiplayer");
            System.out.println("3. Back");
            System.out.print("Select mode (1-3): ");
            String choice = scanner.nextLine().trim();
            if (choice.equals("1") || choice.equals("2")) {
                gameSystem.initializeGame(Integer.parseInt(choice));
                gameSystem.startGameProcess();
                return;
            }
            if (choice.equals("3")) {
                return;
            }
            System.out.println("Invalid input! Please enter 1, 2, or 3.");
        }
    }

    public void showHowToPlay() {
        logger.info("Displaying how to play guide.");
        
        System.out.println("\n--- HOW TO PLAY ---");
        System.out.println("- Use W / A / S / D to move your character.");
        System.out.println("- Press B or SPACE to place a bomb.");
        System.out.println("- Move toward a bomb to kick it when the next tile is free.");
        System.out.println("- Press 1 (Normal), 2 (Pumped), 3 (Remote) to switch bomb type.");
        System.out.println("- Press R to detonate Remote Bombs.");
        System.out.println("- Press P to pause the game.");
        System.out.println("- Defeat all enemies, reach the exit (X), and avoid explosions & lava!");
        System.out.println("- Local Multiplayer: P1 uses the controls above.");
        System.out.println("- P2: Arrow keys to move, ENTER to place bomb, O to detonate, 7/8/9 to select bomb.");
        System.out.println("- Players can overlap (&). All bombs can hurt both players.");
        System.out.println("- Co-op: defeat all bosses, then reach X with at least one active player.");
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
