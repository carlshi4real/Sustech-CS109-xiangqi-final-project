package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.view.BoardPanel;

import javax.swing.SwingUtilities;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

// 处理点击和选中状态
public class ChessController extends MouseAdapter {
    private final Board board;
    private final BoardPanel boardPanel;

    // 默认 -1 没有选中任何棋子
    private int selectedRow = -1;
    private int selectedCol = -1;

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
        //1，判断是否结束，结束不能点击
        //2，重复点击一个棋，取消选中
        //3，若没有选子，选子
        //4，若选子，点另一枚己方棋子，换选
        //5，若选子，点敌军棋子，则调用trymove尝试移动。
        //trymove会返回boolean值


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
            if (clickedPiece != null
                    && clickedPiece.isRed() == board.isRedTurn()) {
                //使点击也遵循交替红黑双方的顺序
                select(row, col);
            }
            return;
        }

        // 点击另一枚己方棋子时切换选择
        Piece selectedPiece = board.getPieceAt(selectedRow, selectedCol);
        if (clickedPiece != null && selectedPiece != null
                && clickedPiece.isRed() == selectedPiece.isRed()) {
            select(row, col);
            return;
        }

        // 移动失败时保留选择，用户可以继续选择其他落点
        if (board.tryMove(selectedRow, selectedCol, row, col)) {
            clearSelection();
        }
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
        clearSelection();
    }
    public boolean undoMove() {
        boolean success = board.undoMove();
        //先调用Board的悔棋，再返回bool

        if (success) {
            clearSelection();
        }

        return success;
    }
    public boolean resign() {
        boolean success = board.resign();

        if (success) {
            clearSelection();
        }

        return success;
    }
    public boolean agreeDraw() {
        boolean success = board.agreeDraw();

        if (success) {
            clearSelection();
        }

        return success;
    }

}
