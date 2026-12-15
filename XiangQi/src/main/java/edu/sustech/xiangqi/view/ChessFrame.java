package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;

import javax.swing.*;
import java.awt.Dimension;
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
        boardPanel.setLayout(null);// 关键：关闭布局管理器

        undoButton.setBounds(20, 530, 80, 30);
        boardPanel.add(undoButton);
        boardPanel.getHintButton().setBounds(105, 530, 95, 30);
        boardPanel.add(boardPanel.getHintButton());

        newGameButton.setBounds(325, 530, 80, 30);
        boardPanel.add(newGameButton);

        AIButton.setBounds(200, 530, 80, 30);
        boardPanel.add(AIButton);

        getRecordButton.setBounds(585, 530, 90, 30);
        boardPanel.add(getRecordButton);

        logoutButton.setBounds(685, 530, 120, 30);
        boardPanel.add(logoutButton);
        boardPanel.getDrawButton().setBounds(815, 530, 85, 30);
        boardPanel.getDrawButton().setToolTipText("双人对局中可向对方提出和棋");
        boardPanel.add(boardPanel.getDrawButton());
        boardPanel.getResignButton().setBounds(910, 530, 80, 30);
        boardPanel.add(boardPanel.getResignButton());


        aiDifficultyBox.setSelectedIndex(1);
        aiDifficultyBox.setBounds(450, 530, 120, 30);
        aiDifficultyBox.setToolTipText("简单：随机；困难：两层手工评分搜索；地狱：三层神经网络搜索");
        boardPanel.add(aiDifficultyBox);

        setContentPane(boardPanel);

        boardPanel.setPreferredSize(new Dimension(1000, 800)); // 棋盘面板大小
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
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
