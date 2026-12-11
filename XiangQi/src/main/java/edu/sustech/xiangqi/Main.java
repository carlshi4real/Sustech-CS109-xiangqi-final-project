package edu.sustech.xiangqi;

import edu.sustech.xiangqi.controller.ChessController;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.view.ChessFrame;
import edu.sustech.xiangqi.model.Move;
import java.util.ArrayList;
import edu.sustech.xiangqi.ai.RandomAi;
import edu.sustech.xiangqi.ai.SearchAi;
import edu.sustech.xiangqi.ai.BoardEncoder;

import javax.swing.*;

// 程序入口
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                Board board = new Board();
                ChessFrame frame = new ChessFrame(board);
                ChessController controller = new ChessController(board, frame.getBoardPanel());
                frame.getUndoButton().addActionListener(e -> {
                    boolean success = controller.undoMove();//调用controller，再调用board，

                    if (!success) {
                        JOptionPane.showMessageDialog(frame, "没有棋可悔");
                    }
                });

                frame.getNewGameButton().addActionListener(e -> {
                    controller.newGame();
                });

                frame.getAIButton().addActionListener(e->{
                    controller.clickAiButton();
                    frame.getBoardPanel().repaint();
                });
                frame.getAiDifficultyBox().addActionListener(e -> {
                    controller.setAiDifficulty(
                            frame.getAiDifficultyBox().getSelectedIndex());
                });
                frame.getBoardPanel().addMouseListener(controller);
                frame.setVisible(true);
            }
        });
    }

}
