package common;

import java.io.Serializable;

/**
 * Representa un barco en el juego.
 * Implementa Serializable para que sus instancias puedan ser enviadas a través de la red.
 */
public class Ship implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int size;
    private int hits;

    /**
     * Constructor para un barco.
     * @param size El tamaño del barco (número de celdas que ocupa).
     */
    public Ship(int size) {
        this.size = size;
        this.hits = 0;
    }

    /**
     * Registra un impacto en el barco.
     * Incrementa el contador de golpes recibidos.
     */
    public void hit() {
        if (hits < size) {
            hits++;
        }
    }

    /**
     * Comprueba si el barco ha sido hundido.
     * @return true si el número de impactos es igual o mayor que su tamaño, false en caso contrario.
     */
    public boolean isSunk() {
        return hits >= size;
    }

    /**
     * Obtiene el tamaño del barco.
     * @return El tamaño del barco.
     */
    public int getSize() {
        return size;
    }
}