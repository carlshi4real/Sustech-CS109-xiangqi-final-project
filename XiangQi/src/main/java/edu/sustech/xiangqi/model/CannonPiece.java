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
        //不能斜着走
        if(colDiff!=0&&rowDiff!=0){
            return false;
        }
        if(board.getPieceAt(toRow,toCol) == null) {         //在移动
            if (rowDiff == 0) {     //横向普通移动
                int step = (colDiff > 0) ? 1 : -1;
                for (int c = fromCol + step; c != toCol; c += step) { //遍历，中间不能有其他棋子
                    if (board.getPieceAt(fromRow, c) != null) {
                        return false;
                    }
                }
            }
            else {              //横向
                int step = (rowDiff > 0) ? 1 : -1;
                for (int r = fromRow + step; r != toRow; r += step) {
                    if (board.getPieceAt(r, fromCol) != null) {
                        return false;
                    }
                }
            }
        } else { // 架炮，吃子
            int count = 0; // 起点与终点之间的棋子数量

            if (rowDiff == 0) { // 横向
                int step = (colDiff > 0) ? 1 : -1;

                for (int c = fromCol + step; c != toCol; c += step) {
                    if (board.getPieceAt(fromRow, c) != null) {
                        count++;
                    }
                }
            } else { // 竖向
                int step = (rowDiff > 0) ? 1 : -1;

                for (int r = fromRow + step; r != toRow; r += step) {
                    if (board.getPieceAt(r, fromCol) != null) {
                        count++;
                    }
                }
            }

            return count == 1;      // 恰好一个炮架才能吃子
        }
        return true;
    }
}
