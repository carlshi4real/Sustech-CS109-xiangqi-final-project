package edu.sustech.xiangqi.controller;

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

    private final RandomAi ai = new RandomAi();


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
            clearSelection();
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
        gameOverMessageShown = false;
        clearSelection();
    }
    public boolean undoMove() {
        boolean success = board.undoMove();
        //先调用Board的悔棋，再返回bool

        if (success) {
            gameOverMessageShown = false;
            clearSelection();
        }

        return success;
    }
    public boolean resign() {
        boolean success = board.resign();

        if (success) {
            clearSelection();
            showGameOverDialog();

        }

        return success;
    }
    public boolean agreeDraw() {
        boolean success = board.agreeDraw();

        if (success) {
            clearSelection();
            showGameOverDialog();
        }

        return success;
    }
    public boolean loadHistorySnapshots(
            ArrayList<GameSnapshot> snapshots) {

        boolean success = board.loadHistorySnapshots(snapshots);

        if (success) {
            gameOverMessageShown = false;
            clearSelection();

            if (board.isGameOver()) {
                showGameOverDialog();
            }
        }

        return success;
    }
    public void playAiMove() {
        // 对局结束或轮到红方时，不执行 AI
        if (board.isGameOver() || board.isRedTurn()||board.getIfAiOff()) {
            return;
        }

        Move chosen = ai.chooseMove(board);

        if (chosen == null) {
            return;
        }

        Timer timer = new Timer(500, e -> {
        boolean success = board.tryMove(
                chosen.fromRow(),
                chosen.fromCol(),
                chosen.toRow(),
                chosen.toCol()
        );

        if (success) {
            clearSelection();

            if (board.isGameOver() && !gameOverMessageShown) {
                showGameOverDialog();
            }
        }
        });

        // 设置只执行一次，然后启动
        timer.setRepeats(false);
        timer.start();
    }
    public void clickAiButton(){
        board.setIfAiOff(!board.getIfAiOff());
        playAiMove();
    }
}
