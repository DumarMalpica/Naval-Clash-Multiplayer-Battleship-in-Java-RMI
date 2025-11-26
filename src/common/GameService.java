package common;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Interfaz remota para el servicio del juego de Batalla Naval.
 * Define los métodos que un cliente puede invocar en el servidor.
 * Extiende Remote para ser utilizada con RMI (Remote Method Invocation).
 */
public interface GameService extends Remote {

    /**
     * Registra a un nuevo jugador en el juego.
     * @param playerName El nombre del jugador a registrar.
     * @return true si el registro fue exitoso, false si el juego ya está lleno.
     * @throws RemoteException Si ocurre un error de comunicación.
     */
    boolean registerPlayer(String playerName) throws RemoteException;

    /**
     * Obtiene el nombre del oponente de un jugador.
     * @param playerName El nombre del jugador cuyo oponente se quiere conocer.
     * @return El nombre del oponente, o null si aún no hay un oponente.
     * @throws RemoteException Si ocurre un error de comunicación.
     */
    String getOpponentName(String playerName) throws RemoteException;

    /**
     * Coloca un barco en el tablero de un jugador.
     * @param playerName El nombre del jugador que coloca el barco.
     * @param ship El barco a colocar.
     * @param x Coordenada X para la posición del barco.
     * @param y Coordenada Y para la posición del barco.
     * @param isHorizontal true si el barco es horizontal, false si es vertical.
     * @return true si el barco se colocó con éxito, false en caso contrario.
     * @throws RemoteException Si ocurre un error de comunicación.
     */
    boolean placeShip(String playerName, Ship ship, int x, int y, boolean isHorizontal) throws RemoteException;

    /**
     * Verifica si un jugador ya ha colocado todos sus barcos.
     * @param playerName El nombre del jugador a verificar.
     * @return true si todos los barcos han sido colocados, false en caso contrario.
     * @throws RemoteException Si ocurre un error de comunicación.
     */
    boolean areAllShipsPlaced(String playerName) throws RemoteException;

    /**
     * Realiza un ataque de un jugador al tablero del oponente.
     * @param attackerName El nombre del jugador que realiza el ataque.
     * @param x Coordenada X del ataque.
     * @param y Coordenada Y del ataque.
     * @return El estado de la celda atacada (HIT, MISS).
     * @throws RemoteException Si ocurre un error de comunicación.
     */
    Cell.CellState attack(String attackerName, int x, int y) throws RemoteException;

    /**
     * Obtiene el estado completo del tablero de un jugador.
     * @param playerName El nombre del jugador cuyo tablero se solicita.
     * @return El objeto Board del jugador.
     * @throws RemoteException Si ocurre un error de comunicación.
     */
    Board getPlayerBoard(String playerName) throws RemoteException;

    /**
     * Obtiene el nombre del jugador que tiene el turno actual.
     * @return El nombre del jugador con el turno.
     * @throws RemoteException Si ocurre un error de comunicación.
     */
    String getCurrentTurnPlayer() throws RemoteException;

    /**
     * Obtiene el estado actual del juego (ej. "Esperando jugadores", "En curso", "Terminado").
     * @return Una cadena que describe el estado del juego.
     * @throws RemoteException Si ocurre un error de comunicación.
     */
    String getGameState() throws RemoteException;

    /**
     * Obtiene el nombre del ganador del juego.
     * @return El nombre del jugador ganador, o null si el juego no ha terminado.
     * @throws RemoteException Si ocurre un error de comunicación.
     */
    String getWinner() throws RemoteException;

    /**
     * Verifica si el juego ha terminado.
     * @return true si el juego ha terminado, false en caso contrario.
     * @throws RemoteException Si ocurre un error de comunicación.
     */
    boolean isGameOver() throws RemoteException;

    /**
     * Método simple para que un cliente verifique que la conexión con el servidor está activa.
     * @param playerName El nombre del jugador que hace ping.
     * @throws RemoteException Si ocurre un error de comunicación.
     */
    void ping(String playerName) throws RemoteException;
}