package client;

import common.Board;
import common.Cell;
import common.GameService;
import common.Ship;

import javax.swing.*;
import java.awt.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class ClientMain {

    private static GameService gameService;
    private static String playerName;
    private static JFrame frame;
    private static JPanel playerPanel;
    private static JPanel opponentPanel;
    private static JLabel statusLabel;

    public static void main(String[] args) {
        try {
            Registry registry = LocateRegistry.getRegistry("localhost", 1099);
            gameService = (GameService) registry.lookup("Battleship");

            playerName = JOptionPane.showInputDialog("Enter your name:");
            if (gameService.registerPlayer(playerName)) {
                initializeGUI();
                placeShips();
                startGameLoop();
            } else {
                JOptionPane.showMessageDialog(null, "Game is full.");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void initializeGUI() {
        frame = new JFrame("Battleship - " + playerName);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 500);

        playerPanel = new JPanel(new GridLayout(10, 10));
        opponentPanel = new JPanel(new GridLayout(10, 10));
        statusLabel = new JLabel("Placing ships...");

        frame.setLayout(new BorderLayout());
        JPanel boardsPanel = new JPanel(new GridLayout(1, 2));
        boardsPanel.add(createTitledPanel(playerPanel, "Your Board"));
        boardsPanel.add(createTitledPanel(opponentPanel, "Opponent's Board"));

        frame.add(boardsPanel, BorderLayout.CENTER);
        frame.add(statusLabel, BorderLayout.SOUTH);

        frame.setVisible(true);
    }

    private static void placeShips() throws Exception {
        // Hardcoded ship placement for simplicity
        gameService.placeShip(playerName, new Ship(5), 0, 0, true);
        gameService.placeShip(playerName, new Ship(4), 0, 2, false);
        gameService.placeShip(playerName, new Ship(3), 3, 3, true);
        gameService.placeShip(playerName, new Ship(3), 6, 5, false);
        gameService.placeShip(playerName, new Ship(2), 8, 8, true);

        gameService.areAllShipsPlaced(playerName);
        updateBoards();
    }

    private static void startGameLoop() {
        new Thread(() -> {
            try {
                while (!gameService.isGameOver()) {
                    String currentPlayer = gameService.getCurrentTurnPlayer();
                    if (playerName.equals(currentPlayer)) {
                        statusLabel.setText("Your turn.");
                        enableOpponentBoard(true);
                    } else {
                        statusLabel.setText("Waiting for " + (currentPlayer != null ? currentPlayer : "opponent") + "...");
                        enableOpponentBoard(false);
                    }
                    updateBoards();
                    Thread.sleep(1000);
                }
                String winner = gameService.getWinner();
                statusLabel.setText("Game Over! Winner: " + winner);
                enableOpponentBoard(false);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private static void updateBoards() throws Exception {
        Board playerBoard = gameService.getPlayerBoard(playerName);
        String opponentName = gameService.getOpponentName(playerName);
        Board opponentBoard = opponentName != null ? gameService.getPlayerBoard(opponentName) : null;

        updateGrid(playerPanel, playerBoard, false);
        if (opponentBoard != null) {
            updateGrid(opponentPanel, opponentBoard, true);
        }
    }

    private static void updateGrid(JPanel panel, Board board, boolean isOpponent) {
        panel.removeAll();
        for (int y = 0; y < board.getSize(); y++) {
            for (int x = 0; x < board.getSize(); x++) {
                JButton button = new JButton();
                Cell cell = board.getCell(x, y);
                switch (cell.getState()) {
                    case EMPTY:
                        button.setBackground(Color.BLUE);
                        break;
                    case SHIP:
                        button.setBackground(isOpponent ? Color.BLUE : Color.GRAY);
                        break;
                    case HIT:
                        button.setBackground(Color.RED);
                        break;
                    case MISS:
                        button.setBackground(Color.CYAN);
                        break;
                }
                if (isOpponent) {
                    final int finalX = x;
                    final int finalY = y;
                    button.addActionListener(e -> attack(finalX, finalY));
                }
                panel.add(button);
            }
        }
        panel.revalidate();
        panel.repaint();
    }

    private static void attack(int x, int y) {
        try {
            gameService.attack(playerName, x, y);
            updateBoards();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void enableOpponentBoard(boolean enabled) {
        for (Component comp : opponentPanel.getComponents()) {
            comp.setEnabled(enabled);
        }
    }

    private static JPanel createTitledPanel(JPanel panel, String title) {
        JPanel titledPanel = new JPanel(new BorderLayout());
        titledPanel.setBorder(BorderFactory.createTitledBorder(title));
        titledPanel.add(panel, BorderLayout.CENTER);
        return titledPanel;
    }
}