package edu.sustech.xiangqi.model;


public class GameSnapshot {
    private final Piece[][] pieces;
    private final boolean redTurn;
    private final int redGeneralRow;
    private final int redGeneralCol;
    private final int blackGeneralRow;
    private final int blackGeneralCol;
    private final boolean gameOver;
    private final String result;

    public GameSnapshot(
            Piece[][] source,
            boolean redTurn,
            int redGeneralRow, int redGeneralCol,
            int blackGeneralRow, int blackGeneralCol,
            boolean gameOver, String result) {

        pieces = new Piece[Board.ROWS][Board.COLS];

        for (int row = 0; row < Board.ROWS; row++) {
            for (int col = 0; col < Board.COLS; col++) {
                pieces[row][col] = source[row][col];
            }
        }

        this.redTurn = redTurn;
        this.redGeneralRow = redGeneralRow;
        this.redGeneralCol = redGeneralCol;
        this.blackGeneralRow = blackGeneralRow;
        this.blackGeneralCol = blackGeneralCol;
        this.gameOver = gameOver;
        this.result = result;
    }
    public Piece getPieceAt(int row, int col) {
        if (row < 0 || row >= Board.ROWS
                || col < 0 || col >= Board.COLS) {
            return null;
        }

        return pieces[row][col];
    }
    public boolean isRedTurn() {
        return redTurn;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public String getResult() {
        return result;
    }
    public int getRedGeneralRow() {
        return redGeneralRow;
    }

    public int getRedGeneralCol() {
        return redGeneralCol;
    }

    public int getBlackGeneralRow() {
        return blackGeneralRow;
    }

    public int getBlackGeneralCol() {
        return blackGeneralCol;
    }

}
