package edu.sustech.xiangqi;

import edu.sustech.xiangqi.controller.ChessController;
import edu.sustech.xiangqi.controller.logInController;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.view.ChessFrame;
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
            boolean ok = board.getIfAiOff()           // AI 关闭 → 单步悔
                    ? controller.undoMove()
                    : controller.undoMoveInAi();      // AI 开启 → 悔两步
            if (!ok) JOptionPane.showMessageDialog(frame, "没有棋可悔");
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
            // 游客不需要保存，直接开新局
            if (user == null) {
                controller.newGame();
                return;
            }
            // 有未保存的棋：三选一
            int ok = JOptionPane.showConfirmDialog(frame,
                    "当前棋局尚未保存，是否保存后再开新局？\n"
                            + "（选“是”保存，“否”不保存直接开新局，“取消”返回）",
                    "新的一局", JOptionPane.YES_NO_CANCEL_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
            if (ok == JOptionPane.CANCEL_OPTION) return;      // 取消 → 什么都不做
            if (ok == JOptionPane.YES_OPTION) {               // 是 → 先存，存失败就中止
                if (!save(frame, archive, board)) return;
            }
            controller.newGame();                             // 否 / 存成功 → 开新局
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
        frame.getReturnLoginButton().addActionListener(event -> {
            controller.stopAll();
            frame.dispose();
            showLogin();
        });
        records.setOnBack(back);
        records.save.addActionListener(event -> {
            if (!requireLogin(frame, user)) return;
            else if (board.getSnapshotCount() <= 1) JOptionPane.showMessageDialog(frame, "暂无着法");
            else if (save(frame, archive, board)) {
                JOptionPane.showMessageDialog(frame, "棋局已保存");
            }
        });
        frame.getLogoutButton().addActionListener(event -> logoutToLogin(frame, controller));

        records.manage.addActionListener(event -> {
            ArchiveDialog dialog = new ArchiveDialog(frame, archive);
            dialog.setVisible(true);
            String name = dialog.selectedName();
            if (name == null) return;
            try {
                if (dialog.isPreview()) {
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

        if (user == null) {
            // 游客：删掉退出登录，改用返回登录
            frame.getLogoutButton().setVisible(false);
            frame.getBoardPanel().remove(frame.getLogoutButton());
            frame.getReturnLoginButton().setVisible(true);
        } else {
            // 已登录：保留退出登录，隐藏返回登录
            frame.getLogoutButton().setVisible(true);
            frame.getReturnLoginButton().setVisible(false);
        }

    }
    private static void logoutToLogin(ChessFrame frame, ChessController controller) {
        int ok = JOptionPane.showConfirmDialog(frame,
                "确定退出登录吗？未保存的棋局会丢失。", "退出登录",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;

        controller.stopAll();          // 停掉 AI/计时等后台线程，避免窗口关了还在跑
        AccountController.logout();    // ✅ 清空当前用户
        frame.dispose();               // 关掉游戏窗口
        showLogin();                   // 回到登录界面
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
