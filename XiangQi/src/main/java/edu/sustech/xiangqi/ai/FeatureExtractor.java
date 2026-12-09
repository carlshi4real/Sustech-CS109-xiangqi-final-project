package edu.sustech.xiangqi.ai;

import edu.sustech.xiangqi.model.*;

public class FeatureExtractor {

    public double[] extract(Board board) {
        double[] features = new double[6];

        for (int row = 0; row < Board.ROWS; row++) {
            for (int col = 0; col < Board.COLS; col++) {
                Piece piece = board.getPieceAt(row, col);

                if (piece == null) {
                    continue;
                }

                int index;

                if (piece instanceof RookPiece) {
                    index = 0;
                } else if (piece instanceof HorsePiece) {
                    index = 1;
                } else if (piece instanceof CannonPiece) {
                    index = 2;
                } else if (piece instanceof AdvisorPiece) {
                    index = 3;
                } else if (piece instanceof ElephantPiece) {
                    index = 4;
                } else if (piece instanceof SoldierPiece) {
                    index = 5;
                } else {
                    continue;
                }

                if (piece.isRed()) {
                    features[index]++;
                } else {
                    features[index]--;
                }
            }
        }

        return features;
    }
}