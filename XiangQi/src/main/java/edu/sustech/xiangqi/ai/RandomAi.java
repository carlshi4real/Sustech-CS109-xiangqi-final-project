package edu.sustech.xiangqi.ai;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Move;

import java.util.ArrayList;
import java.util.Random;

public class RandomAi {
    private final Random random = new Random();

    public Move chooseMove(Board board) {
        ArrayList<Move> moves = board.getLegalMoves();

        if (moves.isEmpty()) {
            return null;
        }

        int index = random.nextInt(moves.size());       //恰好0～n-1，一共n个走法

        return moves.get(index);
    }
}