package server;

import common.*;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.List;

public class GameServiceImpl extends UnicastRemoteObject implements GameService {
    private final List<Player> players = new ArrayList<>();
    private int currentPlayerIndex = 0;
    private String winner = null;

    private enum GameState {
        WAITING_FOR_PLAYERS,
        PLACING_SHIPS,
        IN_PROGRESS,
        GAME_OVER
    }

    private GameState gameState = GameState.WAITING_FOR_PLAYERS;

    public GameServiceImpl() throws RemoteException {
        super();
    }

    @Override
    public synchronized boolean registerPlayer(String playerName) throws RemoteException {
        if (players.size() < 2) {
            Player newPlayer = new Player(playerName, 10); // 10x10 board
            players.add(newPlayer);
            if (players.size() == 2) {
                gameState = GameState.PLACING_SHIPS;
            }
            return true;
        }
        return false;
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
        // For simplicity, we'll assume ships are placed if there's at least one.
        // A more robust implementation would check for a specific number of ships.
        Player player = getPlayer(playerName);
        if (player != null) {
            // A real implementation would check if the player has placed all their ships.
            // For now, we'll transition to IN_PROGRESS when both players have placed at least one ship.
            if (players.size() == 2 && getPlayer(getOpponentName(playerName)).getBoard().allShipsSunk() == false) {
                 gameState = GameState.IN_PROGRESS;
                 return true;
            }
        }
        return false;
    }

    @Override
    public Cell.CellState attack(String attackerName, int x, int y) throws RemoteException {
        if (gameState != GameState.IN_PROGRESS || !players.get(currentPlayerIndex).getName().equals(attackerName)) {
            // Not the player's turn or game not in progress
            return null;
        }

        Player attacker = players.get(currentPlayerIndex);
        Player opponent = players.get((currentPlayerIndex + 1) % 2);

        Cell.CellState result = opponent.getBoard().attack(x, y);

        if (opponent.getBoard().allShipsSunk()) {
            winner = attacker.getName();
            gameState = GameState.GAME_OVER;
        }

        // Switch turns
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

    private Player getPlayer(String playerName) {
        for (Player player : players) {
            if (player.getName().equals(playerName)) {
                return player;
            }
        }
        return null;
    }
}