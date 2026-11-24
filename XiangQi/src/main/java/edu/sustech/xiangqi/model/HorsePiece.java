package edu.sustech.xiangqi.model;

public class HorsePiece extends Piece {
    public HorsePiece() {
        super("马", true);
    }

    @Override
    public boolean canMove(
            Board board,       //Board board传入棋盘，可以看到其他棋子的位置
            int fromRow, int fromCol,
            int toRow, int toCol
    ) {
        // 检查日字移动的落点和马腿
        // 此处省略具体实现
        return false;
    }
}
