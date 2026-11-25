package edu.sustech.xiangqi.model;

// 红帅

public class GeneralPiece extends Piece {
    public GeneralPiece() {
        this(true);
    }

    public GeneralPiece(boolean isRed) {
        super(isRed ? "帅" : "将", isRed);        //调用父类的constructor；三元运算符
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        // TODO：实现帅的移动规则。
        if (toCol < 3 || toCol > 5) {
            return false;
        }
        if (isRed()) {
            // 红帅的九宫：第 7～9 行
            if (toRow < 7 || toRow > 9) {
                return false;
            }
        } else {
            // 黑将的九宫：第 0～2 行
            if (toRow < 0 || toRow > 2) {
                return false;
            }
        }
        int rowDiff = Math.abs(toRow - fromRow);
        int colDiff = Math.abs(toCol - fromCol);

        return rowDiff + colDiff == 1;
    }
}
