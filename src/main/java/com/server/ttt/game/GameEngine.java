
package com.server.ttt.game;

public class GameEngine {

    private final GameBoard board;

    private int currentPlayer = GameBoard.CIRCLE;
    private int winner = GameBoard.EMPTY;
    private boolean gameOver = false;

    public GameEngine(GameBoard board) {
        this.board = board;
    }

    public boolean play(int row, int col) {

        if (gameOver) {
            return false;
        }

        if (!board.placePiece(row, col, currentPlayer)) {
            return false;
        }

        checkWinner();

        if (!gameOver) {
            if (board.isFull()) {
                gameOver = true;
            } else {
                switchPlayer();
            }
        }

        return true;
    }

    private void switchPlayer() {
        currentPlayer = currentPlayer == GameBoard.CIRCLE
            ? GameBoard.X
            : GameBoard.CIRCLE;
    }

    private void checkWinner() {

        // Verifica linhas e colunas.
        for (int i = 0; i < GameBoard.SIZE; i++) {

            if (board.getCell(i, 0) != GameBoard.EMPTY &&
                board.getCell(i, 0) == board.getCell(i, 1) &&
                board.getCell(i, 1) == board.getCell(i, 2)) {

                winner = board.getCell(i, 0);
                gameOver = true;
                return;
            }

            if (board.getCell(0, i) != GameBoard.EMPTY &&
                board.getCell(0, i) == board.getCell(1, i) &&
                board.getCell(1, i) == board.getCell(2, i)) {

                winner = board.getCell(0, i);
                gameOver = true;
                return;
            }
        }

        // Diagonal principal.
        if (board.getCell(0, 0) != GameBoard.EMPTY &&
            board.getCell(0, 0) == board.getCell(1, 1) &&
            board.getCell(1, 1) == board.getCell(2, 2)) {

            winner = board.getCell(0, 0);
            gameOver = true;
            return;
        }

        // Diagonal secundária.
        if (board.getCell(0, 2) != GameBoard.EMPTY &&
            board.getCell(0, 2) == board.getCell(1, 1) &&
            board.getCell(1, 1) == board.getCell(2, 0)) {

            winner = board.getCell(0, 2);
            gameOver = true;
        }
    }

    public void restart() {
        board.reset();

        currentPlayer = GameBoard.CIRCLE;
        winner = GameBoard.EMPTY;
        gameOver = false;
    }

    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public int getWinner() {
        return winner;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public boolean isDraw() {
        return gameOver && winner == GameBoard.EMPTY;
    }

    public GameBoard getBoard() {
        return board;
    }
}
