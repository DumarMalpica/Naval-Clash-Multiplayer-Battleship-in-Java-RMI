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

/**
 * Clase principal para el cliente del juego de Batalla Naval.
 * Se encarga de la interfaz gráfica de usuario (GUI) y la comunicación con el servidor.
 */
public class ClientMain {

    private static GameService gameService; // Objeto remoto para comunicarse con el servidor
    private static String playerName;       // Nombre de este jugador
    private static JFrame frame;            // Ventana principal de la aplicación
    private static JPanel playerPanel;      // Panel para el tablero del jugador
    private static JPanel opponentPanel;    // Panel para el tablero del oponente
    private static JLabel statusLabel;      // Etiqueta para mostrar el estado del juego

    /**
     * Punto de entrada de la aplicación cliente.
     * @param args Argumentos de línea de comandos (no utilizados).
     */
    public static void main(String[] args) {
        // Ejecutar la inicialización de la GUI en el Event Dispatch Thread (EDT) de Swing.
        SwingUtilities.invokeLater(() -> {
            try {
                // --- Conexión RMI ---
                String serverAddress = JOptionPane.showInputDialog("Ingresa la dirección IP del servidor:", "3.236.145.102");
                if (serverAddress == null) {
                    System.exit(0); // El usuario canceló
                }
                Registry registry = LocateRegistry.getRegistry(serverAddress, 8080);
                gameService = (GameService) registry.lookup("Battleship");

                // --- Registro del Jugador ---
                playerName = JOptionPane.showInputDialog("Ingresa tu apodo:");
                if (gameService.registerPlayer(playerName)) {
                    initializeGUI();
                    startPingThread(); // Inicia el hilo que mantiene viva la conexión

                    // Inicia un hilo para manejar la lógica de espera y el inicio del juego.
                    new Thread(() -> {
                        try {
                            SwingUtilities.invokeLater(() -> statusLabel.setText("Esperando contrincante...(Los barcos se mostrarán cuando inicie la partida)"));

                            // Espera hasta que el servidor indique que es hora de colocar barcos.
                            while (true) {
                                String currentState = gameService.getGameState();
                                if ("PLACING_SHIPS".equals(currentState) || "IN_PROGRESS".equals(currentState)) {
                                    break;
                                }
                                Thread.sleep(1000);
                            }

                            // Coloca los barcos automáticamente.
                            SwingUtilities.invokeLater(() -> statusLabel.setText("Colocando Barcos..."));
                            placeShips();

                            // Notifica al servidor que este cliente ha terminado de colocar sus barcos.
                            gameService.areAllShipsPlaced(playerName);

                            // Inicia el bucle principal del juego.
                            startGameLoop();
                        } catch (Exception e) {
                            handleConnectionError(e);
                        }
                    }).start();
                } else {
                    JOptionPane.showMessageDialog(null, "El juego ya está lleno.");
                }
            } catch (Exception e) {
                handleConnectionError(e);
            }
        });
    }

    /**
     * Inicializa la interfaz gráfica de usuario (GUI).
     * Crea la ventana, los paneles para los tableros y la etiqueta de estado.
     */
    private static void initializeGUI() {
        frame = new JFrame("Battleship - " + playerName);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 500);

        playerPanel = new JPanel(new GridLayout(10, 10));
        opponentPanel = new JPanel(new GridLayout(10, 10));
        statusLabel = new JLabel("Esperando contrincante...(Los barcos se mostrarán cuando inicie la partida)");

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

    /**
     * Rellena un panel con botones azules deshabilitados para representar un tablero vacío.
     * @param panel El panel a inicializar.
     */
    private static void initializeGrid(JPanel panel) {
        panel.removeAll();
        for (int i = 0; i < 100; i++) {
            JButton button = new JButton();
            button.setBackground(Color.BLUE);
            button.setEnabled(false);
            panel.add(button);
        }
        panel.revalidate();
        panel.repaint();
    }

    /**
     * Coloca los barcos de forma aleatoria en el tablero y lo notifica al servidor.
     */
    private static void placeShips() throws Exception {
        Random random = new Random();
        int[] shipSizes = {5, 4, 3, 3, 2}; // Tamaños estándar de barcos
        int boardSize = 10;

        for (int size : shipSizes) {
            boolean placed = false;
            while (!placed) {
                int x = random.nextInt(boardSize);
                int y = random.nextInt(boardSize);
                boolean isHorizontal = random.nextBoolean();
                
                // Llama al método remoto del servidor para intentar colocar el barco
                if (gameService.placeShip(playerName, new Ship(size), x, y, isHorizontal)) {
                    placed = true;
                }
            }
        }

        // Actualiza la GUI para mostrar los barcos recién colocados.
        SwingUtilities.invokeLater(() -> {
            try {
                updateBoards();
            } catch (Exception e) {
                handleConnectionError(e);
            }
        });
    }

    /**
     * Inicia el bucle principal del juego en un hilo separado.
     * Este bucle consulta periódicamente el estado del juego al servidor y actualiza la GUI.
     */
    private static void startGameLoop() {
        new Thread(() -> {
            try {
                while (!gameService.isGameOver()) {
                    final String currentPlayer = gameService.getCurrentTurnPlayer();
                    
                    // Actualiza la GUI en el EDT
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
                            handleConnectionError(e);
                        }
                    });
                    
                    Thread.sleep(1000); // Espera 1 segundo antes de la siguiente consulta
                }

                // El juego ha terminado, muestra el ganador.
                final String winner = gameService.getWinner();
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Game Over! Ganador: " + winner);
                    enableOpponentBoard(false);
                });
            } catch (Exception e) {
                handleConnectionError(e);
            }
        }).start();
    }

    /**
     * Pide al servidor los tableros actualizados y llama a updateGrid para redibujarlos.
     */
    private static void updateBoards() throws Exception {
        Board playerBoard = gameService.getPlayerBoard(playerName);
        String opponentName = gameService.getOpponentName(playerName);
        Board opponentBoard = opponentName != null ? gameService.getPlayerBoard(opponentName) : null;

        updateGrid(playerPanel, playerBoard, false);
        if (opponentBoard != null) {
            updateGrid(opponentPanel, opponentBoard, true);
        }
    }

    /**
     * Actualiza la visualización de un tablero (panel) basándose en el estado del objeto Board.
     * @param panel El JPanel que se va a actualizar.
     * @param board El objeto Board con el estado de las celdas.
     * @param isOpponent true si es el tablero del oponente (para añadir listeners de ataque).
     */
    private static void updateGrid(JPanel panel, Board board, boolean isOpponent) {
        panel.removeAll();
        for (int y = 0; y < board.getSize(); y++) {
            for (int x = 0; x < board.getSize(); x++) {
                JButton button = new JButton();
                Cell cell = board.getCell(x, y);
                switch (cell.getState()) {
                    case EMPTY: button.setBackground(Color.BLUE); break;
                    case SHIP:  button.setBackground(isOpponent ? Color.BLUE : Color.GRAY); break;
                    case HIT:   button.setBackground(Color.RED); break;
                    case MISS:  button.setBackground(Color.CYAN); break;
                }

                if (isOpponent) {
                    final int finalX = x;
                    final int finalY = y;
                    button.addActionListener(e -> attack(finalX, finalY));
                    if (cell.isHit()) {
                        button.setEnabled(false); // Deshabilita si ya fue atacado
                    }
                }
                panel.add(button);
            }
        }
        panel.revalidate();
        panel.repaint();
    }

    /**
     * Se ejecuta cuando el jugador hace clic en una celda del oponente.
     * Llama al método de ataque del servidor en un nuevo hilo.
     * @param x Coordenada X del ataque.
     * @param y Coordenada Y del ataque.
     */
    private static void attack(int x, int y) {
        enableOpponentBoard(false); // Evita múltiples ataques
        new Thread(() -> {
            try {
                gameService.attack(playerName, x, y);
                SwingUtilities.invokeLater(() -> {
                    try {
                        updateBoards();
                    } catch (Exception e) {
                        handleConnectionError(e);
                    }
                });
            } catch (Exception e) {
                handleConnectionError(e);
            }
        }).start();
    }

    /**
     * Habilita o deshabilita todos los botones en el tablero del oponente.
     * @param enabled true para habilitar, false para deshabilitar.
     */
    private static void enableOpponentBoard(boolean enabled) {
        for (Component comp : opponentPanel.getComponents()) {
            comp.setEnabled(enabled);
        }
    }

    /**
     * Crea un panel con un borde y un título.
     * @param panel El panel a envolver.
     * @param title El título a mostrar en el borde.
     * @return El nuevo panel con título.
     */
    private static JPanel createTitledPanel(JPanel panel, String title) {
        JPanel titledPanel = new JPanel(new BorderLayout());
        titledPanel.setBorder(BorderFactory.createTitledBorder(title));
        titledPanel.add(panel, BorderLayout.CENTER);
        return titledPanel;
    }

    /**
     * Inicia un hilo que envía un "ping" al servidor cada 5 segundos.
     * Esto le permite al servidor saber que el cliente sigue conectado.
     */
    private static void startPingThread() {
        Thread pingThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    gameService.ping(playerName);
                    Thread.sleep(5000);
                } catch (RemoteException e) {
                    SwingUtilities.invokeLater(() -> handleConnectionError(e));
                    break;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        pingThread.setDaemon(true);
        pingThread.start();
    }
    
    /**
     * Maneja errores de conexión de manera centralizada.
     * @param e La excepción que ocurrió.
     */
    private static void handleConnectionError(Exception e) {
        e.printStackTrace();
        JOptionPane.showMessageDialog(frame, "Error de conexión con el servidor: " + e.getMessage(), "Error de Conexión", JOptionPane.ERROR_MESSAGE);
        System.exit(1);
    }
}
