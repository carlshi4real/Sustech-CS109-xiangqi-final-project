package edu.sustech.xiangqi.model;

public class HorsePiece extends Piece {
    public HorsePiece(boolean isred) {
        super("马", isred);
    }

    @Override
    public boolean canMove(
            Board board,       //Board board传入棋盘，可以看到其他棋子的位置
            int fromRow, int fromCol,
            int toRow, int toCol
    )
    {
        // 检查日字移动的落点和马腿
        int rowDiff = toRow - fromRow;
        int colDiff = toCol - fromCol;
        if (!((Math.abs(rowDiff) == 2 && Math.abs(colDiff) == 1)
                || (Math.abs(rowDiff) == 1 && Math.abs(colDiff) == 2))) {
            return false;  // 不符合日字，结束本次方法调用
        }
        int rowLeg;
        int colLeg;

        if (Math.abs(rowDiff) == 2) {
            // 上下跨两行：检查上面或下面一格
            rowLeg = fromRow + rowDiff / 2;
            colLeg = fromCol;
        } else {
            // 已经确认是日字，因此这里一定是左右跨两列
            rowLeg = fromRow;
            colLeg = fromCol + colDiff / 2;
        }

        // 马腿位置为空才能走
        return board.getPieceAt(rowLeg, colLeg) == null;  // 返回判断结果：马腿为空是 true，有棋子是 false
    }
}
