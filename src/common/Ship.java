package common;

import java.io.Serializable;

public class Ship implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int size;
    private int hits;

    public Ship(int size) {
        this.size = size;
        this.hits = 0;
    }

    public void hit() {
        if (hits < size) {
            hits++;
        }
    }

    public boolean isSunk() {
        return hits >= size;
    }

    public int getSize() {
        return size;
    }
}
