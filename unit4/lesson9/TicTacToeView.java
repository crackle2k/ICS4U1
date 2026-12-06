/*
Author: Dinesh Sinnathamby
Date: December 6th, 2026
Description: Displays the Tic-Tac-Toe board and game status in a Swing window.
*/

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseListener;

public class TicTacToeView {
    private final JFrame window;
    private final SquareLabel[][] squares;
    private final JLabel status;

    public TicTacToeView() {
        window = new JFrame("Tic-Tac-Toe");
        JPanel board = new JPanel(new GridLayout(3, 3));
        squares = new SquareLabel[3][3];

        for (int row = 0; row < squares.length; row++) {
            for (int column = 0; column < squares[row].length; column++) {
                SquareLabel square = new SquareLabel(row, column);
                square.setFont(new Font("SansSerif", Font.BOLD, 48));
                square.setBorder(BorderFactory.createLineBorder(Color.GRAY));
                squares[row][column] = square;
                board.add(square);
            }
        }

        status = new JLabel("", SwingConstants.CENTER);
        status.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        window.add(board, BorderLayout.CENTER);
        window.add(status, BorderLayout.SOUTH);
        window.setSize(360, 390);
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setLocationRelativeTo(null);
    }

    public void addListener(MouseListener listener) {
        for (SquareLabel[] row : squares) {
            for (SquareLabel square : row) {
                square.addMouseListener(listener);
            }
        }
    }

    public void setMark(int row, int column, String mark) {
        squares[row][column].setText(mark);
    }

    public void setStatus(String message) {
        status.setText(message);
    }

    public void show() {
        window.setVisible(true);
    }
}
