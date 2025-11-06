import java.util.Scanner;
import java.util.Random;
import java.util.ArrayList;
import java.util.List;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

public class EcoQuest {
    private static final int GRID_SIZE = 15;
    private static final char PLAYER = 'P';
    private static final char BIN = 'B';
    private static final char TRASH = 'T';
    private static final char EMPTY = '.';
    private static final String HIGHSCORE_FILE = "highscore.txt";

    private char[][] grid;
    private int playerX, playerY;
    private int binX, binY;
    private List<int[]> trashPositions;  // List of [x, y] for each trash
    private List<String> currentTrashItems;  // List of trash items
    private List<String> currentTrashTypes;  // List of trash types
    private boolean carryingTrash;
    private int numTrash;  // Number of trash items in current round
    private int score;
    private int streak;  // Consecutive correct answers
    private int highScore;
    private Random random;
    private Scanner scanner;

    // Specific trash items and their corresponding types
    private String[] trashItems = {
        "Banana", "Apple", "Orange", "Bread", "Leaves",  // Biodegradable
        "Plastic Bag", "Styrofoam", "Cigarette Butt",     // Non-Biodegradable
        "Glass Bottle", "Aluminum Can", "Newspaper", "Cardboard",  // Recyclable
        "Battery", "Paint Can", "Light Bulb"              // Hazardous
    };
    private String[] trashTypes = {
        "Biodegradable", "Biodegradable", "Biodegradable", "Biodegradable", "Biodegradable",
        "Non-Biodegradable", "Non-Biodegradable", "Non-Biodegradable",
        "Recyclable", "Recyclable", "Recyclable", "Recyclable",
        "Hazardous", "Hazardous", "Hazardous"
    };

    public EcoQuest() {
        grid = new char[GRID_SIZE][GRID_SIZE];
        random = new Random();
        scanner = new Scanner(System.in);
        initializeGrid();
        score = 0;
        streak = 0;
        numTrash = 1;
        carryingTrash = false;
        trashPositions = new ArrayList<>();
        currentTrashItems = new ArrayList<>();
        currentTrashTypes = new ArrayList<>();
        loadHighScore();
        randomizePositions();
    }

    private void initializeGrid() {
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                grid[i][j] = EMPTY;
            }
        }
    }

    private void loadHighScore() {
        try {
            if (Files.exists(Paths.get(HIGHSCORE_FILE))) {
                String content = new String(Files.readAllBytes(Paths.get(HIGHSCORE_FILE)));
                highScore = Integer.parseInt(content.trim());
            } else {
                highScore = 0;
            }
        } catch (IOException | NumberFormatException e) {
            highScore = 0;
        }
    }

    private void saveHighScore() {
        try (FileWriter writer = new FileWriter(HIGHSCORE_FILE)) {
            writer.write(String.valueOf(highScore));
        } catch (IOException e) {
            System.out.println("Error saving high score.");
        }
    }

    private void randomizePositions() {
        // Clear grid
        initializeGrid();
        trashPositions.clear();
        currentTrashItems.clear();
        currentTrashTypes.clear();

        // Randomize bin position
        binX = random.nextInt(GRID_SIZE);
        binY = random.nextInt(GRID_SIZE);
        grid[binX][binY] = BIN;

        // Randomize player position, ensuring not on bin
        do {
            playerX = random.nextInt(GRID_SIZE);
            playerY = random.nextInt(GRID_SIZE);
        } while (grid[playerX][playerY] != EMPTY);
        grid[playerX][playerY] = PLAYER;

        // Randomize trash positions, ensuring no overlaps
        for (int i = 0; i < numTrash; i++) {
            int[] pos = new int[2];
            do {
                pos[0] = random.nextInt(GRID_SIZE);
                pos[1] = random.nextInt(GRID_SIZE);
            } while (grid[pos[0]][pos[1]] != EMPTY);
            grid[pos[0]][pos[1]] = TRASH;
            trashPositions.add(pos);

            // Set current trash item and type
            int index = random.nextInt(trashItems.length);
            currentTrashItems.add(trashItems[index]);
            currentTrashTypes.add(trashTypes[index]);
        }
    }

    private void clearScreen() {
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }

    private void displayGrid() {
        System.out.println("Welcome to Eco Quest! Pick the Trash and put it to the right Bin.");
        System.out.println("Eco Quest Game - Score: " + score + " | High Score: " + highScore + " | Streak: " + streak + " | Trash Count: " + numTrash);
        System.out.println("Use WASD to move. Collect T(Trash), bring to B(Bin), then identify its type.");
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                System.out.print(grid[i][j] + " ");
            }
            System.out.println();
        }
        if (carryingTrash) {
            System.out.println("You are carrying trash!");
        }
    }

    private void movePlayer(char direction) {
        int newX = playerX;
        int newY = playerY;

        switch (direction) {
            case 'W': case 'w': newX--; break;
            case 'S': case 's': newX++; break;
            case 'A': case 'a': newY--; break;
            case 'D': case 'd': newY++; break;
            default: return;
        }

        if (newX < 0 || newX >= GRID_SIZE || newY < 0 || newY >= GRID_SIZE) {
            return; // Can't move out of bounds
        }

        // Clear old position
        grid[playerX][playerY] = EMPTY;

        boolean deposited = false;

        // Check if moving to trash
        for (int i = 0; i < trashPositions.size(); i++) {
            int[] pos = trashPositions.get(i);
            if (newX == pos[0] && newY == pos[1]) {
                carryingTrash = true;
                grid[pos[0]][pos[1]] = EMPTY;  // Remove trash from grid
                trashPositions.remove(i);  // Remove from list
                break;
            }
        }

        // Check if moving to bin with trash
        if (newX == binX && newY == binY && carryingTrash && trashPositions.isEmpty()) {
            identifyTrash();
            carryingTrash = false;
            randomizePositions();
            deposited = true;
        }
        // Check if moving to bin without trash
        else if (newX == binX && newY == binY && !carryingTrash) {
            System.out.println("Warning: You must pick up the trash first before going to the bin!");
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                // Handle interruption if needed
            }
            randomizePositions();
            deposited = true;
        }

        // Update position only if not deposited
        if (!deposited) {
            playerX = newX;
            playerY = newY;
            grid[playerX][playerY] = PLAYER;
        }
    }

    private void identifyTrash() {
        System.out.println("You brought the trash to the bin!");
        boolean allCorrect = true;
        for (int i = 0; i < currentTrashItems.size(); i++) {
            System.out.println("Trash " + (i + 1) + ": " + currentTrashItems.get(i));
            System.out.println("What type of trash is it?");
            System.out.println("Which bin does it belong to?");
            System.out.println("1. Biodegradable");
            System.out.println("2. Non-Biodegradable");
            System.out.println("3. Recyclable");
            System.out.println("4. Hazardous");
            System.out.print("Enter your choice (1-4): ");

            int choice = scanner.nextInt();
            String guessedType = "";
            switch (choice) {
                case 1: guessedType = "Biodegradable"; break;
                case 2: guessedType = "Non-Biodegradable"; break;
                case 3: guessedType = "Recyclable"; break;
                case 4: guessedType = "Hazardous"; break;
                default: System.out.println("Invalid choice!"); allCorrect = false; break;
            }

            if (!guessedType.equals(currentTrashTypes.get(i))) {
                allCorrect = false;
                System.out.println("Wrong! The correct type was: " + currentTrashTypes.get(i));
            } else {
                System.out.println("Correct!");
            }
        }

        if (allCorrect) {
            score++;
            streak++;
            System.out.println("All correct! Score +1, Streak: " + streak);
            if (streak % 5 == 0) {
                numTrash++;
                System.out.println("Streak of 5! Trash count increased to " + numTrash);
            }
        } else {
            score = 0;
            streak = 0;
            numTrash = 1;  // Reset trash count
            System.out.println("One or more wrong! Score and streak reset to 0. Trash count reset to 1.");
        }

        // Add a 2-second delay after showing the result
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            // Handle interruption if needed
        }
    }

    public void play() {
        while (true) {
            clearScreen();
            displayGrid();
            System.out.print("Move (WASD) or Q to quit: ");
            String input = scanner.next();
            if (input.equalsIgnoreCase("Q")) {
                break;
            }
            if (input.length() > 0) {
                movePlayer(input.charAt(0));
            }
        }
        if (score > highScore) {
            highScore = score;
            saveHighScore();
            System.out.println("New High Score: " + highScore);
        }
        System.out.println("Game Over! Final Score: " + score);
    }

    public static void main(String[] args) {
        EcoQuest game = new EcoQuest();
        game.play();
    }
}
