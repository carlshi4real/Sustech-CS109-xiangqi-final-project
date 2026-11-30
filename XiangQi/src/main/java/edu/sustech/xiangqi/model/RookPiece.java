package edu.sustech.xiangqi.model;

public class RookPiece extends Piece{
    public RookPiece() {
        this(true);
    }

    public RookPiece(boolean isRed) {
        super(isRed ? "车" : "車", isRed);
    }
    public boolean canMove(
            Board board,
            int fromRow,
            int fromCol,
            int toRow,
            int toCol
    )
    {
        int rowDiff = toRow - fromRow;
        int colDiff = toCol - fromCol;
        if (rowDiff != 0 && colDiff != 0) {         //不能斜着走
            return false;
        }
        if (rowDiff == 0) {
            int step = (colDiff > 0) ? 1 : -1;
            for (int c = fromCol + step; c != toCol; c += step) {
                if (board.getPieceAt(fromRow, c) != null) {
                    return false;
                }
            }
        }
        else {
            int step = (rowDiff > 0) ? 1 : -1;
            for (int r = fromRow + step; r != toRow; r += step) {
                if (board.getPieceAt(r, fromCol) != null) {
                    return false;
                }
            }
        }

        return true;
    }
}
