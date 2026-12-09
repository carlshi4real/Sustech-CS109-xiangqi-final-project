package edu.sustech.xiangqi.ai;

import edu.sustech.xiangqi.model.*;

public class Evaluator {
    private int generalWeight = 10000;
    private int rookWeight = 500;
    private int horseWeight = 250;
    private int cannonWeight = 255;
    private int advisorWeight = 100;
    private int elephantWeight = 150;
    private int soldierWeight = 30;

    private int crossedRiverBonus = 20;
    private int advancedSoldierBonus = 10;
    private int centralSoldierBonus = 5;

    private int horseMobilityWeight = 2;


    private int getPieceValue(Piece piece) {
        if (piece instanceof GeneralPiece) {
            return generalWeight;
        }

        if (piece instanceof RookPiece) {
            return rookWeight;
        }

        if (piece instanceof HorsePiece) {
            return horseWeight;
        }

        if (piece instanceof CannonPiece) {
            return cannonWeight;
        }

        if (piece instanceof AdvisorPiece) {
            return advisorWeight;
        }

        if (piece instanceof ElephantPiece) {
            return elephantWeight;
        }

        if (piece instanceof SoldierPiece) {
            return soldierWeight;
        }

        return 0 ;
    }
    public int evaluate(Board board) {
        int score = 0;

        for (int row = 0; row < Board.ROWS; row++) {
            for (int col = 0; col < Board.COLS; col++) {
                Piece piece = board.getPieceAt(row, col);

                if (piece == null) {
                    continue;
                }

                int value = getPieceValue(piece)
                        + getPositionValue(piece, row, col)
                        + getMobilityValue(board, piece, row, col);

                if (piece.isRed()) {
                    score += value;
                } else {
                    score -= value;
                }
            }
        }

        return score;
    }
    private int getPositionValue(Piece piece, int row, int col) {
        if (!(piece instanceof SoldierPiece)) {
            return 0;
        }

        // 统一方向：数字越大，表示兵前进得越远
        int progress = piece.isRed() ? 9 - row : row;

        if (progress < 5) {
            return 0;
        }

        int value = crossedRiverBonus;

        // 接近对方底部区域，但尚未到达底线
        if (progress >= 7 && progress <= 8) {
            value += advancedSoldierBonus;
        }

        // 过河后，靠近中间三列
        if (col >= 3 && col <= 5) {
            value += centralSoldierBonus;
        }

        return value;
    }
    private int getMobilityValue(
            Board board, Piece piece, int row, int col) {

        if (!(piece instanceof HorsePiece)) {
            return 0;
        }

        int count = 0;

        for (int toRow = 0; toRow < Board.ROWS; toRow++) {
            for (int toCol = 0; toCol < Board.COLS; toCol++) {
                Piece target = board.getPieceAt(toRow, toCol);

                // 己方棋子占据的位置不能走
                if (target != null
                        && target.isRed() == piece.isRed()) {
                    continue;
                }

                if (piece.canMove(
                        board, row, col, toRow, toCol)) {
                    count++;
                }
            }
        }

        return count * horseMobilityWeight;
    }
}