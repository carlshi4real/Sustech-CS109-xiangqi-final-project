package edu.sustech.xiangqi;

import edu.sustech.xiangqi.controller.ChessController;
import edu.sustech.xiangqi.controller.logInController;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.view.ChessFrame;
import edu.sustech.xiangqi.view.RecordPanel;

import javax.swing.*;
import java.awt.*;

// 程序入口
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                if (ChessController.isChessPage()) {
                    // ===== 1. board 只 new 一份，对局和棋谱共享 =====
                    Board board = new Board();
                    ChessFrame frame = new ChessFrame(board);
                    ChessController controller =
                            new ChessController(board, frame.getBoardPanel());

                    // ===== 2. 外层主容器用 CardLayout =====
                    final CardLayout cardLayout = new CardLayout();
                    final JPanel mainPanel = new JPanel(cardLayout);

                    // ===== 3. 棋谱面板（共享 board）=====
                    final RecordPanel recordPanel = new RecordPanel(board);

                    // 对局视图：原来的 frame 内容 + 棋谱按钮
                    JPanel gameView = new JPanel(new BorderLayout());
                    gameView.add(frame.getContentPane(), BorderLayout.CENTER);

                    mainPanel.add(gameView, "GAME");
                    mainPanel.add(recordPanel, "RECORD");

                    // ===== 4. 原有按钮逻辑 =====
                    frame.getUndoButton().addActionListener(e -> {
                        boolean success = controller.undoMove();
                        if (!success) {
                            JOptionPane.showMessageDialog(frame, "没有棋可悔");
                        }
                    });

                    frame.getNewGameButton().addActionListener(e -> {
                        controller.newGame();
                    });

                    frame.getAIButton().addActionListener(e -> {
                        controller.clickAiButton();
                        frame.getBoardPanel().repaint();
                    });

                    // 难度选择（合并自旧版本，避免丢失功能）
                    frame.getAiDifficultyBox().addActionListener(e -> {
                        controller.setAiDifficulty(
                                frame.getAiDifficultyBox().getSelectedIndex());
                    });

                    frame.getBoardPanel().addMouseListener(controller);

                    // ===== 5. 棋谱按钮：停对局 → 切界面 → 刷新 =====
                    frame.getRecordButton().addActionListener(e -> {
                        controller.stopAll();                 // 停 AI、清状态
                        recordPanel.refresh();                // 刷新棋谱
                        cardLayout.show(mainPanel, "RECORD"); // 切到棋谱
                    });

                    // 棋谱面板的"返回"按钮回调
                    recordPanel.setOnBack(() -> {
                        cardLayout.show(mainPanel, "GAME");
                        frame.getBoardPanel().repaint();
                    });

                    // ===== 6. 用 mainPanel 作为最终内容 =====
                    frame.setContentPane(mainPanel);
                    frame.pack();
                    frame.setLocationRelativeTo(null);
                    frame.setVisible(true);
                    cardLayout.show(mainPanel, "GAME");
                }
                if(logInController.isLogInPage()){

                }
            }
        });
    }
}