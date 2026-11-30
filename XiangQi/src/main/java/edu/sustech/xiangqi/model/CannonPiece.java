package edu.sustech.xiangqi.model;

public class CannonPiece extends Piece {
    public CannonPiece(boolean isRed) {
        super(isRed ? "炮" : "砲", isRed);
    }

    @Override
    public boolean canMove(
            Board board,
            int fromRow, int fromCol,
            int toRow, int toCol
    )
    {
        int rowDiff = toRow - fromRow;
        int colDiff = toCol - fromCol;
        if(colDiff!=0&&rowDiff!=0){
            return false;
        }
        if(board.getPieceAt(toRow,toCol) == null) {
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
        } else {
            boolean cmove = false;
            if (rowDiff == 0) {
                int step = (colDiff > 0) ? 1 : -1;
                for (int c = fromCol + step; c != toCol; c += step) {
                    if (board.getPieceAt(fromRow, c) != null) {
                        cmove = true;
                    }
                }
            }
            else {
                int step = (rowDiff > 0) ? 1 : -1;
                for (int r = fromRow + step; r != toRow; r += step) {
                    if (board.getPieceAt(r, fromCol) != null) {
                        cmove = true;
                    }
                }
            }
            return cmove;
        }
        return true;
    }
}
