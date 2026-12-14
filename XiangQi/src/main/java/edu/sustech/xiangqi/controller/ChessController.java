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
import javax.swing.SwingWorker;
import java.util.concurrent.ExecutionException;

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
    private NeuralEvaluator neural;
    private SwingWorker<Move, Void> hintTask;
    private Timer aiTimer;
    private SwingWorker<Move, Void> search;

    public ChessController(Board board, BoardPanel boardPanel) {
        this.board = board;
        this.boardPanel = boardPanel;
        boardPanel.getHintButton().setToolTipText("地狱模式分析：黄色箭头指向建议落点");
        boardPanel.getHintButton().addActionListener(event -> requestHint());
        clearHint();
    }

    private void clearHint() {
        SwingWorker<Move, Void> old = hintTask;
        hintTask = null;
        if (old != null) old.cancel(true);
        boardPanel.showHint(null, false);
    }

    public void requestHint() {
        if (hintTask != null || board.isGameOver() || (!board.getIfAiOff() && !board.isRedTurn())) return;
        GameSnapshot expected = board.getSnapshot(board.getSnapshotCount() - 1);
        Board position = board.copyForSearch();
        boardPanel.showHint(null, true);
        hintTask = new SwingWorker<>() {
            @Override protected Move doInBackground() {
                return neuralMove(position, true);
            }

            @Override protected void done() {
                if (this != hintTask) return;
                hintTask = null;
                boardPanel.showHint(null, false);
                if (board.getSnapshot(board.getSnapshotCount() - 1) != expected) return;
                try {
                    Move move = get();
                    if (move != null) boardPanel.showHint(move, false);
                    else JOptionPane.showMessageDialog(boardPanel, "当前没有合法走法");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    JOptionPane.showMessageDialog(boardPanel, "提示失败：" + ex.getCause().getMessage());
                }
            }
        };
        hintTask.execute();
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
        if (board.isGameOver()) return;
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
            clearHint();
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
        board.newGame();
        cancelPendingAiMove();
        gameOverMessageShown = false;
        clearSelection();
    }
    public boolean undoMove() {
        if (!board.undoMove()) return false;
        // AI 已应手时再撤回玩家的一步；等待 AI 时只撤一步。
        if (!board.getIfAiOff() && !board.isRedTurn()) {
            board.undoMove();
        }
        cancelPendingAiMove();
        gameOverMessageShown = false;
        clearSelection();
        return true;
    }

    public boolean resign() {
        boolean success = board.resign();

        if (success) {
            cancelPendingAiMove();
            clearSelection();
            showGameOverDialog();

        }

        return success;
    }
    public boolean agreeDraw() {
        boolean success = board.agreeDraw();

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
        clearHint();
        if (search != null) {
            search.cancel(true);
            search = null;
        }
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

        // 搜索只读独立副本，真实棋盘只在 Swing 线程落子。
        Board position = board.copyForSearch();
        int difficulty = aiDifficulty;
        search = new SwingWorker<>() {
            @Override protected Move doInBackground() {
                return chooseAiMove(position, difficulty);
            }
        };
        search.execute();

        aiTimer = new Timer(16, e -> {
            if (e.getSource() != aiTimer) {
                return;
            }
            if (board.getIfAiOff() || board.isGameOver() || board.isRedTurn()
                    || board.getSnapshot(board.getSnapshotCount() - 1) != expected) {
                cancelPendingAiMove();
                return;
            }
            if (boardPanel.isMovePlaying() || !search.isDone()) return;
            SwingWorker<Move, Void> completed = search;
            search = null;
            cancelPendingAiMove();
            Move chosen;
            try {
                chosen = completed.get();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException ex) {
                board.setIfAiOff(true);
                boardPanel.repaint();
                JOptionPane.showMessageDialog(boardPanel, "AI 计算失败，已切换为双人对局：" + ex.getCause());
                return;
            }
            if (chosen == null) {
                return;
            }

            boolean success = board.tryMove(
                    chosen.fromRow(), chosen.fromCol(),
                    chosen.toRow(), chosen.toCol());

            if (success) {
                clearHint();
                clearSelection();
                boardPanel.animateLastMove();
                if (board.isGameOver() && !gameOverMessageShown) {
                    showGameOverDialog();
                }
            }
        });
        aiTimer.setInitialDelay(380);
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

    private synchronized Move chooseAiMove(Board position, int difficulty) {
        if (difficulty == EASY) {
            return randomAi.chooseMove(position);
        }
        if (difficulty == HARD) {
            return hardAi.chooseMove(position);
        }
        return neuralMove(position, false);
    }

    private synchronized Move neuralMove(Board position, boolean requireModel) {
        if (hellAi == null) {
            neural = new NeuralEvaluator();
            hellAi = new SearchAi(3, neural);
        }
        if (requireModel && !neural.isModelLoaded()) throw new IllegalStateException("未能加载神经网络权重");
        return hellAi.chooseMove(position);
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
