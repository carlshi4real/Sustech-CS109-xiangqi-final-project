package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.view.LogInFrame;

import javax.swing.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** 登录/注册控制器：挂在登录、注册按钮上 */
public class logInController extends MouseAdapter {

    private final LogInFrame frame;

    private static boolean isLogInPage = true;
    public static boolean isLogInPage() { return isLogInPage; }

    public logInController(LogInFrame frame) {
        this.frame = frame;
    }

    @Override
    public void mouseClicked(MouseEvent event) {
        if (!SwingUtilities.isLeftMouseButton(event)) return;
        Object src = event.getSource();
        if (src == frame.getLogInButton()) {
            doLogin();
        } else if (src == frame.getRegisterButton()) {
            doRegister();
        }
    }

    private void doLogin() {
        String user = frame.getUserText();
        String pwd  = frame.getPassText();

        if (user.isEmpty() || pwd.isEmpty()) {     // 都按 String 判空
            JOptionPane.showMessageDialog(frame, "账号和密码不能为空");
            return;
        }
        if (AccountController.login(user, pwd)) {
            isLogInPage = false;
            JOptionPane.showMessageDialog(frame, "登录成功");
            frame.onLoginSuccess();
        } else {
            JOptionPane.showMessageDialog(frame, "账号或密码错误");
        }
    }

    private void doRegister() {
        String user = frame.getUserText();
        String pwd  = frame.getPassText();

        if (user.isEmpty() || pwd.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "账号和密码不能为空");
            return;
        }
        if (AccountController.register(user, pwd)) {
            JOptionPane.showMessageDialog(frame, "注册成功，请登录");
            frame.clearPassword();                 // 清空密码框
        } else {
            JOptionPane.showMessageDialog(frame, "注册失败（账号已存在或为空）");
        }
    }
}