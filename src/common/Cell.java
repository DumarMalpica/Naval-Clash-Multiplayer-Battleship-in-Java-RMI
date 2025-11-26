package common;

import java.io.Serializable;

/**
 * Representa una única celda en el tablero de juego.
 * Implementa Serializable para que sus instancias puedan ser enviadas a través de la red.
 */
public class Cell implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * Enumera los posibles estados de una celda.
     * EMPTY: Vacía.
     * SHIP: Contiene una parte de un barco.
     * HIT: Contiene una parte de un barco que ha sido golpeada.
     * MISS: Ha sido atacada pero no había un barco.
     */
    public enum CellState {
        EMPTY,
        SHIP,
        HIT,
        MISS
    }

    private CellState state;
    private Ship ship;

    /**
     * Constructor para una celda.
     * Inicializa la celda como vacía y sin ningún barco.
     */
    public Cell() {
        this.state = CellState.EMPTY;
        this.ship = null;
    }

    /**
     * Comprueba si la celda contiene un barco.
     * @return true si hay un barco en la celda, false en caso contrario.
     */
    public boolean hasShip() {
        return ship != null;
    }

    /**
     * Asigna un barco a la celda.
     * @param ship El barco a colocar en la celda.
     */
    public void setShip(Ship ship) {
        this.ship = ship;
        this.state = CellState.SHIP;
    }

    /**
     * Comprueba si la celda ya ha sido atacada (golpeada o fallada).
     * @return true si la celda ha sido atacada, false en caso contrario.
     */
    public boolean isHit() {
        return state == CellState.HIT || state == CellState.MISS;
    }

    /**
     * Procesa un ataque en esta celda.
     * Si la celda tiene un barco, cambia el estado a HIT y notifica al barco.
     * Si no, cambia el estado a MISS.
     */
    public void attack() {
        if (hasShip()) {
            setState(CellState.HIT);
            ship.hit();
        } else {
            setState(CellState.MISS);
        }
    }

    /**
     * Obtiene el estado actual de la celda.
     * @return El estado de la celda (EMPTY, SHIP, HIT, o MISS).
     */
    public CellState getState() {
        return state;
    }

    /**
     * Establece el estado de la celda.
     * @param state El nuevo estado para la celda.
     */
    public void setState(CellState state) {
        this.state = state;
    }
}