package edu.sustech.xiangqi.model;

// 根据双方视角生成基本中文着法，格式：棋子名 + 起始路号 + 动作 + 目标(路号/步数)
public class recordStep {
    private final Move move;
    private final Piece piece;

    // 红方用中文数字，黑方用阿拉伯数字
    private static final String[] CN  = {"", "一", "二", "三", "四", "五", "六", "七", "八", "九"};
    private static final String[] NUM = {"", "1", "2", "3", "4", "5", "6", "7", "8", "9"};

    public recordStep(Move move, Piece piece) {
        this.move = move;
        this.piece = piece;
    }

    public Move getMove() { return move; }
    public Piece getPiece() { return piece; }

    /** 对外唯一入口：棋子名 + 着法，例如 红"炮二平五"、黑"马8进7"、"车1进1" */
    public String getRecord() {
        String horizontal = getHorizontalRecord();
        String vertical   = getVerticalRecord();
        String pname = piece.getName();
        return (pname == null ? "" : pname) + horizontal + vertical;
    }

    // 横走：X平Y
    public String getHorizontalRecord() {
        if (move.fromRow() != move.toRow()) {
            return "";
        }
        return number(fileNumber(move.fromCol())) + "平"
                + number(fileNumber(move.toCol()));
    }

    // 竖走 / 斜走：X进Y 或 X退Y
    public String getVerticalRecord() {
        if (move.fromRow() == move.toRow()) {
            return "";
        }
        boolean forward = piece.isRed()
                ? move.toRow() < move.fromRow()
                : move.toRow() > move.fromRow();
        String direction = forward ? "进" : "退";

        // 马、相、士用目标路号；直走棋子(车/炮/兵/帅)用移动步数
        int target;
        if (piece instanceof HorsePiece || piece instanceof ElephantPiece
                || piece instanceof AdvisorPiece) {
            target = fileNumber(move.toCol());
        } else {
            target = Math.abs(move.toRow() - move.fromRow());
        }
        return number(fileNumber(move.fromCol())) + direction + number(target);
    }

    // 路号：红方从右往左数(9-col)，黑方从左往右数(col+1)
    private int fileNumber(int col) {
        int f = piece.isRed() ? 9 - col : col + 1;
        if (f < 1) f = 1;
        if (f > 9) f = 9;
        return f;
    }

    // 数字转中文(红) / 阿拉伯(黑)
    private String number(int value) {
        if (value < 1) value = 1;
        if (value > 9) value = 9;
        return piece.isRed() ? CN[value] : NUM[value];
    }
}