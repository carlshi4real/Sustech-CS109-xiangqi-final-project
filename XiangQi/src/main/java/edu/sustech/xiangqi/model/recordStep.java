package edu.sustech.xiangqi.model;

public class recordStep {
    private final Move move;
    private final Piece piece;

    private static final String[] CN  = {"", "一", "二", "三", "四", "五", "六", "七", "八", "九"};
    private static final String[] NUM = {"", "1", "2", "3", "4", "5", "6", "7", "8", "9"};

    public recordStep(Move move, Piece piece) {
        this.move = move;
        this.piece = piece;
    }

    public Move getMove() { return move; }
    public Piece getPiece() { return piece; }

    public String getRecord() {
        int df = Math.abs(move.fromCol() - move.toCol());
        int dr = Math.abs(move.fromRow() - move.toRow());

        int fromCol = toIndex(move.fromCol());
        int toCol   = toIndex(move.toCol());
        boolean red = piece.isRed();

        String from = name(red, fromCol);
        String to   = name(red, toCol);

        String body;
        if (df == 0 && dr == 0) {
            body = "";
        } else if (dr == 0) {
            body = from + "平" + to;
        } else {
            boolean forward = red ? (move.toRow() < move.fromRow())
                    : (move.toRow() > move.fromRow());
            body = from + (forward ? "进" : "退") + to;
        }
        String pname = piece.getName();
        return (pname == null ? "" : pname) + body;
    }

    private int toIndex(int col) {
        int c = col;
        if (c < 1) c = c + 1;   // 0 基转 1 基
        if (c < 1) c = 1;
        if (c > 9) c = 9;
        return c;
    }

    private String name(boolean red, int idx) {
        return red ? CN[idx] : NUM[idx];
    }
}