package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;

import javax.swing.*;
import java.awt.GridLayout;
public final class ChessFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final BoardPanel boardPanel;
    private final JButton undoButton = new JButton("悔棋");
    private final JButton newGameButton = new JButton("新的一局");
    private final JButton AIButton = new JButton("AI模式");
    private final JButton getRecordButton = new JButton("棋谱");
    private final JButton logoutButton = new JButton("退出登录");
    private final JComboBox<String> aiDifficultyBox = new JComboBox<>(new String[]{"简单", "困难", "地狱"});


    public ChessFrame(Board board) {
        super("中国象棋");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        boardPanel = new BoardPanel(board);
        aiDifficultyBox.setSelectedIndex(1);
        aiDifficultyBox.setToolTipText("简单：随机；困难：两层手工评分搜索；地狱：三层神经网络搜索");
        boardPanel.getDrawButton().setToolTipText("双人对局中可向对方提出和棋");
        boardPanel.getResignButton().setForeground(new java.awt.Color(159, 42, 32));

        JPanel moves = row(undoButton, boardPanel.getHintButton(), getRecordButton, newGameButton);
        JPanel opponent = row(AIButton, aiDifficultyBox);
        JPanel session = row(boardPanel.getDrawButton(), boardPanel.getResignButton(), logoutButton);
        boardPanel.installControls(moves, opponent, session);

        setContentPane(boardPanel);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
    }

    private static JPanel row(JComponent... controls) {
        JPanel row = new JPanel(new GridLayout(1, controls.length, 8, 0));
        row.setOpaque(false);
        for (JComponent control : controls) row.add(control);
        return row;
    }

    public BoardPanel getBoardPanel() {
        return boardPanel;
    }


    public JButton getUndoButton() {
        return undoButton;
    }

    public JButton getLogoutButton() { return logoutButton; }

    public JButton getNewGameButton() {
        return newGameButton;
    }

    public JButton getAIButton(){return AIButton;}
    public JButton getRecordButton(){return getRecordButton;}


    public JComboBox<String> getAiDifficultyBox() {
        return aiDifficultyBox;
    }
}
