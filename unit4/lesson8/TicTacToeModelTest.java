/*
Author: Dinesh Sinnathamby
Date: December 4th, 2026
Description: Demonstrates the Tic-Tac-Toe model with a two-player console game.
*/

import java.util.Scanner;

public class TicTacToeModelTest {
    public static void main(String[] args) {
        TicTacToeModel game = new TicTacToeModel();

        try (Scanner input = new Scanner(System.in)) {
            while (true) {
                System.out.print(game);
                String mark = game.getCurrentPlayer() == 1 ? "X" : "O";
                System.out.println(mark + ", enter a row and column (0-2):");

                if (!input.hasNextLine()) {
                    return;
                }
                String[] coordinates = input.nextLine().trim().split("\\s+");
                if (coordinates.length != 2) {
                    System.out.println("Enter two integers, such as 0 2.");
                    continue;
                }

                try {
                    int row = Integer.parseInt(coordinates[0]);
                    int column = Integer.parseInt(coordinates[1]);
                    if (!game.place(row, column)) {
                        System.out.println("Choose an empty square within the board.");
                        continue;
                    }
                } catch (NumberFormatException exception) {
                    System.out.println("Enter two integers, such as 0 2.");
                    continue;
                }

                if (game.hasWon()) {
                    System.out.print(game);
                    System.out.println(mark + " wins!");
                    return;
                }
                if (game.isFull()) {
                    System.out.print(game);
                    System.out.println("It's a draw!");
                    return;
                }
            }
        }
    }
}
