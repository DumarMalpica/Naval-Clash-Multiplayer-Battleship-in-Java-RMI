package common;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Board implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int size;
    private final Cell[][] grid;
    private final List<Ship> ships;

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

    public Cell.CellState attack(int x, int y) {
        Cell cell = grid[x][y];
        if (cell.isHit()) {
            return cell.getState(); // Already attacked
        }

        cell.attack();
        return cell.getState();
    }

    public boolean allShipsSunk() {
        for (Ship ship : ships) {
            if (!ship.isSunk()) {
                return false;
            }
        }
        return true;
    }

    public int getSize() {
        return size;
    }

    public Cell getCell(int x, int y) {
        return grid[x][y];
    }

    public int getShipCount() {
        return ships.size();
    }
}
