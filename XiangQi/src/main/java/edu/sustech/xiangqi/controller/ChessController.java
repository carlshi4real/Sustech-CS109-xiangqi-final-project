package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.ai.SearchAi;
import edu.sustech.xiangqi.ai.NeuralEvaluator;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.view.BoardPanel;

import javax.swing.SwingUtilities;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JOptionPane;
import edu.sustech.xiangqi.model.GameSnapshot;
import java.util.ArrayList;

import edu.sustech.xiangqi.ai.RandomAi;
import edu.sustech.xiangqi.model.Move;
import javax.swing.Timer;

// 处理点击和选中状态
public class ChessController extends MouseAdapter {
    private final Board board;
    private final BoardPanel boardPanel;
    // 默认 -1 没有选中任何棋子
    private int selectedRow = -1;
    private int selectedCol = -1;

    private boolean gameOverMessageShown = false;

    public static final int EASY = 0;
    public static final int HARD = 1;
    public static final int HELL = 2;
    private int aiDifficulty = HARD;
    private final RandomAi randomAi = new RandomAi();
    private final SearchAi hardAi = new SearchAi();
    // 只有真正使用地狱模式时，才加载神经网络权重。
    private SearchAi hellAi;
    private Timer aiTimer;
    private Runnable onGameChanged = () -> {};

    public void setOnGameChanged(Runnable listener) {
        onGameChanged = listener;
    }


    public ChessController(Board board, BoardPanel boardPanel) {
        this.board = board;
        this.boardPanel = boardPanel;
    }

    @Override
    public void mouseClicked(MouseEvent event) {
        if (!SwingUtilities.isLeftMouseButton(event)) {
            return;
        }

        Point position = boardPanel.getIntersectionAt(event.getX(), event.getY());
        if (position != null) {
            handleClick(position.y, position.x);
        }
    }

    private void handleClick(int row, int col) {
        // 人机模式下，黑方由 AI 控制，等待期间不能手动替它落子。
        if (!board.getIfAiOff() && !board.isRedTurn() && !board.isGameOver()) {
            return;
        }
        if (board.isGameOver()) {
            clearSelection();
            return;
        }
        if (row == selectedRow && col == selectedCol) {
            clearSelection();
            return;
        }

        Piece clickedPiece = board.getPieceAt(row, col);
        if (selectedRow == -1) {
            if (clickedPiece != null && clickedPiece.isRed() == board.isRedTurn()) {
                select(row, col);
            }
            return;
        }

        Piece selectedPiece = board.getPieceAt(selectedRow, selectedCol);
        if (clickedPiece != null && selectedPiece != null
                && clickedPiece.isRed() == selectedPiece.isRed()) {
            select(row, col);
            return;
        }

        // 只调用一次 tryMove
        if (board.tryMove(selectedRow, selectedCol, row, col)) {
            onGameChanged.run();
            clearSelection();
            boardPanel.animateLastMove();
            if (board.isGameOver() && !gameOverMessageShown) {
                showGameOverDialog();
            }
            playAiMove();
        }
    }

    private void showGameOverDialog() {
        gameOverMessageShown = true;
        String message = board.getResult(); // 需 Board 支持
        JOptionPane.showMessageDialog(boardPanel, message, "对局结果", JOptionPane.INFORMATION_MESSAGE);
    }
    private void select(int row, int col) {
        selectedRow = row;
        selectedCol = col;
        boardPanel.showSelection(row, col);
    }

    private void clearSelection() {
        selectedRow = -1;
        selectedCol = -1;
        boardPanel.showSelection(-1, -1);
    }
    public void newGame(){
        cancelPendingAiMove();
        board.newGame();
        gameOverMessageShown = false;
        clearSelection();
    }
    public boolean undoMove() {
        boolean success = board.undoMove();
        if (success) onGameChanged.run();
        //先调用Board的悔棋，再返回bool

        if (success) {
            cancelPendingAiMove();
            gameOverMessageShown = false;
            clearSelection();
        }

        return success;
    }
    public boolean resign() {
        boolean success = board.resign();
        if (success) onGameChanged.run();

        if (success) {
            cancelPendingAiMove();
            clearSelection();
            showGameOverDialog();

        }

        return success;
    }
    public boolean agreeDraw() {
        boolean success = board.agreeDraw();
        if (success) onGameChanged.run();

        if (success) {
            cancelPendingAiMove();
            clearSelection();
            showGameOverDialog();
        }

        return success;
    }
    public boolean loadHistorySnapshots(
            ArrayList<GameSnapshot> snapshots) {

        boolean success = board.loadHistorySnapshots(snapshots);

        if (success) {
            cancelPendingAiMove();
            gameOverMessageShown = false;
            clearSelection();

            if (board.isGameOver()) {
                showGameOverDialog();
            }
        }

        return success;
    }
    // 保留一个待执行任务，避免反复点击时安排多次 AI 落子。
    private void cancelPendingAiMove() {
        if (aiTimer != null) {
            aiTimer.stop();
            aiTimer = null;
        }
    }

    public void playAiMove() {
        cancelPendingAiMove();

        if (board.isGameOver() || board.isRedTurn() || board.getIfAiOff()) {
            return;
        }

        // 记录安排任务时的局面；新局、悔棋或读档后，不执行旧任务。
        GameSnapshot expected = board.getSnapshot(board.getSnapshotCount() - 1);

        aiTimer = new Timer(500, e -> {
            if (e.getSource() != aiTimer) {
                return;
            }
            aiTimer = null;

            if (board.getIfAiOff() || board.isGameOver() || board.isRedTurn()
                    || board.getSnapshot(board.getSnapshotCount() - 1) != expected) {
                return;
            }

            Move chosen = chooseAiMove();
            if (chosen == null) {
                return;
            }

            boolean success = board.tryMove(
                    chosen.fromRow(), chosen.fromCol(),
                    chosen.toRow(), chosen.toCol());

            if (success) {
                onGameChanged.run();
                clearSelection();
                boardPanel.animateLastMove();
                if (board.isGameOver() && !gameOverMessageShown) {
                    showGameOverDialog();
                }
            }
        });
        aiTimer.setRepeats(false);
        aiTimer.start();
    }
    // AI-assisted：三种难度分派到对应算法，切换时取消旧的待执行落子。
    public void setAiDifficulty(int difficulty) {
        if (difficulty < EASY || difficulty > HELL) {
            return;
        }
        cancelPendingAiMove();
        aiDifficulty = difficulty;
        String[] names = {"简单", "困难", "地狱"};
        boardPanel.setAiDifficultyName(names[difficulty]);
        clearSelection();
        playAiMove();
    }

    private Move chooseAiMove() {
        if (aiDifficulty == EASY) {
            return randomAi.chooseMove(board);
        }
        if (aiDifficulty == HARD) {
            return hardAi.chooseMove(board);
        }
        if (hellAi == null) {
            hellAi = new SearchAi(3, new NeuralEvaluator());
        }
        return hellAi.chooseMove(board);
    }

    public void clickAiButton(){
        board.setIfAiOff(!board.getIfAiOff());
        clearSelection();
        boardPanel.repaint();
        playAiMove();
    }
    public void stopAll() {
        cancelPendingAiMove();
        clearSelection();
    }
}
