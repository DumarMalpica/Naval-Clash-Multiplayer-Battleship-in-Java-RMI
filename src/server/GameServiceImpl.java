package server;

import common.GameService;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;

public class GameServiceImpl extends UnicastRemoteObject implements GameService {
    private Map<String, char[][]> boards = new HashMap<>();
    private List<String> players = new ArrayList<>();

    public GameServiceImpl() throws RemoteException {
        super();
    }

    @Override
    public String registerPlayer(String name) throws RemoteException {
        if (players.size() >= 2) return "Partida llena";
        players.add(name);
        boards.put(name, new char[10][10]);
        return "Jugador registrado: " + name;
    }

    @Override
    public boolean placeShips(String player, List<int[]> ships) throws RemoteException {
        char[][] board = boards.get(player);
        for (int[] ship : ships) {
            int x = ship[0], y = ship[1];
            board[x][y] = 'S';
        }
        return true;
    }

    @Override
    public String attack(String player, int x, int y) throws RemoteException {
        String opponent = players.get((players.indexOf(player) + 1) % 2);
        char[][] board = boards.get(opponent);
        if (board[x][y] == 'S') {
            board[x][y] = 'X';
            return "¡Impacto!";
        } else {
            return "Agua";
        }
    }

    @Override
    public char[][] getBoard(String player) throws RemoteException {
        return boards.get(player);
    }

    @Override
    public String checkWinner() throws RemoteException {
        for (String player : players) {
            boolean hasShips = false;
            for (char[] row : boards.get(player)) {
                for (char cell : row) {
                    if (cell == 'S') hasShips = true;
                }
            }
            if (!hasShips) return "Ganador: " + players.get((players.indexOf(player) + 1) % 2);
        }
        return "En juego";
    }
}
