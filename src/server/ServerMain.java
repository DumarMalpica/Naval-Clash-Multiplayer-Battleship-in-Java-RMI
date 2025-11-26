package server;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/**
 * Clase principal que inicia el servidor del juego.
 * Se encarga de crear y registrar el servicio RMI para que los clientes puedan
 * conectarse.
 */
public class ServerMain {
    /**
     * Punto de entrada para la aplicación del servidor.
     * 
     * @param args Argumentos de la línea de comandos (no se utilizan).
     */
    public static void main(String[] args) {
        try {
            // Obtener el puerto desde la variable de entorno PORT (requerido por Cloud Run)
            String portEnv = System.getenv("PORT");
            int port = (portEnv != null) ? Integer.parseInt(portEnv) : 1099;

            // Configurar el hostname RMI para entornos containerizados/cloud
            // Esto permite que los clientes se conecten desde fuera del contenedor
            String hostname = System.getenv("RMI_HOSTNAME");
            if (hostname != null && !hostname.isEmpty()) {
                System.setProperty("java.rmi.server.hostname", hostname);
                System.out.println("RMI hostname configurado: " + hostname);
            }

            // 1. Crear un registro RMI en el puerto especificado.
            // Este registro actúa como un directorio donde los clientes pueden buscar
            // servicios remotos.
            Registry registry = LocateRegistry.createRegistry(port);

            // 2. Crear una instancia del servicio de juego.
            GameServiceImpl game = new GameServiceImpl();

            // 3. Vincular (o volver a vincular) la instancia del servicio con un nombre en
            // el registro.
            // Los clientes usarán este nombre ("Battleship") para encontrar el servicio.
            registry.rebind("Battleship", game);

            System.out.println("Servidor RMI listo en puerto " + port + "...");
        } catch (Exception e) {
            System.err.println("Error en el servidor: " + e.toString());
            e.printStackTrace();
        }
    }
}