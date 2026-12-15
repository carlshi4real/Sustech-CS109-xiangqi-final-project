package edu.sustech.xiangqi;

import edu.sustech.xiangqi.controller.ChessController;
import edu.sustech.xiangqi.controller.logInController;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.view.ChessFrame;
import edu.sustech.xiangqi.view.BackgroundMusic;
import edu.sustech.xiangqi.view.RecordPanel;
import edu.sustech.xiangqi.view.ArchiveDialog;

import javax.swing.*;
import java.awt.*;

import edu.sustech.xiangqi.controller.AccountController;
import edu.sustech.xiangqi.model.GameArchive;
import edu.sustech.xiangqi.view.LogInFrame;
import java.io.IOException;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class Main {
    private static boolean requireLogin(JFrame frame, String user) {
        if (user == null) {
            JOptionPane.showMessageDialog(frame, "游客模式无法保存棋谱，请先登录", "提示", JOptionPane.INFORMATION_MESSAGE);
            return false;
        }
        return true;
    }
    private static void showLogin() {
        Board board = new Board();
        LogInFrame login = new LogInFrame(board);
        new logInController(login, () -> {
            login.dispose();
            openGame(board);
        });
        login.setVisible(true);
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::showLogin);
        BackgroundMusic.start();
    }

    static void openGame(Board board) {
        String user = AccountController.getCurrentUser();
        GameArchive archive = new GameArchive(user);
        ChessFrame frame = new ChessFrame(board);
        frame.setTitle("中国象棋 · " + (user == null ? "访客" : user));
        ChessController controller = new ChessController(board, frame.getBoardPanel());
        frame.getBoardPanel().setPlayerName(user);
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
        frame.getBoardPanel().getDrawButton().addActionListener(event -> {
            String prompt = board.isRedTurn() ? "红方提出求和，黑方是否接受？" : "黑方提出求和，红方是否接受？";
            Object[] options = {"接受和棋", "拒绝"};
            int choice = JOptionPane.showOptionDialog(frame, prompt, "求和",
                    JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                    null, options, options[1]);
            if (choice == JOptionPane.YES_OPTION) {
                boolean agreed = controller.agreeDraw();
                if (agreed && user != null) save(frame, archive, board);
            } else if (choice == JOptionPane.NO_OPTION) {
                JOptionPane.showMessageDialog(frame,
                        "对方拒绝了求和，对局继续。",
                        "求和", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        frame.getBoardPanel().getResignButton().addActionListener(event -> {
            String side = board.isRedTurn() ? "红方" : "黑方";
            int choice = JOptionPane.showConfirmDialog(frame, side + "确定投降吗？对方将获胜。",
                    "确认投降", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.YES_OPTION && controller.resign() && user != null) {
                save(frame, archive, board);
            }
        });
        frame.getNewGameButton().addActionListener(event -> {
            // 没下棋（空盘只有初始快照）→ 弹提示后直接开新局
            if (board.getSnapshotCount() <= 1) {
                JOptionPane.showMessageDialog(frame,
                        "还没有落子。",
                        "新的一局", JOptionPane.INFORMATION_MESSAGE);
                controller.newGame();
                return;
            }
            if (archive.needsSave(board)) {
                controller.stopAll();
                int choice = JOptionPane.showConfirmDialog(frame,
                        "当前棋局尚未保存，是否保存后再开新局？",
                        "新的一局", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (!canStartNewGame(choice) ||
                        (choice == JOptionPane.YES_OPTION && !save(frame, archive, board))) {
                    controller.playAiMove();
                    return;
                }
            }
            controller.newGame();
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
        frame.getLogoutButton().setText(user == null ? "返回登录" : "退出登录");
        frame.getLogoutButton().addActionListener(event -> {
            controller.stopAll();
            if (user != null) {
                String prompt = archive.needsSave(board) ? "确定退出登录吗？未保存的棋局会丢失。" : "确定退出登录吗？";
                if (JOptionPane.showConfirmDialog(frame, prompt, "退出登录",
                        JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                    controller.playAiMove();
                    return;
                }
            }
            AccountController.logout();
            frame.dispose();
            showLogin();
        });
        records.setOnBack(back);
        records.save.addActionListener(event -> {
            if (!requireLogin(frame, user)) return;
            if (board.getStep() == 0 && !board.isGameOver()) {
                JOptionPane.showMessageDialog(frame, "暂无着法");
                return;
            }
            try {
                var names = archive.names();
                String target = null;
                if (!names.isEmpty()) {
                    int choice = JOptionPane.showOptionDialog(frame, "请选择保存方式", "保存当前棋局",
                            JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                            new String[]{"另存为新棋谱", "覆盖已有棋谱", "取消"}, "另存为新棋谱");
                    if (choice == 1) {
                        target = (String) JOptionPane.showInputDialog(frame, "选择要覆盖的棋谱",
                                "覆盖已有棋谱", JOptionPane.QUESTION_MESSAGE, null, names.toArray(), names.get(0));
                        if (target == null || JOptionPane.showConfirmDialog(frame,
                                "确定覆盖「" + target + "」？原棋谱将被替换。", "确认覆盖",
                                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
                    } else if (choice != 0) return;
                }
                String saved = archive.saveAs(board, target);
                JOptionPane.showMessageDialog(frame, "棋局已保存：" + saved);
            } catch (IOException error) {
                JOptionPane.showMessageDialog(frame, "保存失败：" + error.getMessage());
            }
        });


        records.manage.addActionListener(event -> {
            ArchiveDialog dialog = new ArchiveDialog(frame, archive);
            dialog.setVisible(true);
            String name = dialog.selectedName();
            if (name == null) return;
            try {
                if (dialog.isPreview()) {
                    Board replay = archive.readBoard(name);
                    records.showGame(replay, name);
                    return;
                }
                var snapshots = archive.read(name);
                if (!save(frame, archive, board)) return;
                if (!controller.loadHistorySnapshots(snapshots)) throw new IOException("无效棋谱");
                archive.markSaved(board, name);
                back.run();
            } catch (IOException error) {
                JOptionPane.showMessageDialog(frame, "读取棋谱失败：" + error.getMessage());
            }
        });
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) {
                if (save(frame, archive, board) || JOptionPane.showConfirmDialog(frame,
                        "保存失败，仍要退出吗？", "退出", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                    controller.stopAll();
                    frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
                }
            }
        });
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    static boolean canStartNewGame(int choice) {
        return choice == JOptionPane.YES_OPTION || choice == JOptionPane.NO_OPTION;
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
