/*
Author: Dinesh Sinnathamby
Date: December 6th, 2026
Description: Launches the Swing Tic-Tac-Toe game by connecting the model, view, and controller.
*/

import javax.swing.SwingUtilities;

public class TicTacToeGame {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TicTacToeModel model = new TicTacToeModel();
            TicTacToeView view = new TicTacToeView();
            new TicTacToeController(model, view);
            view.show();
        });
    }
}
