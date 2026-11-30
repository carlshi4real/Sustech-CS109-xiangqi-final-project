package edu.sustech.xiangqi.model;

public class SoldierPiece extends Piece {
    public SoldierPiece() {
        this(true);
    }

    public SoldierPiece(boolean isRed) {
        super(isRed ? "兵" : "卒", isRed);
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

        if ((isRed() && fromRow >= 5) || (!isRed() && fromRow <= 4)) {      //没过河
            if (rowDiff !=-direct||colDiff!=0) {
                return false;
            }
        }else{           //过河了

            if (rowDiff == -direct && colDiff == 0) {// 向前一步，允许
                }
                else if (rowDiff == 0 && Math.abs(colDiff) == 1) {//左右一步，允许
                }
                else {
                return false;
            }
        }

        return true;
    }
}
