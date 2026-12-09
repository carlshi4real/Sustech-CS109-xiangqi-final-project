//ai generated

package edu.sustech.xiangqi.ai;

import edu.sustech.xiangqi.model.*;

public class BoardEncoder {

    public double[] encode(Board board) {
        double[] input = new double[1261];

        for (int row = 0; row < Board.ROWS; row++) {
            for (int col = 0; col < Board.COLS; col++) {
                Piece piece = board.getPieceAt(row, col);

                if (piece == null) {
                    continue;
                }

                int type;

                if (piece instanceof GeneralPiece) {
                    type = 0;
                } else if (piece instanceof AdvisorPiece) {
                    type = 1;
                } else if (piece instanceof ElephantPiece) {
                    type = 2;
                } else if (piece instanceof HorsePiece) {
                    type = 3;
                } else if (piece instanceof RookPiece) {
                    type = 4;
                } else if (piece instanceof CannonPiece) {
                    type = 5;
                } else if (piece instanceof SoldierPiece) {
                    type = 6;
                } else {
                    continue;
                }

                int channel = piece.isRed() ? type : type + 7;

                int index = channel * 90 + row * 9 + col;

                input[index] = 1;
            }
        }

        input[1260] = board.isRedTurn() ? 1 : -1;

        return input;
    }
}