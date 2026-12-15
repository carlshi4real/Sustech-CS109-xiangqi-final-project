package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.GameArchive;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class ArchiveDialog extends JDialog {
    private final GameArchive archive;
    private final JTextField search = new JTextField(20);
    private final JLabel count = new JLabel();
    private final DefaultTableModel rows = new DefaultTableModel(new String[]{"棋谱名称", "保存时间", "总步数"}, 0) {
        @Override public Class<?> getColumnClass(int column) {
            return column == 2 ? Integer.class : String.class;
        }
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(rows);
    private String selected;
    private boolean preview;

    public ArchiveDialog(JFrame owner, GameArchive archive) {
        super(owner, "管理棋谱", true);
        this.archive = archive;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel panel = new JPanel(new BorderLayout(12, 16));
        panel.setBackground(new Color(255, 248, 228));
        panel.setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));
        setContentPane(panel);
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        count.setFont(new Font(Font.SERIF, Font.BOLD, 20));
        count.setForeground(new Color(120, 79, 45));
        header.add(count, BorderLayout.WEST);
        header.add(new JLabel("搜索棋谱", SwingConstants.RIGHT), BorderLayout.CENTER);
        header.add(search, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);
        table.setRowHeight(34);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getColumnModel().getColumn(2).setMaxWidth(85);
        table.getRowSorter().toggleSortOrder(1);
        table.getRowSorter().toggleSortOrder(1);
        table.setSelectionBackground(new Color(239, 218, 179));
        table.setSelectionForeground(Color.BLACK);
        table.setFillsViewportHeight(true);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        JButton replay = new JButton("回放");
        JButton restore = new JButton("恢复对局");
        JButton rename = new JButton("重命名");
        JButton delete = new JButton("删除");
        JButton close = new JButton("关闭");
        for (JButton button : new JButton[]{replay, restore, rename, delete}) {
            actions.add(button);
            button.setEnabled(false);
            table.getSelectionModel().addListSelectionListener(event ->
                    button.setEnabled(table.getSelectedRow() >= 0));
        }
        actions.add(close);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JPanel settings = new JPanel();
        settings.setOpaque(false);
        JCheckBox visuals = new JCheckBox("吃子与将军特效", EffectManager.visuals);
        JCheckBox sound = new JCheckBox("对局与回放音效", EffectManager.sound);
        JCheckBox full = new JCheckBox("全屏爆发", EffectManager.full);
        full.setEnabled(visuals.isSelected());
        visuals.addItemListener(event -> full.setEnabled(visuals.isSelected()));
        full.addActionListener(event -> EffectManager.setFull(full.isSelected()));
        java.awt.event.ActionListener update = event ->
                EffectManager.configure(visuals.isSelected(), sound.isSelected());
        visuals.addActionListener(update);
        sound.addActionListener(update);
        settings.add(visuals);
        settings.add(full);
        settings.add(sound);
        JCheckBox music = new JCheckBox("背景音乐", BackgroundMusic.enabled());
        music.addActionListener(event -> BackgroundMusic.setEnabled(music.isSelected()));
        settings.add(music);
        footer.add(settings, BorderLayout.NORTH);
        footer.add(actions, BorderLayout.SOUTH);
        panel.add(footer, BorderLayout.SOUTH);
        close.addActionListener(event -> dispose());
        replay.addActionListener(event -> choose(true));
        restore.addActionListener(event -> choose(false));
        rename.addActionListener(event -> renameGame());
        delete.addActionListener(event -> deleteGame());
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent event) { filter(); }
            public void removeUpdate(DocumentEvent event) { filter(); }
            public void changedUpdate(DocumentEvent event) { filter(); }
        });
        setSize(720, 480);
        setMinimumSize(new Dimension(610, 320));
        setLocationRelativeTo(owner);
        refresh(null);
    }

    private void filter() {
        var sorter = (javax.swing.table.TableRowSorter<?>) table.getRowSorter();
        sorter.setRowFilter(RowFilter.regexFilter("(?iu)" +
                java.util.regex.Pattern.quote(search.getText().strip()), 0));
        int total = table.getRowCount();
        count.setText(rows.getRowCount() == 0 ? "暂无棋谱" : "我的棋谱 · " + total + " 局");
        if (total > 0) table.setRowSelectionInterval(0, 0);
    }

    private void refresh(String preferred) {
        rows.setRowCount(0);
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
        try {
            for (String name : archive.names()) {
                rows.addRow(new Object[]{name.substring(0, name.length() - 3),
                        format.format(new Date(archive.savedAt(name))), archive.moveCount(name)});
            }
        } catch (IOException error) {
            JOptionPane.showMessageDialog(getOwner(), error.getMessage());
        }
        filter();
        for (int index = 0; index < table.getRowCount(); index++) {
            if ((table.getValueAt(index, 0) + ".xq").equals(preferred)) {
                table.setRowSelectionInterval(index, index);
                table.scrollRectToVisible(table.getCellRect(index, 0, true));
                break;
            }
        }
    }

    private String titleOfSelection() {
        return (String) rows.getValueAt(table.convertRowIndexToModel(table.getSelectedRow()), 0);
    }

    private void choose(boolean replay) {
        selected = titleOfSelection() + ".xq";
        preview = replay;
        dispose();
    }

    private void renameGame() {
        String title = titleOfSelection();
        String input = JOptionPane.showInputDialog(this, "新棋谱名称", title);
        if (input == null) return;
        try {
            String updated = archive.rename(title + ".xq", input);
            search.setText("");
            refresh(updated);
        } catch (IOException error) {
            JOptionPane.showMessageDialog(this, error.getMessage());
        }
    }

    private void deleteGame() {
        String title = titleOfSelection();
        if (JOptionPane.showConfirmDialog(this, "将「" + title + "」移到回收目录？",
                "删除棋谱", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            archive.remove(title + ".xq");
            refresh(null);
        } catch (IOException error) {
            JOptionPane.showMessageDialog(this, error.getMessage());
        }
    }

    public String selectedName() { return selected; }
    public boolean isPreview() { return preview; }
}
