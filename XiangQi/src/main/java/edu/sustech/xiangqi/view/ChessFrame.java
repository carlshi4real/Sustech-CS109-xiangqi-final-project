package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;

import javax.swing.*;

public final class ChessFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final BoardPanel boardPanel;
    private final JButton undoButton = new JButton("悔棋");
    private final JButton newGameButton = new JButton("新的一局");


    public ChessFrame(Board board) {
        super("中国象棋");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        boardPanel = new BoardPanel(board);
        boardPanel.setLayout(null);// 关键：关闭布局管理器

        undoButton.setBounds(145, 530, 80, 30);
        boardPanel.add(undoButton);

        newGameButton.setBounds(260, 530, 80, 30);
        boardPanel.add(newGameButton);

        setContentPane(boardPanel);
        setSize(1000,1000);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    public BoardPanel getBoardPanel() {
        return boardPanel;
    }

    public JButton getUndoButton() {
        return undoButton;
    }

    public JButton getNewGameButton() {
        return newGameButton;
    }
}
