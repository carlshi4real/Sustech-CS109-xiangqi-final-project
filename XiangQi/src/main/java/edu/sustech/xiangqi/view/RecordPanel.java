package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.GameSnapshot;

import javax.swing.*;
import java.awt.*;

public class RecordPanel extends JPanel {
    private final Board board;
    private final BoardPanel preview;
    private final JLabel title = new JLabel("", SwingConstants.CENTER);
    private final JLabel progress = new JLabel();
    private final JLabel steps = new JLabel("", SwingConstants.CENTER);
    private final DefaultListModel<String> moves = new DefaultListModel<>();
    private final JList<String> list = new JList<>(moves);
    private final JButton previous = new JButton("上一步");
    private final JButton next = new JButton("下一步");
    private Board source;
    private int displayedStep;
    private Runnable onBack;
    public final JButton save = new JButton("保存当前棋局");
    public final JButton manage = new JButton("管理棋谱");

    public RecordPanel(Board board) {
        this.board = board;
        preview = new BoardPanel(board, board.getSnapshot(0));
        preview.addHierarchyListener(event -> {
            if (!preview.isShowing()) preview.stopReplay();
        });
        setLayout(new BorderLayout(16, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
        setBackground(preview.getBackground());

        JButton back = new JButton("返回对局");
        back.addActionListener(event -> { if (onBack != null) onBack.run(); });
        JButton current = new JButton("查看当前棋谱");
        current.addActionListener(event -> refresh());
        JPanel top = new JPanel(new GridLayout(2, 2, 8, 6));
        top.setPreferredSize(new Dimension(0, 70));
        top.setOpaque(false);
        top.add(back);
        top.add(current);
        top.add(manage);
        top.add(save);


        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.add(preview, BorderLayout.NORTH);
        steps.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        steps.setForeground(new Color(117, 83, 51));

        add(left, BorderLayout.WEST);
        JPanel right = new JPanel(new BorderLayout(0, 10));
        right.setOpaque(false);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        title.setPreferredSize(new Dimension(0, 30));
        JPanel header = new JPanel(new BorderLayout(0, 10));
        header.setOpaque(false);
        header.add(top, BorderLayout.NORTH);
        header.add(title, BorderLayout.SOUTH);
        right.add(header, BorderLayout.NORTH);
        list.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 17));
        list.setBackground(new Color(255, 248, 228));
        list.setFixedCellHeight(32);
        list.setVisibleRowCount(12);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(event -> {
            int index = list.getSelectedIndex();
            if (!event.getValueIsAdjusting() && index >= 0) showStep(index);
        });
        right.add(new JScrollPane(list), BorderLayout.CENTER);
        add(right, BorderLayout.CENTER);

        JPanel controls = new JPanel(new BorderLayout(6, 0));
        controls.setOpaque(false);
        previous.addActionListener(event -> list.setSelectedIndex(list.getSelectedIndex() - 1));
        next.addActionListener(event -> list.setSelectedIndex(list.getSelectedIndex() + 1));
        progress.setPreferredSize(new Dimension(220, 32));
        progress.setHorizontalAlignment(SwingConstants.CENTER);
        controls.add(previous, BorderLayout.WEST);
        controls.add(progress);
        controls.add(next, BorderLayout.EAST);
        JPanel navigation = new JPanel(new BorderLayout(0, 6));
        navigation.setOpaque(false);
        navigation.add(steps, BorderLayout.NORTH);
        navigation.add(controls, BorderLayout.CENTER);
        left.add(navigation, BorderLayout.SOUTH);
    }

    public void setOnBack(Runnable action) { onBack = action; }

    public void refresh() {
        showGame(board, "当前对局");
    }

    public void showGame(Board game, String name) {
        displayedStep = 0;
        source = game;
        title.setText("棋谱回放 · " + name);
        title.setToolTipText(name);
        save.setEnabled(game == board);
        moves.clear();
        moves.addElement("开局");
        for (int step = 1; step <= game.getStep(); step++) {
            String line = step + ". " + game.getRecords(step);
            if (step == game.getStep() && game.isGameOver()) {
                line += "　【" + game.getResult() + "】";
            }
            moves.addElement(line);
        }
        if (game.isGameOver() && game.getStep() == 0) {
            moves.set(0, "开局　【" + game.getResult() + "】");
        }
        list.setSelectedIndex(0);
    }

    private void showStep(int index) {
        int total = source.getStep();
        GameSnapshot snapshot = source.getSnapshot(index == total ? source.getSnapshotCount() - 1 : index);
        preview.showSnapshot(snapshot, index == 0 ? null : source.recordedMoves().get(index - 1),
                index == 0 ? null : source.getSnapshot(index - 1), index > displayedStep);
        displayedStep = index;
        String status = snapshot.isGameOver() ? snapshot.getResult() :
                (snapshot.isRedTurn() ? "红方行棋" : "黑方行棋");
        steps.setText("第 " + index + " 步　·　共 " + total + " 步　·　剩余 " + (total - index) + " 步");
        progress.setText(status);
        previous.setEnabled(index > 0);
        next.setEnabled(index < total);
        list.ensureIndexIsVisible(index);
    }
}
