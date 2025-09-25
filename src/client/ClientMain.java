package client;

import common.Board;
import common.Cell;
import common.GameService;
import common.Ship;

import javax.swing.*;
import java.awt.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.RemoteException;

import java.util.Random;

public class ClientMain {

    private static GameService gameService;
    private static String playerName;
    private static JFrame frame;
    private static JPanel playerPanel;
    private static JPanel opponentPanel;
    private static JLabel statusLabel;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Realizamos operaciones de red antes de crear la GUI
                // En una aplicación real, es posible una pantalla de carga
                Registry registry = LocateRegistry.getRegistry("10.147.20.101", 1099);
                gameService = (GameService) registry.lookup("Battleship");


                playerName = JOptionPane.showInputDialog("Ingresa tu apodo:");
                if (gameService.registerPlayer(playerName)) {
                    initializeGUI();
                    startPingThread();
                    // Esperar a que el juego esté listo para la colocación de los barcos
                    new Thread(() -> {
                        try {
                            SwingUtilities.invokeLater(() -> statusLabel.setText("Esperando contrincante...(Los barcos se mostraran cuando inicie la partida)"));

                            while (true) {
                                String currentState = gameService.getGameState();
                                if ("PLACING_SHIPS".equals(currentState) || "IN_PROGRESS".equals(currentState)) {
                                    break;
                                }
                                Thread.sleep(1000);
                            }

                            // Ahora en estado PLACING_SHIPS
                            SwingUtilities.invokeLater(() -> statusLabel.setText("Colocando Barcos..."));
                            placeShips(); // Esto colocará 5 barcos

                            // Enviar señal al servidor de que los barcos están colocados
                            gameService.areAllShipsPlaced(playerName);

                            startGameLoop();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }).start();
                } else {
                    JOptionPane.showMessageDialog(null, "Juego Completo");
                }
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Error de conexion con el servidor: " + e.getMessage(), "Conexion de Error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }

    private static void initializeGUI() {
        frame = new JFrame("Battleship - " + playerName);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 500);

        playerPanel = new JPanel(new GridLayout(10, 10));
        opponentPanel = new JPanel(new GridLayout(10, 10));
        statusLabel = new JLabel("Esperando contrincante...(Los barcos se mostraran cuando inicie la partida)"); // Estado inicial más preciso

        // Inicializar los tableros con casillas azules vacías
        initializeGrid(playerPanel);
        initializeGrid(opponentPanel);

        frame.setLayout(new BorderLayout());
        JPanel boardsPanel = new JPanel(new GridLayout(1, 2));
        boardsPanel.add(createTitledPanel(playerPanel, "Tu tablero"));
        boardsPanel.add(createTitledPanel(opponentPanel, "Tablero del oponente"));

        frame.add(boardsPanel, BorderLayout.CENTER);
        frame.add(statusLabel, BorderLayout.SOUTH);

        frame.setVisible(true);
    }

    private static void initializeGrid(JPanel panel) {
        panel.removeAll();
        for (int i = 0; i < 100; i++) { // Tablero de 10x10
            JButton button = new JButton();
            button.setBackground(Color.BLUE);
            button.setEnabled(false); // Los botones no son interactivos hasta que sea el turno del jugador
            panel.add(button);
        }
        panel.revalidate();
        panel.repaint();
    }

    private static void placeShips() throws Exception {
        Random random = new Random();
        int[] shipSizes = {5, 4, 3, 3, 2};
        int boardSize = 10; // Asumiendo un tablero de 10x10

        for (int size : shipSizes) {
            boolean placed = false;
            while (!placed) {
                int x = random.nextInt(boardSize);
                int y = random.nextInt(boardSize);
                boolean isHorizontal = random.nextBoolean();
                
                if (gameService.placeShip(playerName, new Ship(size), x, y, isHorizontal)) {
                    placed = true;
                }
            }
        }

        // Actualizar la GUI en el EDT para mostrar los barcos colocados
        SwingUtilities.invokeLater(() -> {
            try {
                updateBoards();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private static void startGameLoop() {
        new Thread(() -> {
            try {
                while (!gameService.isGameOver()) {
                    // Obtener el estado del servidor
                    String currentPlayer = gameService.getCurrentTurnPlayer();
                    
                    // Actualizar la GUI en el EDT
                    SwingUtilities.invokeLater(() -> {
                        try {
                            if (playerName.equals(currentPlayer)) {
                                statusLabel.setText("Tu turno.");
                                enableOpponentBoard(true);
                            } else {
                                statusLabel.setText("Esperando a " + (currentPlayer != null ? currentPlayer : "oponente") + "...");
                                enableOpponentBoard(false);
                            }
                            updateBoards();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    });
                    
                    Thread.sleep(1000);
                }
                // El juego ha terminado, actualizar la GUI en el EDT
                String winner = gameService.getWinner();
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Game Over! Ganador: " + winner);
                    enableOpponentBoard(false);
                });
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

                    // Deshabilitar el botón si la casilla ya ha sido atacada
                    if (cell.isHit()) {
                        button.setEnabled(false);
                    }
                }
                panel.add(button);
            }
        }
        panel.revalidate();
        panel.repaint();
    }

    private static void attack(int x, int y) {
        // Deshabilitar el tablero para evitar múltiples ataques mientras uno está en progreso
        enableOpponentBoard(false);
        // Realizar llamada de red fuera del EDT
        new Thread(() -> {
            try {
                gameService.attack(playerName, x, y);
                // Actualizar la GUI en el EDT
                SwingUtilities.invokeLater(() -> {
                    try {
                        updateBoards();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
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

    private static void startPingThread() {
        Thread pingThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    gameService.ping(playerName);
                    Thread.sleep(5000); // Enviar ping cada 5 segundos
                } catch (RemoteException e) {
                    System.err.println("Se perdió la conexión con el servidor.");
                    break; // Dejar de enviar pings si el servidor es inalcanzable
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); // Preservar el estado de interrupción
                    break;
                }
            }
        });
        pingThread.setDaemon(true); // Permite que la JVM se cierre
        pingThread.start();
    }
}