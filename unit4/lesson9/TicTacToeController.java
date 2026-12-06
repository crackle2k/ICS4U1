/*
Author: Dinesh Sinnathamby
Date: December 6th, 2026
Description: Handles board clicks and updates the Tic-Tac-Toe view after each move.
*/

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class TicTacToeController extends MouseAdapter {
    private final TicTacToeModel model;
    private final TicTacToeView view;

    public TicTacToeController(TicTacToeModel model, TicTacToeView view) {
        this.model = model;
        this.view = view;
        view.addListener(this);
        view.setStatus(getCurrentMark() + "'s turn");
    }

    @Override
    public void mouseClicked(MouseEvent event) {
        SquareLabel square = (SquareLabel) event.getComponent();
        int row = square.getRow();
        int column = square.getColumn();
        String mark = getCurrentMark();

        if (!model.place(row, column)) {
            return;
        }

        view.setMark(row, column, mark);
        if (model.hasWon()) {
            view.setStatus(mark + " wins!");
        } else if (model.isFull()) {
            view.setStatus("It's a draw!");
        } else {
            view.setStatus(getCurrentMark() + "'s turn");
        }
    }

    private String getCurrentMark() {
        return model.getCurrentPlayer() == 1 ? "X" : "O";
    }
}
