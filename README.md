# Naval-Clash-Multiplayer-Battleship-in-Java-RMI

Naval Clash: Multiplayer Battleship in Java RMI

Un juego multijugador de Batalla Naval distribuido, desarrollado en Java utilizando RMI (Remote Method Invocation). Dos jugadores se conectan a un servidor central para colocar sus barcos, registrar jugadas y competir hasta determinar un ganador. Este proyecto demuestra principios de aplicaciones distribuidas, arquitectura cliente-servidor y comunicación remota entre procesos en Java.

🕹 Características principales

Registro y autenticación de jugadores.

Posicionamiento dinámico de barcos en el tablero.

Coordinación de partidas mediante un servidor central.

Visualización del tablero y estado del juego en tiempo real.

Registro de resultados y determinación automática del ganador.

⚙️ Componentes del sistema
Servidor

Gestiona la lógica del juego.

Crea y coordina partidas.

Mantiene el estado de los tableros y resultados.

Cliente

Permite a los jugadores registrarse.

Posicionar barcos estratégicamente.

Realizar jugadas y visualizar resultados.

🛠 Tecnologías

Java SE

Java RMI (Remote Method Invocation)

Principios de diseño de aplicaciones distribuidas

Patrón Cliente-Servidor


 Estructura

 Naval-Clash-Multiplayer-Battleship
├── docs/
├── out/
├── src/
│   ├── client/
│   │   └── ClientMain.java
│   ├── common/
│   │   ├── Board.java
│   │   ├── Cell.java
│   │   ├── GameService.java
│   │   ├── Player.java
│   │   └── Ship.java
│   └── server/
│       ├── GameServiceImpl.java
│       └── ServerMain.java
└── README.md