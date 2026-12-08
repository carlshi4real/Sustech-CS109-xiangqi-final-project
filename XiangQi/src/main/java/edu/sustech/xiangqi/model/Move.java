package edu.sustech.xiangqi.model;

public record Move(
        int fromRow,
        int fromCol,
        int toRow,
        int toCol
) {
}