//ai generated

package edu.sustech.xiangqi.ai;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Move;

import java.util.ArrayList;

public class SearchAi {
    private final Evaluator evaluator;
    private final int searchDepth;

    // 困难模式：两层搜索，使用手工评分，不加载神经网络。
    public SearchAi() {
        this(2, new Evaluator());
    }

    // AI-assisted：由调用方指定搜索层数及局面评分器。
    public SearchAi(int searchDepth, Evaluator evaluator) {
        this.searchDepth = Math.max(1, searchDepth);
        this.evaluator = evaluator;
    }

    public Move chooseMove(Board board) {
        Board simulation = board.copyForSearch();

        ArrayList<Move> moves = simulation.getLegalMoves();

        if (moves.isEmpty()) {
            return null;
        }

        boolean red = simulation.isRedTurn();

        Move bestMove = null;
        int bestScore = red
                ? Integer.MIN_VALUE
                : Integer.MAX_VALUE;

        for (Move move : moves) {
            if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
            boolean success = simulation.tryMove(
                    move.fromRow(), move.fromCol(),
                    move.toRow(), move.toCol()
            );

            if (!success) {
                continue;
            }

            int score = search(
                    simulation, searchDepth - 1,
                    Integer.MIN_VALUE,
                    Integer.MAX_VALUE
            );

            simulation.undoMove();

            if (bestMove == null
                    || (red && score > bestScore)
                    || (!red && score < bestScore)) {

                bestScore = score;
                bestMove = move;
            }
        }

        return bestMove;
    }
    private int evaluatePosition(Board board) {
        if (board.isGameOver()) {
            if ("双方同意和棋".equals(board.getResult())) {
                return 0;
            }

            // 按现有 Board 规则，结束时当前行棋方是负方
            if (board.isRedTurn()) {
                return -1000000;
            } else {
                return 1000000;
            }
        }

        return evaluator.evaluate(board);
    }
    private int search(
            Board simulation, int depth,
            int alpha, int beta) {

        if (depth == 0 || simulation.isGameOver()) {
            return evaluatePosition(simulation);
        }

        ArrayList<Move> moves = simulation.getLegalMoves();
        boolean red = simulation.isRedTurn();

        int bestScore = red
                ? Integer.MIN_VALUE
                : Integer.MAX_VALUE;

        for (Move move : moves) {
            if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
            boolean success = simulation.tryMove(
                    move.fromRow(), move.fromCol(),
                    move.toRow(), move.toCol()
            );

            if (!success) {
                continue;
            }

            int score = search(
                    simulation, depth - 1,
                    alpha, beta
            );

            // 必须先恢复，才能继续搜索或提前停止
            simulation.undoMove();

            if (red) {
                bestScore = Math.max(bestScore, score);
                alpha = Math.max(alpha, bestScore);
            } else {
                bestScore = Math.min(bestScore, score);
                beta = Math.min(beta, bestScore);
            }

            if (alpha >= beta) {
                break;
            }
        }

        return bestScore;
    }
}