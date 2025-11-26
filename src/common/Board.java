package common;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Representa el tablero de juego.
 * Contiene una cuadrícula de celdas y una lista de los barcos colocados.
 */
public class Board implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int size;
    private final Cell[][] grid;
    private final List<Ship> ships;

    /**
     * Constructor para el tablero.
     * @param size El tamaño del tablero (será de size x size).
     */
    public Board(int size) {
        this.size = size;
        this.grid = new Cell[size][size];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                grid[i][j] = new Cell();
            }
        }
        this.ships = new ArrayList<>();
    }

    /**
     * Coloca un barco en el tablero en una posición y orientación específicas.
     * @param ship El barco a colocar.
     * @param x La coordenada X inicial.
     * @param y La coordenada Y inicial.
     * @param isHorizontal true si el barco se coloca horizontalmente, false si es vertical.
     * @return true si el barco se pudo colocar, false si la posición no es válida.
     */
    public boolean placeShip(Ship ship, int x, int y, boolean isHorizontal) {
        if (!canPlaceShip(ship, x, y, isHorizontal)) {
            return false;
        }

        for (int i = 0; i < ship.getSize(); i++) {
            if (isHorizontal) {
                grid[x + i][y].setShip(ship);
            } else {
                grid[x][y + i].setShip(ship);
            }
        }
        ships.add(ship);
        return true;
    }

    /**
     * Verifica si un barco puede ser colocado en una posición y orientación dadas.
     * Comprueba que no se salga del tablero y que no se superponga con otros barcos.
     * @param ship El barco a verificar.
     * @param x La coordenada X inicial.
     * @param y La coordenada Y inicial.
     * @param isHorizontal true si la orientación es horizontal, false si es vertical.
     * @return true si el barco puede ser colocado, false en caso contrario.
     */
    private boolean canPlaceShip(Ship ship, int x, int y, boolean isHorizontal) {
        if (isHorizontal) {
            if (x + ship.getSize() > size) {
                return false;
            }
            for (int i = 0; i < ship.getSize(); i++) {
                if (grid[x + i][y].hasShip()) {
                    return false;
                }
            }
        } else {
            if (y + ship.getSize() > size) {
                return false;
            }
            for (int i = 0; i < ship.getSize(); i++) {
                if (grid[x][y + i].hasShip()) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Registra un ataque en una coordenada específica del tablero.
     * @param x La coordenada X del ataque.
     * @param y La coordenada Y del ataque.
     * @return El estado de la celda después del ataque (HIT, MISS, etc.).
     */
    public Cell.CellState attack(int x, int y) {
        Cell cell = grid[x][y];
        if (cell.isHit()) {
            return cell.getState(); // Ya fue atacada
        }

        cell.attack();
        return cell.getState();
    }

    /**
     * Comprueba si todos los barcos en el tablero han sido hundidos.
     * @return true si todos los barcos están hundidos, false en caso contrario.
     */
    public boolean allShipsSunk() {
        for (Ship ship : ships) {
            if (!ship.isSunk()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Obtiene el tamaño del tablero.
     * @return El tamaño del tablero.
     */
    public int getSize() {
        return size;
    }

    /**
     * Obtiene la celda en una coordenada específica.
     * @param x La coordenada X.
     * @param y La coordenada Y.
     * @return La celda en la posición (x, y).
     */
    public Cell getCell(int x, int y) {
        return grid[x][y];
    }

    /**
     * Obtiene el número de barcos colocados en el tablero.
     * @return El número total de barcos.
     */
    public int getShipCount() {
        return ships.size();
    }
}