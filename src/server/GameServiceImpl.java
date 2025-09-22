package server;

import common.*;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class GameServiceImpl extends UnicastRemoteObject implements GameService {
    private final List<Player> players = new ArrayList<>();
    private final Map<String, Long> lastPingTimes = new ConcurrentHashMap<>();
    private static final long PING_TIMEOUT = 15000; // 15 segundos
    private static final long PING_CHECK_INTERVAL = 5000; // 5 segundos

    private int currentPlayerIndex = 0;
    private String winner = null;

    public enum GameState {
        WAITING_FOR_PLAYERS,
        PLACING_SHIPS,
        IN_PROGRESS,
        GAME_OVER
    }

    private GameState gameState = GameState.WAITING_FOR_PLAYERS;

    public GameServiceImpl() throws RemoteException {
        super();
        startConnectionMonitor();
    }

    private void startConnectionMonitor() {
        new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(PING_CHECK_INTERVAL);
                    checkPlayerConnections();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("Conexion del monitor interrumpida.");
                    break;
                }
            }
        }).start();
    }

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

    private synchronized void resetGame() {
        players.clear();
        lastPingTimes.clear();
        gameState = GameState.WAITING_FOR_PLAYERS;
        currentPlayerIndex = 0;
        winner = null;
        System.out.println("El juego fue reseteado.");
    }

    @Override
    public synchronized boolean registerPlayer(String playerName) throws RemoteException {
        if (players.size() < 2) {
            Player newPlayer = new Player(playerName, 10);
            players.add(newPlayer);
            lastPingTimes.put(playerName, System.currentTimeMillis());
            if (players.size() == 2) {
                gameState = GameState.PLACING_SHIPS;
            }
            System.out.println("Se conecto el jugador: " + playerName );
            return true;
        }
        return false;
    }

    @Override
    public void ping(String playerName) throws RemoteException {
        lastPingTimes.put(playerName, System.currentTimeMillis());
    }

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

    @Override
    public boolean placeShip(String playerName, Ship ship, int x, int y, boolean isHorizontal) throws RemoteException {
        Player player = getPlayer(playerName);
        if (player != null && gameState == GameState.PLACING_SHIPS) {
            return player.getBoard().placeShip(ship, x, y, isHorizontal);
        }
        return false;
    }

    @Override
    public boolean areAllShipsPlaced(String playerName) throws RemoteException {
        Player player = getPlayer(playerName);
        if (player == null) {
            return false;
        }
        if (players.size() == 2) {
            Player opponent = getPlayer(getOpponentName(playerName));
            if (player.getBoard().getShipCount() == 5 && opponent != null && opponent.getBoard().getShipCount() == 5) {
                gameState = GameState.IN_PROGRESS;
            }
        }
        return player.getBoard().getShipCount() == 5;
    }

    @Override
    public Cell.CellState attack(String attackerName, int x, int y) throws RemoteException {
        if (gameState != GameState.IN_PROGRESS || !players.get(currentPlayerIndex).getName().equals(attackerName)) {
            return null;
        }
        Player attacker = players.get(currentPlayerIndex);
        Player opponent = players.get((currentPlayerIndex + 1) % 2);
        if (opponent.getBoard().getCell(x, y).isHit()) {
            return opponent.getBoard().getCell(x, y).getState();
        }
        Cell.CellState result = opponent.getBoard().attack(x, y);
        if (opponent.getBoard().allShipsSunk()) {
            winner = attacker.getName();
            gameState = GameState.GAME_OVER;
        }
        currentPlayerIndex = (currentPlayerIndex + 1) % 2;
        return result;
    }

    @Override
    public Board getPlayerBoard(String playerName) throws RemoteException {
        Player player = getPlayer(playerName);
        if (player != null) {
            return player.getBoard();
        }
        return null;
    }

    @Override
    public String getCurrentTurnPlayer() throws RemoteException {
        if (gameState == GameState.IN_PROGRESS) {
            return players.get(currentPlayerIndex).getName();
        }
        return null;
    }

    @Override
    public String getWinner() throws RemoteException {
        return winner;
    }

    @Override
    public boolean isGameOver() throws RemoteException {
        return gameState == GameState.GAME_OVER;
    }

    @Override
    public String getGameState() throws RemoteException {
        return gameState.name();
    }

    private Player getPlayer(String playerName) {
        for (Player player : players) {
            if (player.getName().equals(playerName)) {
                return player;
            }
        }
        return null;
    }
}