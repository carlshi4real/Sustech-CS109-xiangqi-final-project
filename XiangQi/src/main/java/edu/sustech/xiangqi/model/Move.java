package edu.sustech.xiangqi.model;

public record Move(
        int fromRow,
        int fromCol,
        int toRow,
        int toCol
) {
    public String toUci() {
        char fromFile = (char) ('a' + fromCol);
        int fromRank = 9 - fromRow;

        char toFile = (char) ('a' + toCol);
        int toRank = 9 - toRow;

        return "" + fromFile + fromRank + toFile + toRank;
    }
}