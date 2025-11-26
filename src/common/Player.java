package common;

import java.io.Serializable;

/**
 * Representa a un jugador en el juego.
 * Cada jugador tiene un nombre y un tablero asociado.
 */
public class Player implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String name;
    private final Board board;

    /**
     * Constructor para un jugador.
     * @param name El nombre del jugador.
     * @param boardSize El tamaño del tablero que se creará para este jugador.
     */
    public Player(String name, int boardSize) {
        this.name = name;
        this.board = new Board(boardSize);
    }

    /**
     * Obtiene el nombre del jugador.
     * @return El nombre del jugador.
     */
    public String getName() {
        return name;
    }

    /**
     * Obtiene el tablero del jugador.
     * @return La instancia del tablero asociada a este jugador.
     */
    public Board getBoard() {
        return board;
    }
}