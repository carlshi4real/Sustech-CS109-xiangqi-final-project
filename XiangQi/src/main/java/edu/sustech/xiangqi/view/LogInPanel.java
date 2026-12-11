package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
public class LogInPanel extends JPanel {
    private final Board board;
    public LogInPanel(Board board) {
        this.board = board;
        setBackground(new Color(239, 218, 179));
        setPreferredSize(new Dimension());
    }
}
