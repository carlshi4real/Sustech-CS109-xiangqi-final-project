package edu.sustech.xiangqi.model;

public class SoldierPiece extends Piece {
    public SoldierPiece() {
        this(true);
    }

    public SoldierPiece(boolean isRed) {
        super(isRed ? "卒" : "兵", isRed);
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
        int direct = isRed() ? 1:-1;
        if(direct*(fromRow-5)>0){
            if (rowDiff!=-direct||colDiff!=0) {
                return false;
            }
        }else{

            if (rowDiff == -direct && colDiff == 0) {} else if (rowDiff == 0 && Math.abs(colDiff) == 1) {
            }else {
                return false;
            }
        }

        return true;
    }
}
