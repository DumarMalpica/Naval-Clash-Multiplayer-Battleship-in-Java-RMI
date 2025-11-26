package server;

import common.*;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Implementación del servicio de juego (GameService).
 * Esta clase se ejecuta en el servidor y contiene toda la lógica principal del
 * juego.
 * Gestiona el estado del juego, los jugadores, los turnos y las conexiones.
 */
public class GameServiceImpl extends UnicastRemoteObject implements GameService {
    private final List<Player> players = new ArrayList<>();
    private final Map<String, Long> lastPingTimes = new ConcurrentHashMap<>();
    private static final long PING_TIMEOUT = 15000; // 15 segundos
    private static final long PING_CHECK_INTERVAL = 5000; // 5 segundos

    private int currentPlayerIndex = 0;
    private String winner = null;

    /**
     * Enumera los posibles estados de la partida.
     */
    public enum GameState {
        WAITING_FOR_PLAYERS, // Esperando a que se conecten 2 jugadores
        PLACING_SHIPS, // Jugadores colocando sus barcos
        IN_PROGRESS, // Partida en curso
        GAME_OVER // Partida terminada
    }

    private GameState gameState = GameState.WAITING_FOR_PLAYERS;

    /**
     * Constructor del servicio de juego.
     * Llama al constructor de UnicastRemoteObject para exportar el objeto y que
     * acepte llamadas remotas.
     * Inicia el monitor de conexión de jugadores.
     * 
     * @throws RemoteException si la exportación del objeto falla.
     */
    public GameServiceImpl() throws RemoteException {
        // Usar un puerto fijo para el objeto exportado si está definido en la variable
        // de entorno
        // Esto es crucial para que funcione en Docker/AWS con firewall
        super(getPortFromEnv());
        startConnectionMonitor();
    }

    private static int getPortFromEnv() {
        String portEnv = System.getenv("RMI_OBJECT_PORT");
        return (portEnv != null) ? Integer.parseInt(portEnv) : 0; // 0 = puerto aleatorio (default)
    }

    /**
     * Inicia un hilo en segundo plano para monitorear la conexión de los jugadores.
     */
    private void startConnectionMonitor() {
        new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(PING_CHECK_INTERVAL);
                    checkPlayerConnections();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("Conexión del monitor interrumpida.");
                    break;
                }
            }
        }).start();
    }

    /**
     * Comprueba si los jugadores han enviado una señal (ping) recientemente.
     * Si un jugador no ha hecho ping dentro del PING_TIMEOUT, se considera
     * desconectado.
     */
    private void checkPlayerConnections() {
        if (players.isEmpty()) {
            return; // No hay jugadores que comprobar
        }

        long currentTime = System.currentTimeMillis();
        List<Player> disconnectedPlayers = new ArrayList<>();

        synchronized (this) {
            if (players.isEmpty()) {
                return;
            }

            for (Player player : players) {
                Long lastPing = lastPingTimes.get(player.getName());
                if (lastPing == null || (currentTime - lastPing) > PING_TIMEOUT) {
                    disconnectedPlayers.add(player);
                }
            }

            if (!players.isEmpty() && disconnectedPlayers.size() == players.size()) {
                System.out.println("Los jugadores se desconectaron. Reiniciando el juego.");
                resetGame();
            }
        }
    }

    /**
     * Reinicia el estado del juego a sus valores iniciales.
     * Limpia la lista de jugadores, los tiempos de ping y restablece el estado del
     * juego.
     */
    private synchronized void resetGame() {
        players.clear();
        lastPingTimes.clear();
        gameState = GameState.WAITING_FOR_PLAYERS;
        currentPlayerIndex = 0;
        winner = null;
        System.out.println("El juego fue reseteado.");
    }

    /**
     * {@inheritDoc}
     * Registra un jugador si hay menos de 2. Si se alcanza el número de 2
     * jugadores, cambia el estado a PLACING_SHIPS.
     */
    @Override
    public synchronized boolean registerPlayer(String playerName) throws RemoteException {
        if (players.size() < 2) {
            Player newPlayer = new Player(playerName, 10);
            players.add(newPlayer);
            lastPingTimes.put(playerName, System.currentTimeMillis());
            if (players.size() == 2) {
                gameState = GameState.PLACING_SHIPS;
            }
            System.out.println("Se conectó el jugador: " + playerName);
            return true;
        }
        return false;
    }

    /**
     * {@inheritDoc}
     * Actualiza la marca de tiempo del último ping de un jugador para mantenerlo
     * conectado.
     */
    @Override
    public void ping(String playerName) throws RemoteException {
        lastPingTimes.put(playerName, System.currentTimeMillis());
    }

    /**
     * {@inheritDoc}
     * Devuelve el nombre del oponente del jugador especificado.
     */
    @Override
    public String getOpponentName(String playerName) throws RemoteException {
        if (players.size() == 2) {
            if (players.get(0).getName().equals(playerName)) {
                return players.get(1).getName();
            } else {
                return players.get(0).getName();
            }
        }
        return null;
    }

    /**
     * {@inheritDoc}
     * Permite a un jugador colocar un barco en su tablero durante la fase de
     * colocación.
     */
    @Override
    public boolean placeShip(String playerName, Ship ship, int x, int y, boolean isHorizontal) throws RemoteException {
        Player player = getPlayer(playerName);
        if (player != null && gameState == GameState.PLACING_SHIPS) {
            return player.getBoard().placeShip(ship, x, y, isHorizontal);
        }
        return false;
    }

    /**
     * {@inheritDoc}
     * Comprueba si un jugador ha colocado todos sus barcos. Si ambos lo han hecho,
     * inicia la partida.
     */
    @Override
    public boolean areAllShipsPlaced(String playerName) throws RemoteException {
        Player player = getPlayer(playerName);
        if (player == null) {
            return false;
        }
        // Si ambos jugadores han colocado 5 barcos, el juego comienza.
        if (players.size() == 2) {
            Player opponent = getPlayer(getOpponentName(playerName));
            if (player.getBoard().getShipCount() == 5 && opponent != null && opponent.getBoard().getShipCount() == 5) {
                gameState = GameState.IN_PROGRESS;
            }
        }
        return player.getBoard().getShipCount() == 5;
    }

    /**
     * {@inheritDoc}
     * Procesa el ataque de un jugador. Valida el turno, ataca el tablero del
     * oponente, comprueba si hay un ganador y cambia el turno.
     */
    @Override
    public Cell.CellState attack(String attackerName, int x, int y) throws RemoteException {
        if (gameState != GameState.IN_PROGRESS || !players.get(currentPlayerIndex).getName().equals(attackerName)) {
            return null; // No es el turno del jugador o la partida no está en curso
        }
        Player attacker = players.get(currentPlayerIndex);
        Player opponent = players.get((currentPlayerIndex + 1) % 2);

        if (opponent.getBoard().getCell(x, y).isHit()) {
            return opponent.getBoard().getCell(x, y).getState(); // La celda ya fue atacada
        }

        Cell.CellState result = opponent.getBoard().attack(x, y);

        // Comprobar si el juego ha terminado
        if (opponent.getBoard().allShipsSunk()) {
            winner = attacker.getName();
            gameState = GameState.GAME_OVER;
        }

        // Cambiar turno
        currentPlayerIndex = (currentPlayerIndex + 1) % 2;
        return result;
    }

    /**
     * {@inheritDoc}
     * Devuelve el tablero de un jugador específico.
     */
    @Override
    public Board getPlayerBoard(String playerName) throws RemoteException {
        Player player = getPlayer(playerName);
        if (player != null) {
            return player.getBoard();
        }
        return null;
    }

    /**
     * {@inheritDoc}
     * Devuelve el nombre del jugador que tiene el turno actual.
     */
    @Override
    public String getCurrentTurnPlayer() throws RemoteException {
        if (gameState == GameState.IN_PROGRESS) {
            return players.get(currentPlayerIndex).getName();
        }
        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getWinner() throws RemoteException {
        return winner;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isGameOver() throws RemoteException {
        return gameState == GameState.GAME_OVER;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getGameState() throws RemoteException {
        return gameState.name();
    }

    /**
     * Método de utilidad para encontrar un objeto Player a partir de su nombre.
     * 
     * @param playerName El nombre del jugador a buscar.
     * @return El objeto Player o null si no se encuentra.
     */
    private Player getPlayer(String playerName) {
        for (Player player : players) {
            if (player.getName().equals(playerName)) {
                return player;
            }
        }
        return null;
    }
}
