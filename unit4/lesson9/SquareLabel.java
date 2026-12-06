/*
Author: Dinesh Sinnathamby
Date: December 6th, 2026
Description: Stores the row and column of a Tic-Tac-Toe square.
*/

import javax.swing.JLabel;
import javax.swing.SwingConstants;

public class SquareLabel extends JLabel {
    private final int row;
    private final int column;

    public SquareLabel(int row, int column) {
        super("", SwingConstants.CENTER);
        this.row = row;
        this.column = column;
    }

    public int getRow() {
        return row;
    }

    public int getColumn() {
        return column;
    }
}
