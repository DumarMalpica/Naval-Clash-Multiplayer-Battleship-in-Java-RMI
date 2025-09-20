package client;

import common.GameService;
import javax.swing.*;
import java.awt.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class ClientMain {
    private static GameService game;
    private static String playerName;

    public static void main(String[] args) {
        try {
            Registry registry = LocateRegistry.getRegistry("localhost", 1099);
            game = (GameService) registry.lookup("Battleship");

            playerName = JOptionPane.showInputDialog("Ingrese su nombre:");
            System.out.println(game.registerPlayer(playerName));

            JFrame frame = new JFrame("Batalla Naval - " + playerName);
            frame.setLayout(new GridLayout(10, 10));
            JButton[][] buttons = new JButton[10][10];

            for (int i = 0; i < 10; i++) {
                for (int j = 0; j < 10; j++) {
                    buttons[i][j] = new JButton();
                    int x = i, y = j;
                    buttons[i][j].addActionListener(e -> {
                        try {
                            String result = game.attack(playerName, x, y);
                            buttons[x][y].setText(result.equals("¡Impacto!") ? "X" : "O");
                            JOptionPane.showMessageDialog(frame, result);
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    });
                    frame.add(buttons[i][j]);
                }
            }

            frame.setSize(600, 600);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setVisible(true);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
