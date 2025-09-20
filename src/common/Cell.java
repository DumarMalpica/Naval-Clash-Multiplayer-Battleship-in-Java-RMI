package common;

import java.io.Serializable;

public class Cell implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum CellState {
        EMPTY,
        SHIP,
        HIT,
        MISS
    }

    private CellState state;
    private Ship ship;

    public Cell() {
        this.state = CellState.EMPTY;
        this.ship = null;
    }

    public boolean hasShip() {
        return ship != null;
    }

    public void setShip(Ship ship) {
        this.ship = ship;
        this.state = CellState.SHIP;
    }

    public boolean isHit() {
        return state == CellState.HIT || state == CellState.MISS;
    }

    public void attack() {
        if (hasShip()) {
            setState(CellState.HIT);
            ship.hit();
        } else {
            setState(CellState.MISS);
        }
    }

    public CellState getState() {
        return state;
    }

    public void setState(CellState state) {
        this.state = state;
    }
}
