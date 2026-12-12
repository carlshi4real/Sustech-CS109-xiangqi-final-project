package edu.sustech.xiangqi;

import edu.sustech.xiangqi.controller.ChessController;
import edu.sustech.xiangqi.controller.logInController;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.view.ChessFrame;
import edu.sustech.xiangqi.view.RecordPanel;

import javax.swing.*;
import java.awt.*;

import edu.sustech.xiangqi.controller.AccountController;
import edu.sustech.xiangqi.model.GameArchive;
import edu.sustech.xiangqi.view.LogInFrame;
import java.io.IOException;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Board board = new Board();
            LogInFrame login = new LogInFrame(board);
            new logInController(login, () -> {
                login.dispose();
                openGame(board);
            });
            login.setVisible(true);
        });
    }

    private static void openGame(Board board) {
        String user = AccountController.getCurrentUser();
        GameArchive archive = new GameArchive(user);
        ChessFrame frame = new ChessFrame(board);
        frame.setTitle("中国象棋 · " + (user == null ? "访客" : user));
        ChessController controller = new ChessController(board, frame.getBoardPanel());
        CardLayout cards = new CardLayout();
        JPanel pages = new JPanel(cards);
        RecordPanel records = new RecordPanel(board);
        pages.add(frame.getBoardPanel(), "GAME");
        pages.add(records, "RECORD");
        frame.setContentPane(pages);
        frame.getBoardPanel().addMouseListener(controller);
        frame.getUndoButton().addActionListener(event -> {
            if (!controller.undoMove()) JOptionPane.showMessageDialog(frame, "没有棋可悔");
        });
        frame.getNewGameButton().addActionListener(event -> {
            if (save(frame, archive, board)) controller.newGame();
        });
        frame.getAIButton().addActionListener(event -> controller.clickAiButton());
        frame.getAiDifficultyBox().addActionListener(event ->
                controller.setAiDifficulty(frame.getAiDifficultyBox().getSelectedIndex()));
        frame.getRecordButton().addActionListener(event -> {
            controller.stopAll();
            records.refresh();
            cards.show(pages, "RECORD");
        });
        Runnable back = () -> {
            cards.show(pages, "GAME");
            controller.playAiMove();
        };
        records.setOnBack(back);
        records.save.addActionListener(event -> {
            if (board.getSnapshotCount() <= 1) JOptionPane.showMessageDialog(frame, "暂无着法");
            else if (save(frame, archive, board)) JOptionPane.showMessageDialog(frame, "棋局已保存");
        });
        java.awt.event.ActionListener selectGame = event -> {
            boolean preview = event.getSource() == records.replay;
            try {
                String[] names = archive.names().toArray(String[]::new);
                if (names.length == 0) {
                    JOptionPane.showMessageDialog(frame, "暂无历史棋局");
                    return;
                }
                String name = (String) JOptionPane.showInputDialog(frame, preview ? "选择要回放的棋局" : "选择要恢复的棋局",
                        "历史棋局", JOptionPane.PLAIN_MESSAGE, null, names, names[0]);
                if (name == null) return;
                if (preview) {
                    records.showGame(archive.readBoard(name), name);
                    return;
                }
                var snapshots = archive.read(name);
                if (!save(frame, archive, board)) return;
                if (!controller.loadHistorySnapshots(snapshots)) throw new IOException("无效棋谱");
                back.run();
            } catch (IOException error) {
                JOptionPane.showMessageDialog(frame, "读取棋谱失败：" + error.getMessage());
            }
        };
        records.load.addActionListener(selectGame);
        records.replay.addActionListener(selectGame);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) {
                if (save(frame, archive, board) || JOptionPane.showConfirmDialog(frame,
                        "保存失败，仍要退出吗？", "退出", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                    controller.stopAll();
                    frame.dispose();
                }
            }
        });
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static boolean save(JFrame frame, GameArchive archive, Board board) {
        try {
            archive.save(board);
            return true;
        } catch (IOException error) {
            JOptionPane.showMessageDialog(frame, "保存失败：" + error.getMessage());
            return false;
        }
    }
}
