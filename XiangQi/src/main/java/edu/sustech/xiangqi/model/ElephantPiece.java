package edu.sustech.xiangqi.model;

public class ElephantPiece extends Piece {
    public ElephantPiece(boolean isRed) {
        super(isRed ? "相" : "象", isRed);
    }
    @Override
    public boolean canMove(Board board,
                           int fromRow, int fromCol,
                           int toRow, int toCol) {
        int rowDiff = toRow - fromRow;
        int colDiff = toCol - fromCol;

        //象走田字
        if (Math.abs(rowDiff) != 2 || Math.abs(colDiff) != 2) {
            return false;
        }
        //象不能过河
        if (isRed()) {
            if (toRow < 5) {
                return false;
            }
        } else {
            if (toRow > 4) {
                return false;
            }
        }
        int eyeRow = fromRow + rowDiff / 2;
        int eyeCol = fromCol + colDiff / 2;
        //对角线中间位置不能有棋子

        return board.getPieceAt(eyeRow, eyeCol) == null;
    }
}


