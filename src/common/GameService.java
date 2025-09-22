package common;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface GameService extends Remote {
    // Player management
    boolean registerPlayer(String playerName) throws RemoteException;
    String getOpponentName(String playerName) throws RemoteException;

    // Game setup
    boolean placeShip(String playerName, Ship ship, int x, int y, boolean isHorizontal) throws RemoteException;
    boolean areAllShipsPlaced(String playerName) throws RemoteException;


    // Game play
    Cell.CellState attack(String attackerName, int x, int y) throws RemoteException;
    Board getPlayerBoard(String playerName) throws RemoteException;
    String getCurrentTurnPlayer() throws RemoteException;


    // Game state
    String getGameState() throws RemoteException;
    String getWinner() throws RemoteException;
    boolean isGameOver() throws RemoteException;
    void ping(String playerName) throws RemoteException;
}
