package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;

import javax.swing.*;
import java.awt.*;

public class RecordPanel extends JPanel {
    private final Board board;
    private final JTextArea area = new JTextArea();
    private Runnable onBack;
    public final JButton save = new JButton("保存当前棋局");
    public final JButton load = new JButton("恢复历史棋局");

    public RecordPanel(Board board) {
        this.board = board;
        setLayout(new BorderLayout());
        setBackground(new Color(255, 248, 228));

        area.setEditable(false);
        area.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        add(new JScrollPane(area), BorderLayout.CENTER);

        JButton back = new JButton("返回对局");
        back.addActionListener(e -> { if (onBack != null) onBack.run(); });
        JPanel top = new JPanel();
        top.add(back);
        top.add(save);
        top.add(load);
        add(top, BorderLayout.NORTH);
    }

    public void setOnBack(Runnable r) { this.onBack = r; }

    public void refresh() {
        StringBuilder sb = new StringBuilder("【完整棋谱】\n\n");
        int total = board.getStep();
        for (int i = 1; i <= total; i++) {
            String r = board.getRecords(i);
            if (r != null) sb.append(i).append(". ").append(r).append("\n");
        }
        area.setText(sb.toString());
    }
}
