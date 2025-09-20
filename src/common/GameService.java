package common;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface GameService extends Remote {
    String registerPlayer(String name) throws RemoteException;
    boolean placeShips(String player, List<int[]> ships) throws RemoteException;
    String attack(String player, int x, int y) throws RemoteException;
    char[][] getBoard(String player) throws RemoteException;
    String checkWinner() throws RemoteException;
}
