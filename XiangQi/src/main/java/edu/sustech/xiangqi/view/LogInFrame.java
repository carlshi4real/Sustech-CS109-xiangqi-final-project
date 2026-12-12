package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;

import javax.swing.*;
import java.awt.Dimension;


public final class LogInFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final JButton logInButton = new JButton("登 录");
    private final JButton registerButton = new JButton("注 册");
    private final JTextField userField = new JTextField();
    private final JPasswordField passField = new JPasswordField();

    private final JButton guestButton = new JButton("访客对局");
    public JButton getGuestButton() { return guestButton; }
    private final Board board;
    private final LogInPanel loginPanel;


    public LogInFrame(Board board) {
        super("中国象棋");
        this.board = board;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        loginPanel = new LogInPanel(board);
        loginPanel.setLayout(new java.awt.GridLayout(4, 2, 10, 12));
        loginPanel.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        loginPanel.setPreferredSize(new Dimension(420, 230));
        loginPanel.add(new JLabel("账号"));
        loginPanel.add(userField);
        loginPanel.add(new JLabel("密码"));
        loginPanel.add(passField);
        loginPanel.add(logInButton);
        loginPanel.add(registerButton);
        loginPanel.add(new JLabel("本机保存棋谱"));
        loginPanel.add(guestButton);
        getRootPane().setDefaultButton(logInButton);
        setContentPane(loginPanel);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    // ===== 供 controller 读取输入 / 挂监听 =====
    public String getUserText() { return userField.getText().trim(); }
    public String getPassText() { return new String(passField.getPassword()); }

    public JTextField getUserField() { return userField; }
    public JPasswordField getPassField() { return passField; }
    public JButton getLogInButton() { return logInButton; }
    public JButton getRegisterButton() { return registerButton; }

    public void clearPassword() { passField.setText(""); }


    public LogInPanel getLogInPanel() { return loginPanel; }
    public Board getBoard() { return board; }
}
