package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.GameSnapshot;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.model.Move;
import edu.sustech.xiangqi.model.GeneralPiece;

import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.DefaultListModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JScrollPane;
import javax.swing.BorderFactory;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;

// 绘制棋盘、棋子和选中效果
public final class BoardPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int CELL_SIZE = 52;
    private static final int MARGIN = 36;
    private static final int PIECE_RADIUS = 21;
    private static final int HIT_RADIUS = 23;

    private final Board board;
    private GameSnapshot preview;
    private boolean replayLanding;
    private GameSnapshot beforePreview;
    private int highlightedRow = -1;
    private int highlightedCol = -1;
    private final boolean[][] targets = new boolean[Board.ROWS][Board.COLS];
    private Move lastMove;
    private Move hint;
    private long hintStart;
    private final javax.swing.Timer hintMotion = new javax.swing.Timer(24, event -> {
        if (hint == null || !isShowing()) {
            ((javax.swing.Timer) event.getSource()).stop();
            return;
        }
        repaint(screenX(hint.toCol()) - 32, screenY(hint.toRow()) - 84, 64, 116);
    });
    private final javax.swing.JButton hintButton = new javax.swing.JButton("提示");

    private final javax.swing.JButton drawButton = new javax.swing.JButton("求和");
    public javax.swing.JButton getDrawButton() { return drawButton; }
    private final javax.swing.JButton resignButton = new javax.swing.JButton("投降");
    public javax.swing.JButton getResignButton() { return resignButton; }
    public javax.swing.JButton getHintButton() { return hintButton; }

    public void showHint(Move move, boolean thinking) {
        hint = move;
        hintMotion.stop();
        if (move != null) {
            hintStart = System.nanoTime();
            hintMotion.start();
        }
        hintButton.setText(thinking ? "分析中…" : "提示");
        hintButton.setEnabled(!thinking && !board.isGameOver() && (board.getIfAiOff() || board.isRedTurn()));
        repaint();
    }
    private final EffectManager effects = new EffectManager(this);
    private boolean checked;
    private long moveDuration = 150_000_000L;
    private long moveStarted;
    private final JLabel playerLabel = new JLabel("玩家：游客模式", SwingConstants.CENTER);

    private final javax.swing.Timer motion = new javax.swing.Timer(16, event -> {
        if (System.nanoTime() - moveStarted >= moveDuration) {
            ((javax.swing.Timer) event.getSource()).stop();
            if (preview == null) finishMove();
            else if (replayLanding && isShowing()) {
                boolean captured = beforePreview.getPieceAt(lastMove.toRow(), lastMove.toCol()) != null;
                effects.land(captured, checked);
            }
        }
        repaint();
    });
    private static final Color JADE = new Color(0, 109, 99);

    private String aiDifficultyName = "困难";

    private final JLabel turnLabel = new JLabel("", SwingConstants.CENTER);
    private final DefaultListModel<String> recordModel = new DefaultListModel<>();
    private final JList<String> recordList = new JList<>(recordModel);

    public BoardPanel(Board board) {
        this(board, null);
    }

    BoardPanel(Board board, GameSnapshot preview) {
        this.board = board;
        this.preview = preview;
        setBackground(new Color(239, 218, 179));
        setLayout(null);
        if (preview == null) {
            createRecordPanel();
            refreshGameInfo();
        }
        setPreferredSize(new Dimension(
                MARGIN * 2 + CELL_SIZE * (Board.COLS - 1),
                MARGIN * 2 + CELL_SIZE * (Board.ROWS - 1)));
    }

    // 返回交叉点坐标
    public Point getIntersectionAt(int x, int y) {
        int col = (int) Math.round((x - MARGIN) / (double) CELL_SIZE);
        int row = (int) Math.round((y - MARGIN) / (double) CELL_SIZE);
        if (!board.isInside(row, col)) {
            return null;
        }

        int dx = x - screenX(col);
        int dy = y - screenY(row);
        if (dx * dx + dy * dy > HIT_RADIUS * HIT_RADIUS) {
            return null;
        }
        return new Point(col, row);
    }

    public void showSelection(int row, int col) {
        motion.stop();
        effects.stop();
        highlightedRow = row;
        highlightedCol = col;
        refreshGameInfo();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawBoard(g);
        drawHints(g);
        drawPieces(g);
        if (hint != null) drawSuggestion(g);
        if (motion.isRunning()) drawMovingPiece(g);

        g.dispose();
    }

    @Override
    protected void paintChildren(Graphics graphics) {
        super.paintChildren(graphics);
        effects.paint((Graphics2D) graphics, getWidth(), getHeight());
    }

    void stopReplay() {
        effects.stop();
        motion.stop();
        replayLanding = false;
    }

    void showSnapshot(GameSnapshot snapshot, Move move, GameSnapshot before, boolean forward) {
        stopReplay();
        replayLanding = forward && move != null;
        checked = move != null && Board.isTurnInCheck(snapshot);
        preview = snapshot;
        beforePreview = before;
        lastMove = move;
        animateLastMove();
        repaint();
    }

    private void drawBoard(Graphics2D g) {
        g.setColor(new Color(117, 83, 51));
        g.setStroke(new BasicStroke(1.5f));

        for (int row = 0; row < Board.ROWS; row++) {
            drawGridLine(g, row, 0, row, Board.COLS - 1);
        }
        for (int col = 0; col < Board.COLS; col++) {
            if (col == 0 || col == Board.COLS - 1) {
                drawGridLine(g, 0, col, Board.ROWS - 1, col);
            } else {
                drawGridLine(g, 0, col, 4, col);
                drawGridLine(g, 5, col, Board.ROWS - 1, col);
            }
        }

        // 上下九宫各有两条对角线。
        drawGridLine(g, 0, 3, 2, 5);
        drawGridLine(g, 0, 5, 2, 3);
        drawGridLine(g, 7, 3, 9, 5);
        drawGridLine(g, 7, 5, 9, 3);

        g.setFont(new Font(Font.SERIF, Font.BOLD, 23));
        int riverY = (screenY(4) + screenY(5)) / 2;
        drawCenteredText(g, "楚 河", screenX(2), riverY);
        drawCenteredText(g, "汉 界", screenX(6), riverY);

    }


    private void drawSuggestion(Graphics2D graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        int x = screenX(hint.fromCol()), y = screenY(hint.fromRow());
        // 起点保留细金圈，落点用浮动箭头区分，不覆盖棋子文字。
        g.setColor(new Color(185, 109, 0, 175));
        g.setStroke(new BasicStroke(5));
        g.drawOval(x - 24, y - 24, 48, 48);
        g.setColor(new Color(255, 229, 75));
        g.setStroke(new BasicStroke(3));
        g.drawOval(x - 24, y - 24, 48, 48);

        int tx = screenX(hint.toCol()), ty = screenY(hint.toRow());
        boolean occupied = board.getPieceAt(hint.toRow(), hint.toCol()) != null;
        int radius = occupied ? 24 : 9;
        g.setColor(new Color(255, 200, 0, 185));
        g.drawOval(tx - radius, ty - radius, 2 * radius, 2 * radius);

        double wave = (1 - Math.cos((System.nanoTime() - hintStart) * 2 * Math.PI / 1_150_000_000.0)) / 2;
        boolean compact = hint.toRow() == 0 || board.getPieceAt(hint.toRow() - 1, hint.toCol()) != null;
        double tip = compact ? ty - (occupied ? 12 : 7) - 5 * wave : ty - radius - 3 - 7 * wave;
        g.translate(tx, tip);
        if (compact) g.scale(.88, hint.toRow() == 0 ? .48 : .59);
        java.awt.Polygon arrow = new java.awt.Polygon(
                new int[]{-4, 4, 4, 11, 0, -11, -4},
                new int[]{-34, -34, -12, -12, 0, -12, -12}, 7);
        // 半透明外缘逐层收紧，让中心保持清晰。
        for (int width = 24; width >= 2; width -= 2) {
            g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(255, 231, 124, (26 - width) * 2));
            g.draw(arrow);
        }
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(168, 106, 20, 165));
        g.draw(arrow);
        g.setPaint(new java.awt.GradientPaint(0, -34, new Color(255, 252, 212, 225),
                0, 0, new Color(255, 208, 76, 240)));
        g.fill(arrow);
        g.dispose();
    }

    private void drawHints(Graphics2D graphics) {
        if (lastMove != null) {
            int startX = screenX(lastMove.fromCol());
            int startY = screenY(lastMove.fromRow());
            graphics.setColor(new Color(169, 93, 5));
            graphics.setStroke(new BasicStroke(3));
            graphics.drawOval(startX - 10, startY - 10, 20, 20);
            graphics.drawOval(screenX(lastMove.toCol()) - 24, screenY(lastMove.toRow()) - 24, 48, 48);
        }
        if (highlightedRow < 0) return;
        for (int row = 0; row < Board.ROWS; row++) {
            for (int col = 0; col < Board.COLS; col++) {
                if (!targets[row][col]) continue;
                int centerX = screenX(col);
                int centerY = screenY(row);
                if (board.getPieceAt(row, col) == null) {
                    graphics.setColor(JADE);
                    graphics.fillOval(centerX - 6, centerY - 6, 12, 12);
                } else {
                    graphics.setColor(new Color(204, 38, 26));
                    graphics.setStroke(new BasicStroke(3));
                    graphics.drawOval(centerX - 24, centerY - 24, 48, 48);
                }
            }
        }
    }

    public boolean isMovePlaying() {
        return motion.isRunning() || effects.isPlaying();
    }

    private void finishMove() {
        Piece captured = board.getSnapshot(board.getSnapshotCount() - 2)
                .getPieceAt(lastMove.toRow(), lastMove.toCol());
        effects.land(captured != null, checked);
    }

    public void animateLastMove() {
        if (lastMove == null) return;
        double distance = Math.hypot(lastMove.toRow() - lastMove.fromRow(), lastMove.toCol() - lastMove.fromCol());
        moveDuration = (long) (Math.min(205, 106 + 14 * distance) * 1_000_000);
        moveStarted = System.nanoTime();
        motion.restart();
        repaint();
    }

    private void drawMovingPiece(Graphics2D graphics) {
        double fraction = Math.min(1.0, (System.nanoTime() - moveStarted) / (double) moveDuration);
        double progress = fraction * fraction * (3 - 2 * fraction);
        int startX = screenX(lastMove.fromCol());
        int startY = screenY(lastMove.fromRow());
        int centerX = startX + (int) Math.round((screenX(lastMove.toCol()) - startX) * progress);
        int centerY = startY + (int) Math.round((screenY(lastMove.toRow()) - startY) * progress);
        Piece moving = preview == null ? board.getPieceAt(lastMove.toRow(), lastMove.toCol())
                : preview.getPieceAt(lastMove.toRow(), lastMove.toCol());
        drawPiece(graphics, moving, centerX, centerY);
    }

    private void drawPieces(Graphics2D g) {
        for (int row = 0; row < Board.ROWS; row++) {
            for (int col = 0; col < Board.COLS; col++) {
                Piece piece = preview == null ? board.getPieceAt(row, col) : preview.getPieceAt(row, col);
                if (motion.isRunning() && row == lastMove.toRow() && col == lastMove.toCol()) {
                    GameSnapshot before = preview == null ? board.getSnapshot(board.getSnapshotCount() - 2) : beforePreview;
                    piece = before.getPieceAt(row, col);
                    if (piece != null && EffectManager.visuals) {
                        double scale = Math.min(1, Math.max(0, (moveDuration - (System.nanoTime() - moveStarted)) / 85000000.0));
                        if (scale > 0) {
                            Graphics2D fading = (Graphics2D) g.create();
                            fading.translate(screenX(col), screenY(row));
                            fading.scale(scale, scale);
                            fading.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) scale));
                            drawPiece(fading, piece, 0, 0);
                            fading.dispose();
                        }
                        continue;
                    }
                }
                if (piece == null) {
                    continue;
                }

                int x = screenX(col);
                int y = screenY(row);
                if (checked && piece instanceof GeneralPiece
                        && piece.isRed() == (preview == null ? board.isRedTurn() : preview.isRedTurn())) {
                    g.setColor(new Color(225, 30, 15, effects.haloAlpha()));
                    g.fillOval(x - 29, y - 29, 58, 58);
                    g.setColor(new Color(211, 25, 15));
                    g.setStroke(new BasicStroke(4));
                    g.drawOval(x - 24, y - 24, 48, 48);
                }
                if (row == highlightedRow && col == highlightedCol) {
                    g.setColor(JADE);
                    g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    for (int horizontal = -1; horizontal <= 1; horizontal += 2) {
                        for (int vertical = -1; vertical <= 1; vertical += 2) {
                            int cornerX = x + horizontal * 23;
                            int cornerY = y + vertical * 23;
                            g.drawLine(cornerX, cornerY, cornerX - horizontal * 10, cornerY);
                            g.drawLine(cornerX, cornerY, cornerX, cornerY - vertical * 10);
                        }
                    }
                }

                drawPiece(g, piece, x, y);
            }
        }
    }

    private void drawPiece(Graphics2D graphics, Piece piece, int centerX, int centerY) {
        int left = centerX - PIECE_RADIUS;
        int top = centerY - PIECE_RADIUS;
        int diameter = PIECE_RADIUS * 2;
        graphics.setColor(new Color(255, 248, 228));
        graphics.fillOval(left, top, diameter, diameter);
        graphics.setColor(new Color(120, 79, 45));
        graphics.setStroke(new BasicStroke(2));
        graphics.drawOval(left, top, diameter, diameter);
        graphics.setColor(piece.isRed() ? new Color(177, 43, 39) : new Color(43, 43, 43));
        graphics.setFont(new Font(Font.SERIF, Font.BOLD, 28));
        drawCenteredText(graphics, piece.getName(), centerX, centerY);
    }
    private final JLabel modeLabel = new JLabel();
    private final JPanel sidePanel = new JPanel(new BorderLayout(0, 10));

    public void setAiDifficultyName(String name) {
        aiDifficultyName = name;
        updateMode();
    }

    private void updateMode() {
        modeLabel.setText(board.getIfAiOff() ? "双人对局" : "人机 · " + aiDifficultyName);
        modeLabel.setForeground(board.getIfAiOff() ? new Color(117, 83, 51) : JADE);
    }

    void installControls(JPanel moves, JPanel opponent, JPanel session) {
        int width = getPreferredSize().width;
        int height = getPreferredSize().height;
        int margin = 16;
        int sideWidth = 424;
        int buttonHeight = 38;
        setPreferredSize(new Dimension(width + sideWidth + margin * 2, height + buttonHeight + 56));
        moves.setBounds(margin, height + 20, width - 2 * margin, buttonHeight);
        add(moves);
        sidePanel.setBounds(width + margin, margin, sideWidth, height - margin);
        session.setBounds(width + margin, height + 20, sideWidth, buttonHeight);
        add(session);

        JPanel settings = new JPanel(new BorderLayout(12, 0));
        settings.setOpaque(false);
        settings.setPreferredSize(new Dimension(sideWidth, buttonHeight));
        modeLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        modeLabel.setPreferredSize(new Dimension(116, buttonHeight));
        settings.add(modeLabel, BorderLayout.WEST);
        settings.add(opponent, BorderLayout.CENTER);
        sidePanel.add(settings, BorderLayout.SOUTH);
    }

    private void createRecordPanel() {
        Color paper = new Color(255, 248, 228);
        Color brown = new Color(120, 79, 45);

        // 右侧整体区域：使用 Swing 布局管理状态栏和棋谱列表。
        sidePanel.setOpaque(false);
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        turnLabel.setFont(new Font(Font.SERIF, Font.BOLD, 22));
        turnLabel.setPreferredSize(new Dimension(248, 40));
        turnLabel.setHorizontalAlignment(SwingConstants.LEFT);
        playerLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        header.add(turnLabel, BorderLayout.WEST);
        header.add(playerLabel, BorderLayout.CENTER);
        sidePanel.add(header, BorderLayout.NORTH);

        JPanel recordPanel = new JPanel(new BorderLayout());
        recordPanel.setBackground(paper);
        recordPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(brown, 2), "着法记录",
                javax.swing.border.TitledBorder.CENTER,
                javax.swing.border.TitledBorder.TOP,
                new Font(Font.SERIF, Font.BOLD, 22), brown));

        recordList.setBackground(paper);
        recordList.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
        recordList.setFixedCellHeight(32);
        recordList.setFocusable(false);
        recordList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, false, false);
                label.setHorizontalAlignment(SwingConstants.CENTER);
                int availableWidth = list.getVisibleRect().width
                        - label.getInsets().left - label.getInsets().right;
                Font font = list.getFont();
                while (availableWidth > 0 && font.getSize() > 11
                        && label.getFontMetrics(font).stringWidth(label.getText()) > availableWidth) {
                    font = font.deriveFont(font.getSize2D() - 1);
                }
                label.setFont(font);
                label.setForeground(index == recordModel.size() - 1
                        ? new Color(177, 43, 39) : brown);
                return label;
            }
        });

        JScrollPane scrollPane = new JScrollPane(recordList,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));
        scrollPane.setBackground(paper);
        scrollPane.getViewport().setBackground(paper);
        scrollPane.getVerticalScrollBar().setUnitIncrement(32);
        recordPanel.add(scrollPane, BorderLayout.CENTER);
        sidePanel.add(recordPanel, BorderLayout.CENTER);
        playerLabel.setFont(new Font(Font.SERIF, Font.BOLD, 16));
        playerLabel.setForeground(new Color(117, 83, 51));

        add(sidePanel);
    }

    public void refreshGameInfo() {
        updateMode();
        drawButton.setEnabled(board.getIfAiOff() && !board.isGameOver());
        resignButton.setEnabled(!board.isGameOver() && (board.getIfAiOff() || board.isRedTurn()));
        checked = board.isInCheck(board.isRedTurn());
        var moves = board.recordedMoves();
        lastMove = moves.isEmpty() ? null : moves.get(moves.size() - 1);
        if (board.isInside(highlightedRow, highlightedCol)) {
            for (int row = 0; row < Board.ROWS; row++) {
                for (int col = 0; col < Board.COLS; col++) {
                    targets[row][col] = board.isLegalMove(highlightedRow, highlightedCol, row, col);
                }
            }
        }
        if (board.isGameOver()) {
            turnLabel.setText(board.getResult());
            turnLabel.setForeground(Color.DARK_GRAY);
        } else {
            turnLabel.setText((board.isRedTurn() ? "红方行棋" : "黑方行棋") + (checked ? " · 被将军" : ""));
            turnLabel.setForeground(board.isRedTurn() ? Color.RED : Color.BLACK);
        }

        int total = board.getStep();
        boolean changed = recordModel.size() != Math.max(1, total);
        for (int i = 0; !changed && i < total; i++) {
            changed = !recordModel.get(i).equals((i + 1) + ". " + board.getRecords(i + 1));
        }
        if (total == 0) {
            changed = recordModel.size() != 1
                    || !"等待走棋...".equals(recordModel.get(0));
        }
        if (!changed) return;

        recordModel.clear();
        if (total == 0) {
            recordModel.addElement("等待走棋...");
        } else {
            for (int i = 1; i <= total; i++) {
                recordModel.addElement(i + ". " + board.getRecords(i));
            }
            recordList.ensureIndexIsVisible(total - 1);
        }
    }

    private void drawGridLine(Graphics2D g, int fromRow, int fromCol, int toRow, int toCol) {
        g.drawLine(screenX(fromCol), screenY(fromRow), screenX(toCol), screenY(toRow));
    }

    private void drawCenteredText(Graphics2D g, String text, int x, int y) {
        FontMetrics metrics = g.getFontMetrics();
        int baseline = y + (metrics.getAscent() - metrics.getDescent()) / 2;
        g.drawString(text, x - metrics.stringWidth(text) / 2, baseline);
    }
    public void setPlayerName(String name) {
        playerLabel.setText("玩家：" + (name == null || name.isBlank() ? "游客模式" : name));
        playerLabel.setToolTipText(playerLabel.getText());
    }
    private int screenX(int col) {
        return MARGIN + col * CELL_SIZE;
    }

    private int screenY(int row) {
        return MARGIN + row * CELL_SIZE;
    }
}
