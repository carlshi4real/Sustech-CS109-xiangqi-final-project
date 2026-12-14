package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;

import javax.swing.*;
import java.awt.*;

public class LogInPanel extends JPanel {
    private static final Color INK = new Color(88, 51, 30);
    private static final Color RED = new Color(158, 42, 30);

    public LogInPanel(Board board) {
        setLayout(new BorderLayout(0, 20));
        setBackground(new Color(251, 241, 216));
        setPreferredSize(new Dimension(560, 390));
        setBorder(BorderFactory.createEmptyBorder(38, 88, 42, 88));
        JLabel title = new JLabel("中 国 象 棋", SwingConstants.CENTER);
        title.setFont(new Font(Font.SERIF, Font.BOLD, 34));
        title.setForeground(RED);
        add(title, BorderLayout.NORTH);
    }

    void buildForm(JTextField user, JPasswordField password, JButton login,
                   JButton register, JButton guest) {
        JPanel form = new JPanel(new GridLayout(4, 1, 0, 12));
        form.setOpaque(false);
        form.add(fieldRow("账号", user));
        form.add(fieldRow("密码", password));
        JPanel actions = new JPanel(new GridLayout(1, 2, 16, 0));
        actions.setOpaque(false);
        actions.add(login);
        actions.add(register);
        form.add(actions);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        JLabel note = new JLabel("登录后可在本机保存棋谱");
        note.setForeground(INK);
        bottom.add(note, BorderLayout.WEST);
        bottom.add(guest, BorderLayout.EAST);
        form.add(bottom);
        add(form, BorderLayout.CENTER);
    }

    private JPanel fieldRow(String text, JTextField field) {
        JPanel row = new JPanel(new BorderLayout(18, 0));
        row.setOpaque(false);
        JLabel label = new JLabel(text);
        label.setLabelFor(field);
        label.setFont(new Font(Font.SERIF, Font.BOLD, 18));
        label.setForeground(INK);
        field.setFont(field.getFont().deriveFont(17f));
        field.setBackground(new Color(255, 252, 242));
        field.setForeground(INK);
        field.setCaretColor(RED);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(182, 145, 99)),
                BorderFactory.createEmptyBorder(4, 12, 4, 12)));
        row.add(label, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        g.setPaint(new GradientPaint(0, 0, getBackground(), 0, h, new Color(239, 218, 179)));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(169, 123, 72));
        g.drawRect(14, 14, w - 29, h - 29);
        // 镜像绘制四角回纹和标题两侧的菱花。
        for (int x : new int[]{1, -1}) {
            Graphics2D side = (Graphics2D) g.create();
            side.translate(x == 1 ? 0 : w - 1, 0);
            side.scale(x, 1);
            side.drawLine(88, 60, 144, 60);
            side.setColor(RED);
            side.fillPolygon(new int[]{144, 149, 154, 149}, new int[]{60, 55, 60, 65}, 4);
            side.setStroke(new BasicStroke(2));
            for (int y : new int[]{1, -1}) {
                int base = y == 1 ? 22 : h - 23;
                side.translate(22, base);
                side.scale(1, y);
                side.drawPolyline(new int[]{39, 0, 0, 16, 16, 8, 8},
                        new int[]{0, 0, 16, 16, 8, 8, 39}, 7);
                side.scale(1, y);
                side.translate(-22, -base);
            }
            side.dispose();
        }
        g.dispose();
    }
}
