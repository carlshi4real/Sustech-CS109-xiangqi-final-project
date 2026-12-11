package edu.sustech.xiangqi.model;

// AI-assisted：根据双方视角生成基本中文着法
public class recordStep {
    private final Move move;
    private final Piece piece;
    private static final String[] CHINESE_NUM =
            {"", "一", "二", "三", "四", "五", "六", "七", "八", "九"};

    public recordStep(Move move, Piece piece) {
        this.move = move;
        this.piece = piece;
    }

    private int fileNumber(int col) {
        return piece.isRed() ? 9 - col : col + 1;
    }

    private String number(int value) {
        return piece.isRed() ? CHINESE_NUM[value] : Integer.toString(value);
    }

    public String getHorizontalRecord() {
        if (move.fromRow() != move.toRow()) {
            return "";
        }
        return number(fileNumber(move.fromCol())) + "平"
                + number(fileNumber(move.toCol()));
    }

    public String getVerticalRecord() {
        if (move.fromRow() == move.toRow()) {
            return "";
        }
        boolean forward = piece.isRed()
                ? move.toRow() < move.fromRow()
                : move.toRow() > move.fromRow();
        String direction = forward ? "进" : "退";
        // 马、相、士用目标路号；直走棋子用移动步数。
        int target;
        if (piece instanceof HorsePiece || piece instanceof ElephantPiece
                || piece instanceof AdvisorPiece) {
            target = fileNumber(move.toCol());
        } else {
            target = Math.abs(move.toRow() - move.fromRow());
        }
        return number(fileNumber(move.fromCol())) + direction + number(target);
    }

    public String getRecord() {
        return piece.getName() + getHorizontalRecord() + getVerticalRecord();
    }
}
