package demo;

import model.Game;
import ui.GameFrame;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Game game = new Game();
            GameFrame frame = new GameFrame(game);
            frame.setVisible(true);
        });
    }
}