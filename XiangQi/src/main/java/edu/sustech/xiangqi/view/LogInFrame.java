package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;

import javax.swing.*;
import java.awt.Dimension;
import java.util.ArrayList;

public final class LogInFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final JButton logInButton = new JButton("登 录");
    private final JButton registerButton = new JButton("注 册");
    private final JTextField userField = new JTextField();
    private final JPasswordField passField = new JPasswordField();

    private final Board board;
    private final LogInPanel loginPanel;
    private final ArrayList<JButton> ButtonList = new ArrayList<>();

    public LogInFrame(Board board) {
        super("中国象棋");
        this.board = board;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        loginPanel = new LogInPanel(board);
        loginPanel.setPreferredSize(new Dimension(1000, 800));

        // 棋谱按钮（按当前对局数占位，后续改成读文件）
        for (int i = 0; i < board.getRecordListSize(); i++) {
            ButtonList.add(new JButton("棋局" + (i + 1)));
        }

        setContentPane(loginPanel);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    // ===== 供 controller 读取输入 / 挂监听 =====
    public String getUserText() { return userField.getText().trim(); }
    public String getPassText() { return new String(passField.getPassword()).trim(); }

    public JTextField getUserField() { return userField; }
    public JPasswordField getPassField() { return passField; }
    public JButton getLogInButton() { return logInButton; }
    public JButton getRegisterButton() { return registerButton; }

    public void clearPassword() { passField.setText(""); }

    public void onLoginSuccess() {
        // 登录成功后的跳转：切到棋谱列表 / 开对局，后续接
    }

    public LogInPanel getLogInPanel() { return loginPanel; }
    public Board getBoard() { return board; }
}