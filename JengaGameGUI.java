import javax.swing.*;
import javax.swing.plaf.basic.BasicProgressBarUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.Random;

public class JengaGameGUI extends JFrame {
    private static final int MAX_HEIGHT = 100;
    private static final int INITIAL_HEIGHT = 18;
    private static final int BLOCK_LENGTH = 150;
    private static final int BLOCK_WIDTH = 46;
    private static final int BLOCK_HEIGHT = 22;
    private static final int BLOCK_GAP = 4;
    private static final int LAYER_GAP = 2;
    private static final double ISO_X_SCALE = 0.76;
    private static final double ISO_Z_SCALE = 0.76;
    private static final double ISO_DEPTH_SCALE = 0.30;
    private static final double SUPPORT_MARGIN = 30.0;
    private static final double STABILITY_RECOVERY = 0.024;
    private static final int PANEL_PADDING = 40;
    private static final int SQUIRCLE_RADIUS = 22;
    private static final int FRAME_WIDTH = 680;
    private static final int FRAME_HEIGHT = 850;
    private static final int PLAYER_SLOTS = 3;

    private static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 56);
    private static final Font HEADING_FONT = new Font("Segoe UI", Font.BOLD, 22);
    private static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font BUTTON_FONT = new Font("Segoe UI", Font.BOLD, 15);

    private static final Color DANGER = new Color(231, 76, 60);
    private static final Color WARNING = new Color(241, 196, 15);
    private static final Color SUCCESS = new Color(46, 204, 113);

    private static final Theme DARK_THEME = new Theme(
            new Color(14, 14, 20),
            new Color(24, 24, 35),
            new Color(38, 38, 52),
            new Color(240, 240, 245),
            new Color(150, 150, 170),
            new Color(50, 50, 68),
            new Color(6, 6, 10),
            new Color(75, 75, 100),
            new Color(18, 18, 26),
            new Color(32, 32, 45),
            new Color(48, 48, 64)
    );

    private static final Theme LIGHT_THEME = new Theme(
            new Color(240, 240, 245),
            Color.WHITE,
            new Color(230, 230, 238),
            new Color(33, 33, 40),
            new Color(110, 110, 125),
            new Color(220, 190, 150),
            new Color(160, 140, 115),
            new Color(240, 215, 180),
            new Color(235, 235, 240),
            new Color(220, 220, 225),
            new Color(195, 180, 160)
    );

    private static final String MENU_CARD = "menu";
    private static final String GAME_CARD = "game";

    private final int[][] tower = new int[MAX_HEIGHT][PLAYER_SLOTS];
    private final int[][] towerOwner = new int[MAX_HEIGHT][PLAYER_SLOTS];
    private final Random random = new Random();

    private final Color[] playerColors = {
            new Color(235, 77, 75),
            new Color(72, 126, 241),
            new Color(46, 204, 113),
            new Color(241, 196, 15)
    };

    private int currentHeight;
    private double stability;
    private int currentPlayer;
    private int playerCount;
    private boolean singlePlayerVsAi;
    private boolean gameOver;
    private boolean darkMode = true;
    private boolean gameStarted;
    private int moveCount;
    private double lastMoveRisk;
    private boolean awaitingPlacement;
    private int pendingPlacementLevel = -1;
    private int pendingPlacementPlayer = -1;
    private int hoveredRow = -1;
    private int hoveredColumn = -1;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel mainContainer = new JPanel(cardLayout);

    private JPanel mainMenuPanel;
    private JPanel gamePanel;
    private JPanel topPanel;
    private TowerPanel towerPanel;
    private JScrollPane scrollPane;
    private JLabel turnLabel;
    private JLabel statusLabel;
    private JProgressBar stabilityBar;

    public JengaGameGUI() {
        super("Jenga Premium");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(FRAME_WIDTH, FRAME_HEIGHT);
        setMinimumSize(new Dimension(560, 680));
        setLocationRelativeTo(null);

        createMainMenu();
        createGameUi();

        mainContainer.add(mainMenuPanel, MENU_CARD);
        mainContainer.add(gamePanel, GAME_CARD);
        add(mainContainer);

        applyTheme();
        cardLayout.show(mainContainer, MENU_CARD);
    }

    private void createMainMenu() {
        mainMenuPanel = new BackgroundPanel();
        mainMenuPanel.setLayout(new BoxLayout(mainMenuPanel, BoxLayout.Y_AXIS));
        mainMenuPanel.setBorder(BorderFactory.createEmptyBorder(62, 76, 58, 76));

        JLabel titleLabel = new JLabel("JENGA", SwingConstants.CENTER);
        titleLabel.setFont(TITLE_FONT);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Select a game mode", SwingConstants.CENTER);
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitleLabel.setBorder(BorderFactory.createEmptyBorder(8, 0, 34, 0));

        mainMenuPanel.add(Box.createVerticalGlue());
        mainMenuPanel.add(titleLabel);
        mainMenuPanel.add(subtitleLabel);

        addModeButton("2 Players (Local)");
        addModeButton("3 Players (Local)");
        addModeButton("4 Players (Local)");
        addModeButton("1 Player vs AI");

        JPanel bottomRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 30));
        bottomRow.setOpaque(false);
        JButton themeButton = createStyledButton("Toggle Theme");
        themeButton.setFont(BODY_FONT);
        themeButton.setPreferredSize(new Dimension(168, 42));
        themeButton.addActionListener(event -> toggleTheme());
        bottomRow.add(themeButton);

        mainMenuPanel.add(Box.createVerticalGlue());
        mainMenuPanel.add(bottomRow);
    }

    private void addModeButton(String label) {
        JButton button = createStyledButton(label);
        button.setMaximumSize(new Dimension(390, 54));
        button.setPreferredSize(new Dimension(390, 54));
        button.addActionListener(event -> startGame(label));
        mainMenuPanel.add(Box.createVerticalStrut(16));
        mainMenuPanel.add(button);
    }

    private void createGameUi() {
        gamePanel = new BackgroundPanel(new BorderLayout());
        gamePanel.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        topPanel = new SquirclePanel(new BorderLayout(15, 15));
        topPanel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel textPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        textPanel.setOpaque(false);
        turnLabel = new JLabel();
        turnLabel.setFont(HEADING_FONT);
        statusLabel = new JLabel();
        statusLabel.setFont(BODY_FONT);
        textPanel.add(turnLabel);
        textPanel.add(statusLabel);

        stabilityBar = new JProgressBar(0, 100);
        stabilityBar.setStringPainted(true);
        stabilityBar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        stabilityBar.setPreferredSize(new Dimension(218, 28));
        stabilityBar.setBorder(BorderFactory.createEmptyBorder());
        stabilityBar.setOpaque(false);

        JPanel controlsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        controlsPanel.setOpaque(false);
        JButton themeButton = createStyledButton("Theme");
        JButton menuButton = createStyledButton("Menu");
        themeButton.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        menuButton.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        themeButton.setPreferredSize(new Dimension(92, 36));
        menuButton.setPreferredSize(new Dimension(92, 36));
        themeButton.addActionListener(event -> toggleTheme());
        menuButton.addActionListener(event -> returnToMenu());
        controlsPanel.add(themeButton);
        controlsPanel.add(menuButton);

        JPanel rightPanel = new JPanel(new BorderLayout(10, 10));
        rightPanel.setOpaque(false);
        rightPanel.add(stabilityBar, BorderLayout.NORTH);
        rightPanel.add(controlsPanel, BorderLayout.SOUTH);

        topPanel.add(textPanel, BorderLayout.WEST);
        topPanel.add(rightPanel, BorderLayout.EAST);

        towerPanel = new TowerPanel();
        MouseAdapter towerMouseHandler = createTowerMouseHandler();
        towerPanel.addMouseListener(towerMouseHandler);
        towerPanel.addMouseMotionListener(towerMouseHandler);

        scrollPane = new JScrollPane(towerPanel);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(20);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());

        gamePanel.add(topPanel, BorderLayout.NORTH);
        gamePanel.add(scrollPane, BorderLayout.CENTER);
    }

    private MouseAdapter createTowerMouseHandler() {
        return new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (gameOver || isCurrentPlayerAi()) {
                    return;
                }

                int[] block = towerPanel.getSlotAt(event.getX(), event.getY(), awaitingPlacement);
                if (awaitingPlacement) {
                    if (block != null && isValidPlacement(block[0], block[1])) {
                        placePendingBlock(block[1]);
                    } else {
                        setStatus("Place the pulled block into an empty slot on the top story.", DANGER);
                    }
                } else if (block != null && isValidMove(block[0], block[1])) {
                    executeMove(block[0], block[1]);
                } else {
                    setStatus(getInvalidMoveMessage(block), DANGER);
                }
            }

            @Override
            public void mouseMoved(MouseEvent event) {
                if (gameOver || isCurrentPlayerAi()) {
                    clearHover();
                    return;
                }

                int[] block = towerPanel.getSlotAt(event.getX(), event.getY(), awaitingPlacement);
                if (awaitingPlacement && block != null && isValidPlacement(block[0], block[1])) {
                    updateHover(block[0], block[1]);
                } else if (!awaitingPlacement && block != null && isValidMove(block[0], block[1])) {
                    updateHover(block[0], block[1]);
                } else {
                    clearHover();
                }
            }

            @Override
            public void mouseExited(MouseEvent event) {
                clearHover();
            }
        };
    }

    private JButton createStyledButton(String text) {
        JButton button = new SquircleButton(text);
        button.setFont(BUTTON_FONT);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private void startGame(String mode) {
        singlePlayerVsAi = mode.contains("AI");
        playerCount = singlePlayerVsAi ? 2 : Character.getNumericValue(mode.charAt(0));

        initializeGame();
        cardLayout.show(mainContainer, GAME_CARD);
        scrollToTowerBase();
    }

    private void initializeGame() {
        currentHeight = INITIAL_HEIGHT;
        stability = 1.0;
        currentPlayer = 0;
        gameOver = false;
        gameStarted = true;
        moveCount = 0;
        lastMoveRisk = 0.0;
        awaitingPlacement = false;
        pendingPlacementLevel = -1;
        pendingPlacementPlayer = -1;
        clearHover();

        for (int row = 0; row < MAX_HEIGHT; row++) {
            for (int column = 0; column < PLAYER_SLOTS; column++) {
                tower[row][column] = row < currentHeight ? 1 : 0;
                towerOwner[row][column] = -1;
            }
        }

        updateGameStatus();
        towerPanel.revalidate();
        towerPanel.repaint();
    }

    private boolean isCurrentPlayerAi() {
        return singlePlayerVsAi && currentPlayer == 1;
    }

    private void toggleTheme() {
        darkMode = !darkMode;
        applyTheme();
    }

    private Theme currentTheme() {
        return darkMode ? DARK_THEME : LIGHT_THEME;
    }

    private void applyTheme() {
        Theme theme = currentTheme();
        mainContainer.setBackground(theme.background);
        applyThemeRecursive(mainContainer);

        if (scrollPane != null) {
            scrollPane.getViewport().setBackground(theme.background);
        }
        if (towerPanel != null) {
            towerPanel.setBackground(theme.background);
        }
        if (stabilityBar != null) {
            stabilityBar.setBackground(theme.progressBackground);
        }

        repaint();
    }

    private void applyThemeRecursive(Component component) {
        Theme theme = currentTheme();

        if (component instanceof JPanel && component != towerPanel) {
            component.setBackground(theme.surface);
        } else if (component instanceof JLabel) {
            component.setForeground(theme.primaryText);
        } else if (component instanceof SquircleButton) {
            SquircleButton button = (SquircleButton) component;
            button.setTheme(theme.buttonBackground, theme.primaryText, theme.border);
        } else if (component instanceof JButton) {
            JButton button = (JButton) component;
            button.setBackground(theme.buttonBackground);
            button.setForeground(theme.primaryText);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(theme.border, 1, true),
                    BorderFactory.createEmptyBorder(7, 14, 7, 14)
            ));
        } else if (component instanceof JProgressBar) {
            JProgressBar progressBar = (JProgressBar) component;
            progressBar.setBackground(theme.progressBackground);
            progressBar.setForeground(getStabilityColor(progressBar.getValue()));
            progressBar.setUI(new SquircleProgressBarUI(theme.progressBackground));
        }

        if (component instanceof Container) {
            Container container = (Container) component;
            for (Component child : container.getComponents()) {
                applyThemeRecursive(child);
            }
        }
    }

    private void updateGameStatus() {
        turnLabel.setText(getCurrentPlayerName() + "'s Turn");
        turnLabel.setForeground(playerColors[currentPlayer]);

        int stabilityPercent = (int) Math.max(0, Math.round(stability * 100));
        stabilityBar.setValue(stabilityPercent);
        stabilityBar.setString("Stability: " + stabilityPercent + "%");
        stabilityBar.setForeground(getStabilityColor(stabilityPercent));

        if (gameOver) {
            setStatus(getCurrentPlayerName() + " caused a collapse.", DANGER);
        } else if (awaitingPlacement) {
            setStatus(getCurrentPlayerName() + " must place the pulled block on the top story.", WARNING);
        } else if (isCurrentPlayerAi()) {
            setStatus("AI is calculating a careful pull...", currentTheme().secondaryText);
            scheduleAiMove();
        } else if (lastMoveRisk > 0.36) {
            setStatus("The tower is wobbling. Choose the next pull carefully.", WARNING);
        } else {
            setStatus("Pull from below the highest completed story.", currentTheme().secondaryText);
        }
    }

    private String getCurrentPlayerName() {
        return isCurrentPlayerAi() ? "AI Assistant" : "Player " + (currentPlayer + 1);
    }

    private Color getStabilityColor(int stabilityPercent) {
        if (stabilityPercent > 60) {
            return SUCCESS;
        }
        if (stabilityPercent > 30) {
            return WARNING;
        }
        return DANGER;
    }

    private void setStatus(String message, Color color) {
        statusLabel.setText(message);
        statusLabel.setForeground(color);
    }

    private boolean isValidMove(int level, int column) {
        if (level < 0 || level >= currentHeight || column < 0 || column >= PLAYER_SLOTS) {
            return false;
        }
        if (tower[level][column] == 0) {
            return false;
        }
        if (countBlocksAtLevel(level) <= 1) {
            return false;
        }
        return level < getHighestCompletedLevel();
    }

    private boolean isValidPlacement(int level, int column) {
        if (!awaitingPlacement || level != pendingPlacementLevel) {
            return false;
        }
        if (column < 0 || column >= PLAYER_SLOTS) {
            return false;
        }
        return tower[level][column] == 0;
    }

    private String getInvalidMoveMessage(int[] block) {
        if (block == null) {
            return "Select a visible block in the tower.";
        }
        if (block[0] >= getHighestCompletedLevel()) {
            return "Real Jenga rule: pull below the highest completed story.";
        }
        if (countBlocksAtLevel(block[0]) <= 1) {
            return "That would leave the story with no usable support.";
        }
        return "That block cannot be moved right now.";
    }

    private int getHighestCompletedLevel() {
        for (int level = currentHeight - 1; level >= 0; level--) {
            if (isLevelFull(level)) {
                return level;
            }
        }
        return 0;
    }

    private void executeMove(int level, int column) {
        double risk = calculateRisk(level, column);

        tower[level][column] = 0;
        towerOwner[level][column] = -1;
        clearHover();

        lastMoveRisk = risk;
        stability = Math.max(0.0, Math.min(1.0, stability - risk + STABILITY_RECOVERY));

        if (didTowerCollapse(risk)) {
            collapseGame();
            return;
        }

        prepareTopPlacement();
        if (isCurrentPlayerAi()) {
            placePendingBlock(getBestPlacementColumn());
            return;
        }

        towerPanel.revalidate();
        towerPanel.repaint();
        updateGameStatus();
    }

    private double calculateRisk(int level, int column) {
        tower[level][column] = 0;
        double balanceRisk = evaluateBalanceRisk();
        int remainingBlocks = countBlocksAtLevel(level);
        tower[level][column] = 1;

        double risk = 0.012 + balanceRisk * 0.24;
        risk += (1.0 - (double) level / Math.max(1, currentHeight - 1)) * 0.08;

        if (column == 1) {
            risk += 0.025;
        }

        if (remainingBlocks == 1) {
            risk += 0.28;
        } else if (remainingBlocks == 2) {
            risk += 0.045;
        }

        risk += Math.min(0.08, moveCount * 0.002);
        return Math.min(risk, 0.70);
    }

    private boolean didTowerCollapse(double risk) {
        if (stability <= 0.0) {
            return true;
        }
        if (risk < 0.22 && stability > 0.35) {
            return false;
        }

        double collapseChance = Math.max(0.0, risk - 0.22);
        collapseChance += Math.max(0.0, 0.34 - stability) * 0.55;
        return random.nextDouble() < Math.min(0.62, collapseChance);
    }

    private void collapseGame() {
        stability = 0.0;
        gameOver = true;
        updateGameStatus();
        towerPanel.repaint();
        JOptionPane.showMessageDialog(
                this,
                "The tower collapsed. Game over.",
                "Collapse",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private double evaluateBalanceRisk() {
        double worstBalanceRisk = 0.0;
        double supportPenalty = 0.0;

        for (int supportLevel = 0; supportLevel < currentHeight - 1; supportLevel++) {
            if (countBlocksAtLevel(supportLevel) == 0) {
                return 1.0;
            }

            Bounds support = getLevelBounds(supportLevel);
            CenterOfMass load = getCenterOfMassAbove(supportLevel);
            if (support == null || load == null) {
                continue;
            }

            double xOverflow = Math.max(0.0, Math.max(
                    support.minX - SUPPORT_MARGIN - load.x,
                    load.x - support.maxX - SUPPORT_MARGIN
            ));
            double zOverflow = Math.max(0.0, Math.max(
                    support.minZ - SUPPORT_MARGIN - load.z,
                    load.z - support.maxZ - SUPPORT_MARGIN
            ));

            double overflow = Math.hypot(xOverflow, zOverflow);
            if (overflow > 0) {
                worstBalanceRisk = Math.max(worstBalanceRisk, Math.min(0.55, overflow / 190.0));
            }

            int blocks = countBlocksAtLevel(supportLevel);
            if (blocks == 1 && supportLevel < currentHeight - 2) {
                supportPenalty = Math.max(supportPenalty, 0.16);
            } else if (blocks == 2 && supportLevel < currentHeight / 3) {
                supportPenalty = Math.max(supportPenalty, 0.035);
            }
        }

        return Math.min(1.0, worstBalanceRisk + supportPenalty);
    }

    private int countBlocksAtLevel(int level) {
        int count = 0;
        for (int column = 0; column < PLAYER_SLOTS; column++) {
            if (tower[level][column] == 1) {
                count++;
            }
        }
        return count;
    }

    private Bounds getLevelBounds(int level) {
        Bounds bounds = null;
        for (int column = 0; column < PLAYER_SLOTS; column++) {
            if (tower[level][column] == 1) {
                Bounds blockBounds = getBlockBounds(level, column);
                bounds = bounds == null ? blockBounds : bounds.union(blockBounds);
            }
        }
        return bounds;
    }

    private CenterOfMass getCenterOfMassAbove(int supportLevel) {
        double totalWeight = 0.0;
        double weightedX = 0.0;
        double weightedZ = 0.0;

        for (int level = supportLevel + 1; level < currentHeight; level++) {
            double levelWeight = 1.0 + (level - supportLevel) * 0.04;
            for (int column = 0; column < PLAYER_SLOTS; column++) {
                if (tower[level][column] == 1) {
                    Bounds bounds = getBlockBounds(level, column);
                    weightedX += bounds.centerX() * levelWeight;
                    weightedZ += bounds.centerZ() * levelWeight;
                    totalWeight += levelWeight;
                }
            }
        }

        if (totalWeight == 0.0) {
            return null;
        }
        return new CenterOfMass(weightedX / totalWeight, weightedZ / totalWeight);
    }

    private Bounds getBlockBounds(int level, int column) {
        if (isRotatedLayer(level)) {
            double minX = (column - 1) * (BLOCK_WIDTH + BLOCK_GAP) - BLOCK_WIDTH / 2.0;
            return new Bounds(minX, minX + BLOCK_WIDTH, -BLOCK_LENGTH / 2.0, BLOCK_LENGTH / 2.0);
        }

        double minZ = (column - 1) * (BLOCK_WIDTH + BLOCK_GAP) - BLOCK_WIDTH / 2.0;
        return new Bounds(-BLOCK_LENGTH / 2.0, BLOCK_LENGTH / 2.0, minZ, minZ + BLOCK_WIDTH);
    }

    private boolean isRotatedLayer(int level) {
        return level % 2 == 1;
    }

    private void prepareTopPlacement() {
        int topLevel = currentHeight - 1;
        if (isLevelFull(topLevel)) {
            if (currentHeight == MAX_HEIGHT) {
                gameOver = true;
                return;
            }

            topLevel = currentHeight++;
            for (int column = 0; column < PLAYER_SLOTS; column++) {
                tower[topLevel][column] = 0;
                towerOwner[topLevel][column] = -1;
            }
            nudgeViewUpForNewLevel();
        }

        awaitingPlacement = true;
        pendingPlacementLevel = topLevel;
        pendingPlacementPlayer = currentPlayer;
    }

    private void placePendingBlock(int column) {
        if (!isValidPlacement(pendingPlacementLevel, column)) {
            return;
        }

        tower[pendingPlacementLevel][column] = 1;
        towerOwner[pendingPlacementLevel][column] = pendingPlacementPlayer;
        awaitingPlacement = false;
        pendingPlacementLevel = -1;
        pendingPlacementPlayer = -1;
        clearHover();
        moveCount++;

        if (didTowerCollapse(evaluateBalanceRisk() * 0.45)) {
            collapseGame();
            return;
        }

        towerPanel.revalidate();
        towerPanel.repaint();
        advanceTurn();
    }

    private int getBestPlacementColumn() {
        int[] preferredColumns = getTopPlacementOrder(pendingPlacementLevel);
        int bestColumn = preferredColumns[0];
        double lowestRisk = Double.MAX_VALUE;

        for (int column : preferredColumns) {
            if (!isValidPlacement(pendingPlacementLevel, column)) {
                continue;
            }

            tower[pendingPlacementLevel][column] = 1;
            towerOwner[pendingPlacementLevel][column] = pendingPlacementPlayer;
            double risk = evaluateBalanceRisk();
            tower[pendingPlacementLevel][column] = 0;
            towerOwner[pendingPlacementLevel][column] = -1;

            if (risk < lowestRisk) {
                lowestRisk = risk;
                bestColumn = column;
            }
        }

        return bestColumn;
    }

    private int[] getTopPlacementOrder(int topLevel) {
        if (countBlocksAtLevel(topLevel) == 0) {
            return new int[]{1, 0, 2};
        }
        return isRotatedLayer(topLevel) ? new int[]{1, 0, 2} : new int[]{1, 2, 0};
    }

    private boolean isLevelFull(int level) {
        for (int column = 0; column < PLAYER_SLOTS; column++) {
            if (tower[level][column] == 0) {
                return false;
            }
        }
        return true;
    }

    private void advanceTurn() {
        currentPlayer = (currentPlayer + 1) % playerCount;
        updateGameStatus();
    }

    private void scheduleAiMove() {
        Timer timer = new Timer(900, event -> {
            if (gameOver || !isCurrentPlayerAi()) {
                return;
            }

            int[] bestMove = findBestAiMove();
            if (bestMove != null) {
                executeMove(bestMove[0], bestMove[1]);
            }
        });
        timer.setRepeats(false);
        timer.start();
    }

    private int[] findBestAiMove() {
        int[] bestMove = null;
        double lowestRisk = Double.MAX_VALUE;
        int highestCompletedLevel = getHighestCompletedLevel();

        for (int level = 0; level < highestCompletedLevel; level++) {
            for (int column = 0; column < PLAYER_SLOTS; column++) {
                if (isValidMove(level, column)) {
                    double risk = calculateRisk(level, column) + random.nextDouble() * 0.03;
                    if (risk < lowestRisk) {
                        lowestRisk = risk;
                        bestMove = new int[]{level, column};
                    }
                }
            }
        }
        return bestMove;
    }

    private void updateHover(int row, int column) {
        if (hoveredRow == row && hoveredColumn == column) {
            return;
        }

        hoveredRow = row;
        hoveredColumn = column;
        towerPanel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        towerPanel.repaint();
    }

    private void clearHover() {
        hoveredRow = -1;
        hoveredColumn = -1;

        if (towerPanel != null) {
            towerPanel.setCursor(Cursor.getDefaultCursor());
            towerPanel.repaint();
        }
    }

    private void scrollToTowerBase() {
        Timer timer = new Timer(100, event -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
        timer.setRepeats(false);
        timer.start();
    }

    private void nudgeViewUpForNewLevel() {
        Timer timer = new Timer(50, event -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(Math.max(0, vertical.getValue() - BLOCK_HEIGHT - BLOCK_GAP));
        });
        timer.setRepeats(false);
        timer.start();
    }

    private void returnToMenu() {
        gameStarted = false;
        clearHover();
        cardLayout.show(mainContainer, MENU_CARD);
    }

    private final class TowerPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (!gameStarted) {
                return;
            }

            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                paintTower(g2);
            } finally {
                g2.dispose();
            }
        }

        private void paintTower(Graphics2D g2) {
            Theme theme = currentTheme();
            paintTowerShadow(g2, theme);

            for (int row = 0; row < currentHeight; row++) {
                for (int column = 0; column < PLAYER_SLOTS; column++) {
                    BlockProjection projection = createProjection(row, column);

                    if (tower[row][column] == 1) {
                        paintBlock(g2, theme, row, column, projection);
                    } else {
                        paintEmptySlot(g2, theme, projection);
                    }
                }
            }
        }

        private void paintTowerShadow(Graphics2D g2, Theme theme) {
            int towerWidth = getProjectedTowerWidth();
            int shadowWidth = towerWidth + 70;
            int shadowHeight = 26;
            int x = getWidth() / 2 - shadowWidth / 2;
            int y = getTowerBaseY() + 10;

            Color shadow = new Color(
                    theme.blockShadow.getRed(),
                    theme.blockShadow.getGreen(),
                    theme.blockShadow.getBlue(),
                    darkMode ? 105 : 60
            );
            g2.setColor(shadow);
            g2.fillOval(x, y, shadowWidth, shadowHeight);
        }

        private int getTowerStartY() {
            int totalHeight = currentHeight * (BLOCK_HEIGHT + LAYER_GAP)
                    + PANEL_PADDING * 2
                    + getProjectedDepthHeight();
            int panelHeight = Math.max(getHeight(), totalHeight);
            return panelHeight - PANEL_PADDING - currentHeight * (BLOCK_HEIGHT + LAYER_GAP);
        }

        private int getTowerBaseY() {
            return getTowerStartY() + currentHeight * (BLOCK_HEIGHT + LAYER_GAP);
        }

        private BlockProjection createProjection(int row, int column) {
            int x;
            int z;
            int width;
            int depth;

            if (isRotatedLayer(row)) {
                width = BLOCK_WIDTH;
                depth = BLOCK_LENGTH;
                x = (column - 1) * (BLOCK_WIDTH + BLOCK_GAP) - BLOCK_WIDTH / 2;
                z = -BLOCK_LENGTH / 2;
            } else {
                width = BLOCK_LENGTH;
                depth = BLOCK_WIDTH;
                x = -BLOCK_LENGTH / 2;
                z = (column - 1) * (BLOCK_WIDTH + BLOCK_GAP) - BLOCK_WIDTH / 2;
            }

            return new BlockProjection(
                    x,
                    z,
                    row * (BLOCK_HEIGHT + LAYER_GAP),
                    width,
                    depth,
                    BLOCK_HEIGHT,
                    getWidth() / 2,
                    getTowerBaseY()
            );
        }

        private boolean isRotatedLayer(int row) {
            return row % 2 == 1;
        }

        private int getProjectedTowerWidth() {
            return (int) Math.round((BLOCK_LENGTH + BLOCK_WIDTH * PLAYER_SLOTS) * ISO_X_SCALE);
        }

        private int getProjectedDepthHeight() {
            return (int) Math.round((BLOCK_LENGTH + BLOCK_WIDTH * PLAYER_SLOTS) * ISO_DEPTH_SCALE);
        }

        private void paintBlock(Graphics2D g2, Theme theme, int row, int column, BlockProjection projection) {
            boolean hovered = row == hoveredRow && column == hoveredColumn;
            int owner = towerOwner[row][column];
            Color base = hovered ? lighten(theme.blockBase, 32) : theme.blockBase;
            Color top = hovered ? lighten(theme.blockHighlight, 35) : theme.blockHighlight;
            Color xSide = darken(base, darkMode ? 20 : 34);
            Color zSide = darken(base, darkMode ? 34 : 48);
            Color front = hovered ? lighten(base, 12) : base;
            Color outline = hovered ? Color.WHITE : theme.border;

            g2.setColor(theme.blockShadow);
            g2.fill(projection.shadow);

            g2.setColor(zSide);
            g2.fill(projection.zFace);

            g2.setColor(xSide);
            g2.fill(projection.xFace);

            g2.setColor(front);
            g2.fill(projection.nearFace);

            g2.setColor(top);
            g2.fill(projection.topFace);

            g2.setColor(darken(outline, darkMode ? 0 : 25));
            g2.setStroke(new BasicStroke(hovered ? 2.0f : 1.1f));
            g2.draw(projection.topFace);
            g2.draw(projection.xFace);
            g2.draw(projection.zFace);
            g2.draw(projection.nearFace);

            g2.setColor(new Color(255, 255, 255, darkMode ? 28 : 90));
            g2.setStroke(new BasicStroke(1.0f));
            g2.drawLine(
                    projection.highlightStart.x,
                    projection.highlightStart.y,
                    projection.highlightEnd.x,
                    projection.highlightEnd.y
            );

            if (owner >= 0) {
                g2.setColor(playerColors[owner]);
                g2.setStroke(new BasicStroke(2.4f));
                g2.draw(projection.nearFace);
            }
        }

        private void paintEmptySlot(Graphics2D g2, Theme theme, BlockProjection projection) {
            Color empty = darkMode ? theme.emptySlot : lighten(theme.emptySlot, 6);
            g2.setColor(empty);
            g2.fill(projection.topFace);
            g2.setColor(new Color(theme.border.getRed(), theme.border.getGreen(), theme.border.getBlue(), darkMode ? 95 : 120));
            g2.setStroke(new BasicStroke(1.0f));
            g2.draw(projection.topFace);
        }

        private int[] getSlotAt(int x, int y, boolean includeEmptySlots) {
            for (int row = currentHeight - 1; row >= 0; row--) {
                for (int column = PLAYER_SLOTS - 1; column >= 0; column--) {
                    if (!includeEmptySlots && tower[row][column] == 0) {
                        continue;
                    }
                    if (includeEmptySlots && row != pendingPlacementLevel) {
                        continue;
                    }

                    BlockProjection projection = createProjection(row, column);
                    if (projection.contains(x, y)) {
                        return new int[]{row, column};
                    }
                }
            }
            return null;
        }

        @Override
        public Dimension getPreferredSize() {
            int height = gameStarted
                    ? currentHeight * (BLOCK_HEIGHT + LAYER_GAP) + PANEL_PADDING * 2 + getProjectedDepthHeight()
                    : FRAME_HEIGHT - 160;
            return new Dimension(FRAME_WIDTH, Math.max(FRAME_HEIGHT - 160, height));
        }
    }

    private static Color lighten(Color color, int amount) {
        return new Color(
                Math.min(255, color.getRed() + amount),
                Math.min(255, color.getGreen() + amount),
                Math.min(255, color.getBlue() + amount),
                color.getAlpha()
        );
    }

    private static Color darken(Color color, int amount) {
        return new Color(
                Math.max(0, color.getRed() - amount),
                Math.max(0, color.getGreen() - amount),
                Math.max(0, color.getBlue() - amount),
                color.getAlpha()
        );
    }

    private static Shape createSquircle(int x, int y, int width, int height, int radius) {
        int r = Math.min(radius, Math.min(width, height) / 2);
        double c = r * 0.62;
        Path2D path = new Path2D.Double();
        path.moveTo(x + r, y);
        path.lineTo(x + width - r, y);
        path.curveTo(x + width - c, y, x + width, y + c, x + width, y + r);
        path.lineTo(x + width, y + height - r);
        path.curveTo(x + width, y + height - c, x + width - c, y + height, x + width - r, y + height);
        path.lineTo(x + r, y + height);
        path.curveTo(x + c, y + height, x, y + height - c, x, y + height - r);
        path.lineTo(x, y + r);
        path.curveTo(x, y + c, x + c, y, x + r, y);
        path.closePath();
        return path;
    }

    private final class BackgroundPanel extends JPanel {
        private BackgroundPanel() {
            setOpaque(false);
        }

        private BackgroundPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Theme theme = currentTheme();
                g2.setColor(theme.background);
                g2.fillRect(0, 0, getWidth(), getHeight());

                Color wash = darkMode
                        ? new Color(255, 255, 255, 10)
                        : new Color(255, 255, 255, 120);
                g2.setColor(wash);
                g2.fill(createSquircle(22, 22, Math.max(0, getWidth() - 44), Math.max(0, getHeight() - 44), 34));
            } finally {
                g2.dispose();
            }
            super.paintComponent(graphics);
        }
    }

    private final class SquirclePanel extends JPanel {
        private SquirclePanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Theme theme = currentTheme();
                Shape shape = createSquircle(0, 0, getWidth() - 1, getHeight() - 1, 28);
                g2.setColor(new Color(theme.blockShadow.getRed(), theme.blockShadow.getGreen(), theme.blockShadow.getBlue(), darkMode ? 80 : 28));
                g2.fill(createSquircle(0, 3, getWidth() - 1, getHeight() - 1, 28));
                g2.setColor(theme.surface);
                g2.fill(shape);
                g2.setColor(theme.border);
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(shape);
            } finally {
                g2.dispose();
            }
            super.paintComponent(graphics);
        }
    }

    private static final class SquircleButton extends JButton {
        private Color fillColor = new Color(38, 38, 52);
        private Color textColor = Color.WHITE;
        private Color borderColor = new Color(48, 48, 64);

        private SquircleButton(String text) {
            super(text);
            setOpaque(false);
            setMargin(new Insets(8, 16, 8, 16));
        }

        private void setTheme(Color fillColor, Color textColor, Color borderColor) {
            this.fillColor = fillColor;
            this.textColor = textColor;
            this.borderColor = borderColor;
            setForeground(textColor);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                ButtonModel model = getModel();
                Color fill = fillColor;
                if (model.isPressed()) {
                    fill = darken(fill, 14);
                } else if (model.isRollover()) {
                    fill = lighten(fill, 16);
                }

                Shape shape = createSquircle(0, 0, getWidth() - 1, getHeight() - 1, SQUIRCLE_RADIUS);
                g2.setColor(new Color(0, 0, 0, 28));
                g2.fill(createSquircle(1, 3, getWidth() - 2, getHeight() - 2, SQUIRCLE_RADIUS));
                g2.setColor(fill);
                g2.fill(shape);
                g2.setColor(model.isRollover() ? lighten(borderColor, 26) : borderColor);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(shape);

                FontMetrics metrics = g2.getFontMetrics(getFont());
                int textX = (getWidth() - metrics.stringWidth(getText())) / 2;
                int textY = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
                g2.setFont(getFont());
                g2.setColor(isEnabled() ? textColor : darken(textColor, 70));
                g2.drawString(getText(), textX, textY);
            } finally {
                g2.dispose();
            }
        }
    }

    private static final class SquircleProgressBarUI extends BasicProgressBarUI {
        private final Color trackColor;

        private SquircleProgressBarUI(Color trackColor) {
            this.trackColor = trackColor;
        }

        @Override
        protected void paintDeterminate(Graphics graphics, JComponent component) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Insets insets = progressBar.getInsets();
                int width = progressBar.getWidth() - insets.left - insets.right;
                int height = progressBar.getHeight() - insets.top - insets.bottom;
                int x = insets.left;
                int y = insets.top;
                int amountFull = getAmountFull(insets, width, height);

                Shape track = createSquircle(x, y, width, height, 16);
                g2.setColor(trackColor);
                g2.fill(track);

                Shape oldClip = g2.getClip();
                g2.clip(track);
                g2.setColor(progressBar.getForeground());
                g2.fillRect(x, y, amountFull, height);
                g2.setClip(oldClip);

                g2.setColor(new Color(255, 255, 255, 75));
                g2.draw(track);

                if (progressBar.isStringPainted()) {
                    FontMetrics metrics = g2.getFontMetrics(progressBar.getFont());
                    String text = progressBar.getString();
                    int textX = x + (width - metrics.stringWidth(text)) / 2;
                    int textY = y + (height - metrics.getHeight()) / 2 + metrics.getAscent();
                    g2.setFont(progressBar.getFont());
                    g2.setColor(Color.WHITE);
                    g2.drawString(text, textX, textY);
                }
            } finally {
                g2.dispose();
            }
        }
    }

    private static final class BlockProjection {
        private final Shape topFace;
        private final Shape xFace;
        private final Shape zFace;
        private final Shape nearFace;
        private final Shape shadow;
        private final Point highlightStart;
        private final Point highlightEnd;

        private BlockProjection(
                int x,
                int z,
                int y,
                int width,
                int depth,
                int height,
                int screenCenterX,
                int screenBaseY
        ) {
            Point topNorthWest = project(x, z, y + height, screenCenterX, screenBaseY);
            Point topNorthEast = project(x + width, z, y + height, screenCenterX, screenBaseY);
            Point topSouthEast = project(x + width, z + depth, y + height, screenCenterX, screenBaseY);
            Point topSouthWest = project(x, z + depth, y + height, screenCenterX, screenBaseY);

            Point bottomNorthEast = project(x + width, z, y, screenCenterX, screenBaseY);
            Point bottomSouthEast = project(x + width, z + depth, y, screenCenterX, screenBaseY);
            Point bottomSouthWest = project(x, z + depth, y, screenCenterX, screenBaseY);

            this.topFace = polygon(topNorthWest, topNorthEast, topSouthEast, topSouthWest);
            this.xFace = polygon(topNorthEast, topSouthEast, bottomSouthEast, bottomNorthEast);
            this.zFace = polygon(topSouthWest, topSouthEast, bottomSouthEast, bottomSouthWest);
            this.nearFace = polygon(topSouthWest, topSouthEast, bottomSouthEast, bottomSouthWest);
            this.shadow = polygon(
                    translate(bottomSouthWest, 5, 7),
                    translate(bottomSouthEast, 5, 7),
                    translate(bottomSouthEast, 22, 15),
                    translate(bottomSouthWest, 22, 15)
            );

            this.highlightStart = midpoint(topNorthWest, topNorthEast, 0.18);
            this.highlightEnd = midpoint(topNorthWest, topNorthEast, 0.84);
        }

        private boolean contains(int x, int y) {
            return topFace.contains(x, y) || xFace.contains(x, y) || zFace.contains(x, y);
        }

        private static Point project(int x, int z, int y, int centerX, int baseY) {
            int screenX = centerX + (int) Math.round(x * ISO_X_SCALE - z * ISO_Z_SCALE);
            int screenY = baseY - y + (int) Math.round((x + z) * ISO_DEPTH_SCALE);
            return new Point(screenX, screenY);
        }

        private static Polygon polygon(Point a, Point b, Point c, Point d) {
            return new Polygon(
                    new int[]{a.x, b.x, c.x, d.x},
                    new int[]{a.y, b.y, c.y, d.y},
                    4
            );
        }

        private static Point translate(Point point, int dx, int dy) {
            return new Point(point.x + dx, point.y + dy);
        }

        private static Point midpoint(Point a, Point b, double amount) {
            return new Point(
                    (int) Math.round(a.x + (b.x - a.x) * amount),
                    (int) Math.round(a.y + (b.y - a.y) * amount)
            );
        }
    }

    private static final class Bounds {
        private final double minX;
        private final double maxX;
        private final double minZ;
        private final double maxZ;

        private Bounds(double minX, double maxX, double minZ, double maxZ) {
            this.minX = minX;
            this.maxX = maxX;
            this.minZ = minZ;
            this.maxZ = maxZ;
        }

        private Bounds union(Bounds other) {
            return new Bounds(
                    Math.min(minX, other.minX),
                    Math.max(maxX, other.maxX),
                    Math.min(minZ, other.minZ),
                    Math.max(maxZ, other.maxZ)
            );
        }

        private double centerX() {
            return (minX + maxX) / 2.0;
        }

        private double centerZ() {
            return (minZ + maxZ) / 2.0;
        }
    }

    private static final class CenterOfMass {
        private final double x;
        private final double z;

        private CenterOfMass(double x, double z) {
            this.x = x;
            this.z = z;
        }
    }

    private static final class Theme {
        private final Color background;
        private final Color surface;
        private final Color buttonBackground;
        private final Color primaryText;
        private final Color secondaryText;
        private final Color blockBase;
        private final Color blockShadow;
        private final Color blockHighlight;
        private final Color emptySlot;
        private final Color progressBackground;
        private final Color border;

        private Theme(
                Color background,
                Color surface,
                Color buttonBackground,
                Color primaryText,
                Color secondaryText,
                Color blockBase,
                Color blockShadow,
                Color blockHighlight,
                Color emptySlot,
                Color progressBackground,
                Color border
        ) {
            this.background = background;
            this.surface = surface;
            this.buttonBackground = buttonBackground;
            this.primaryText = primaryText;
            this.secondaryText = secondaryText;
            this.blockBase = blockBase;
            this.blockShadow = blockShadow;
            this.blockHighlight = blockHighlight;
            this.emptySlot = emptySlot;
            this.progressBackground = progressBackground;
            this.border = border;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (ReflectiveOperationException | UnsupportedLookAndFeelException exception) {
                System.err.println("Could not load cross-platform look and feel.");
            }

            new JengaGameGUI().setVisible(true);
        });
    }
}
