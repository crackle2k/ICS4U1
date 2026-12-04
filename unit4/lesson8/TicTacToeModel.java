/*
Author: Dinesh Sinnathamby
Date: December 4th, 2026
Description: Stores the Tic-Tac-Toe board, validates moves, and checks for wins.
*/

public class TicTacToeModel {
    private final int[][] grid;
    private int currentPlayer;
    private int movesPlayed;

    public TicTacToeModel() {
        grid = new int[3][3];
        currentPlayer = 1;
    }

    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public boolean place(int row, int column) {
        if (row < 0 || row >= grid.length || column < 0 || column >= grid.length || grid[row][column] != 0 || hasWon()) {
            return false;
        }

        grid[row][column] = currentPlayer;
        movesPlayed++;
        currentPlayer = currentPlayer % 2 + 1;
        return true;
    }

    public boolean hasWon() {
        for (int index = 0; index < grid.length; index++) {
            if (matches(grid[index][0], grid[index][1], grid[index][2])
                    || matches(grid[0][index], grid[1][index], grid[2][index])) {
                return true;
            }
        }

        return matches(grid[0][0], grid[1][1], grid[2][2]) || matches(grid[0][2], grid[1][1], grid[2][0]);
    }

    private boolean matches(int first, int second, int third) {
        return first != 0 && first == second && first == third;
    }

    public boolean isFull() {
        return movesPlayed == grid.length * grid.length;
    }

    @Override
    public String toString() {
        StringBuilder board = new StringBuilder("  0 1 2\n");
        for (int row = 0; row < grid.length; row++) {
            board.append(row);
            for (int cell : grid[row]) {
                board.append(' ').append(".XO".charAt(cell));
            }
            board.append('\n');
        }
        return board.toString();
    }
}
