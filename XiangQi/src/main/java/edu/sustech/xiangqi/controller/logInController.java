package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.view.LogInFrame;

import javax.swing.*;

public class logInController {
    public logInController(LogInFrame frame, Runnable start) {
        frame.getGuestButton().addActionListener(event -> {
            AccountController.logout();
            start.run();
        });
        frame.getLogInButton().addActionListener(event -> {
            if (AccountController.login(frame.getUserText(), frame.getPassText())) {
                start.run();
            } else {
                JOptionPane.showMessageDialog(frame, "账号或密码错误");
            }
        });
        frame.getRegisterButton().addActionListener(event -> {
            boolean ok = AccountController.register(frame.getUserText(), frame.getPassText());
            frame.clearPassword();
            JOptionPane.showMessageDialog(frame, ok ? "注册成功，请登录" : "注册失败，请检查账号是否重复或输入是否有效");
        });
    }
}
