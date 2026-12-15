package edu.sustech.xiangqi.model;


import java.util.ArrayList;//用来快照棋盘


// 保存棋盘数据，并统一检查和执行移动

public class Board {
    // 定义棋盘大小
    public static final int ROWS = 10;
    public static final int COLS = 9;
    private final ArrayList<recordStep> records = new ArrayList<>();
    // 存储棋子位置
    private final Piece[][] pieces = new Piece[ROWS][COLS];
    private boolean redTurn = true;
    private final ArrayList<GameSnapshot> history = new ArrayList<>();
    public Board() {
        initializePieces();
        recordSnapshot();
    }
    public boolean isRedTurn() {
        return redTurn;
    }

    //实时记录帅的位置来判断将军
    private int redGeneralRow = 9;
    private int redGeneralCol = 4;
    private int blackGeneralRow = 0;
    private int blackGeneralCol = 4;
    public boolean IfAiOff = true;

    private boolean gameOver = false;
    private String result = "";
    public boolean isGameOver() {
        return gameOver;
    }

    public String getResult() {
        return result;
    }
    public void setIfAiOff(boolean newStatue){
        IfAiOff = newStatue;
    }
    public boolean getIfAiOff(){
        return IfAiOff;
    }
    private void recordSnapshot() {
        GameSnapshot snapshot = new GameSnapshot(
                pieces,
                redTurn,
                redGeneralRow, redGeneralCol,
                blackGeneralRow, blackGeneralCol,
                gameOver, result
        );

        history.add(snapshot);
    }

    public void newGame() {
        // 清空棋盘
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                pieces[row][col] = null;
            }
        }


        // 重新摆放 32 枚棋子
        initializePieces();


        // 恢复红方先行
        redTurn = true;

        // 恢复将帅坐标
        redGeneralRow = 9;
        redGeneralCol = 4;
        blackGeneralRow = 0;
        blackGeneralCol = 4;

        // 清除对局结果
        gameOver = false;
        result = "";

        history.clear();
        records.clear();
        recordSnapshot();
    }
    private void initializePieces() {
        pieces[9][3] = new AdvisorPiece(true);
        pieces[9][4] = new GeneralPiece(true);
        pieces[0][4] = new GeneralPiece(false);
        pieces[9][5] = new AdvisorPiece(true);
        pieces[9][1] = new HorsePiece(true);
        pieces[9][7] = new HorsePiece(true);
        pieces[0][1] = new HorsePiece(false);
        pieces[0][7] = new HorsePiece(false);
        pieces[0][3] = new AdvisorPiece(false);
        pieces[0][5] = new AdvisorPiece(false);
        pieces[9][2] = new ElephantPiece(true);
        pieces[9][6] = new ElephantPiece(true);
        pieces[0][2] = new ElephantPiece(false);
        pieces[0][6] = new ElephantPiece(false);
        pieces[9][0] = new RookPiece(true);
        pieces[9][8] = new RookPiece(true);
        pieces[0][0] = new RookPiece(false);
        pieces[0][8] = new RookPiece(false);
        pieces[6][0] = new SoldierPiece(true);
        pieces[6][2] = new SoldierPiece(true);
        pieces[3][0] = new SoldierPiece(false);
        pieces[3][2] = new SoldierPiece(false);
        pieces[6][4] = new SoldierPiece(true);
        pieces[6][6] = new SoldierPiece(true);
        pieces[3][4] = new SoldierPiece(false);
        pieces[3][6] = new SoldierPiece(false);
        pieces[6][8] = new SoldierPiece(true);
        pieces[3][8] = new SoldierPiece(false);
        pieces[7][7] = new CannonPiece(true);
        pieces[7][1] = new CannonPiece(true);
        pieces[2][7] = new CannonPiece(false);
        pieces[2][1] = new CannonPiece(false);
    }

    public boolean isInside(int row, int col) {
        return row >= 0 && row < ROWS && col >= 0 && col < COLS;
    }

    public Piece getPieceAt(int row, int col) {
        if (!isInside(row, col)) {
            return null;        //终止方法
        }
        return pieces[row][col];
    }

    public boolean isLegalMove(
            int fromRow, int fromCol,
            int toRow, int toCol) {

        if (gameOver) {
            return false;
        }

        if (!isInside(fromRow, fromCol)
                || !isInside(toRow, toCol)) {
            return false;
        }

        if (fromRow == toRow && fromCol == toCol) {
            return false;
        }

        Piece piece = pieces[fromRow][fromCol];
        Piece target = pieces[toRow][toCol];

        if (piece == null || piece.isRed() != redTurn) {
            return false;
        }

        if (target != null && target.isRed() == piece.isRed()) {
            return false;
        }

        if (target instanceof GeneralPiece) {
            return false;
        }

        if (!piece.canMove(this, fromRow, fromCol, toRow, toCol)) {
            return false;
        }

        // 保存原来的将帅坐标
        int oldRedRow = redGeneralRow;
        int oldRedCol = redGeneralCol;
        int oldBlackRow = blackGeneralRow;
        int oldBlackCol = blackGeneralCol;

// 临时移动
        pieces[fromRow][fromCol] = null;
        pieces[toRow][toCol] = piece;

// 如果移动的是将帅，临时更新坐标
        if (piece instanceof GeneralPiece) {
            if (piece.isRed()) {
                redGeneralRow = toRow;
                redGeneralCol = toCol;
            } else {
                blackGeneralRow = toRow;
                blackGeneralCol = toCol;
            }
        }

// 保存检查结果
        boolean safe = !isInCheck(piece.isRed());

// 恢复棋盘，包括终点原来的棋子
        pieces[fromRow][fromCol] = piece;
        pieces[toRow][toCol] = target;

// 恢复将帅坐标
        redGeneralRow = oldRedRow;
        redGeneralCol = oldRedCol;
        blackGeneralRow = oldBlackRow;
        blackGeneralCol = oldBlackCol;

// 恢复完成后，才返回
        return safe;

    }
    public boolean tryMove(
            int fromRow, int fromCol,
            int toRow, int toCol) {


        // 先判断是否合法
        if (!isLegalMove(fromRow, fromCol, toRow, toCol)) {
            return false;
        }

        // 正式移动，终点原来的敌棋会被替换
        Piece piece = pieces[fromRow][fromCol];
        pieces[fromRow][fromCol] = null;
        pieces[toRow][toCol] = piece;

        // 正式更新将帅坐标
        if (piece instanceof GeneralPiece) {
            if (piece.isRed()) {
                redGeneralRow = toRow;
                redGeneralCol = toCol;
            } else {
                blackGeneralRow = toRow;
                blackGeneralCol = toCol;
            }
        }

        // 切换回合
        redTurn = !redTurn;

        // 检查下一方是否还有合法走法
        if (!hasLegalMove(redTurn)) {
            String winner = redTurn ? "黑方" : "红方";

            if (isInCheck(redTurn)) {
                result = winner + "获胜，对方被将死";
            } else {
                result = winner + "获胜，对方困毙";
            }

            gameOver = true;
        }

        // 保存正式走棋后的局面
        recordSnapshot();
        records.add(new recordStep(
                new Move(fromRow, fromCol, toRow, toCol), piece));

        return true;
    }
    public boolean isInCheck(boolean isRed) {
        //将军？则返回true
        // 1. 取得要检查的己方将帅坐标
        int generalRow = isRed ? redGeneralRow : blackGeneralRow;
        int generalCol = isRed ? redGeneralCol : blackGeneralCol;

        // 2. 检查将帅照面
        if (redGeneralCol == blackGeneralCol) {
            boolean blocked = false;

            for (int row = blackGeneralRow + 1;
                 row < redGeneralRow;
                 row++) {
                if (pieces[row][redGeneralCol] != null) {
                    blocked = true;
                    break;      //跳出for
                }
            }

            if (!blocked) {
                return true; // 同一列且中间没有棋子
            }
        }

        // 3. 遍历敌方棋子，检查能否攻击己方将帅
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                Piece enemy = pieces[row][col];

                if (enemy != null && enemy.isRed() != isRed) {
                    if (enemy.canMove(
                            this,
                            row, col,
                            generalRow, generalCol)) {
                        return true;
                    }
                }
            }
        }

        // 没有照面，也没有敌方棋子能攻击将帅
        return false;
    }
    public boolean hasLegalMove(boolean isred){
        //至少还有一步棋可以走？则返回true
        for(int fromRow=0;fromRow < ROWS;fromRow++){
            for(int fromCol = 0 ;fromCol< COLS;fromCol++){
                Piece piece = pieces[fromRow][fromCol];
                if(piece==null || piece.isRed() != isred){
                    continue;
                    //直接到下一个子
                }
                for (int toRow = 0; toRow < ROWS; toRow++) {
                    for (int toCol = 0; toCol < COLS; toCol++) {
                        // 排除原地移动
                        if (fromRow == toRow && fromCol == toCol) {
                            continue;
                        }
                        Piece target = pieces[toRow][toCol];
                        // 不能吃己方棋子
                        if (target != null && target.isRed() == isred) {
                            continue;
                        }
                        // 不能直接吃将帅
                        if (target instanceof GeneralPiece) {
                            continue;
                        }
                        // 必须符合这枚棋子的走法
                        if (!piece.canMove(this, fromRow, fromCol, toRow, toCol)) {
                            continue;
                        }
                        int oldRedRow = redGeneralRow;
                        int oldRedCol = redGeneralCol;
                        int oldBlackRow = blackGeneralRow;
                        int oldBlackCol = blackGeneralCol;

                        pieces[fromRow][fromCol] = null;
                        pieces[toRow][toCol] = piece;

                        if (piece instanceof GeneralPiece) {
                            if (isred) {
                                redGeneralRow = toRow;
                                redGeneralCol = toCol;
                            } else {
                                blackGeneralRow = toRow;
                                blackGeneralCol = toCol;
                            }
                        }
                        boolean safe = !isInCheck(isred);

                        pieces[fromRow][fromCol] = piece;
                        pieces[toRow][toCol] = target;

                        redGeneralRow = oldRedRow;
                        redGeneralCol = oldRedCol;
                        blackGeneralRow = oldBlackRow;
                        blackGeneralCol = oldBlackCol;

                        if (safe) {
                            return true;
                        }

                    }
                }
            }

        }
        return false;


    }
    public int getSnapshotCount() {
        return history.size();
    }
    public ArrayList<GameSnapshot> getHistorySnapshots() {
        return new ArrayList<>(history);
    }
    public GameSnapshot getSnapshot(int index) {
        return history.get(index);
    }
    public static boolean isTurnInCheck(GameSnapshot snapshot) {
        Board position = new Board();
        position.restoreSnapshot(snapshot);
        return position.isInCheck(position.isRedTurn());
    }

    private void restoreSnapshot(GameSnapshot snapshot) {
        // 恢复棋盘为输入board
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                pieces[row][col] = snapshot.getPieceAt(row, col);
            }
        }

        // 恢复回合
        redTurn = snapshot.isRedTurn();

        // 恢复将帅坐标
        redGeneralRow = snapshot.getRedGeneralRow();
        redGeneralCol = snapshot.getRedGeneralCol();
        blackGeneralRow = snapshot.getBlackGeneralRow();
        blackGeneralCol = snapshot.getBlackGeneralCol();

        // 恢复对局结果
        gameOver = snapshot.isGameOver();
        result = snapshot.getResult();
    }
    public boolean undoMove() {
        // 只有开局快照，没有棋可悔
        if (history.size() <= 1) {
            return false;
        }
        // AI-assisted：结束状态也会产生快照，只有回合变化才撤销走棋记录。
        GameSnapshot current = history.get(history.size() - 1);
        GameSnapshot before = history.get(history.size() - 2);
        if (current.isRedTurn() != before.isRedTurn() && !records.isEmpty()) {
            records.remove(records.size() - 1);
        }
        history.remove(history.size() - 1);
        // 恢复剩下的最后一份快照
        GameSnapshot previous = history.get(history.size() - 1);
        restoreSnapshot(previous);
        return true;
    }
    public boolean resign() {
        if (gameOver) {
            return false;
        }

        String winner = redTurn ? "黑方" : "红方";

        gameOver = true;
        result = winner + "获胜，对方认输";

        recordSnapshot();
        return true;
    }
    public void applyResult(String resultText) {
        if (resultText == null || resultText.isEmpty()) {
            return;
        }
        this.gameOver = true;
        this.result = resultText;
        // 同步到最新快照，保证回放/记录面板能读到结局
        if (!history.isEmpty()) {
            history.set(history.size() - 1, new GameSnapshot(
                    pieces, redTurn,
                    redGeneralRow, redGeneralCol,
                    blackGeneralRow, blackGeneralCol,
                    true, resultText));
        }
    }

    public boolean agreeDraw() {
        if (gameOver) {
            return false;
        }

        gameOver = true;
        result = "双方同意和棋";

        recordSnapshot();
        return true;
    }
    private boolean isSnapshotValid(GameSnapshot snapshot) {
        if (snapshot == null) {
            return false;
        }

        int redGeneralCount = 0;
        int blackGeneralCount = 0;
        //目前只检查将帅的数量和位置

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                Piece piece = snapshot.getPieceAt(row, col);

                if (piece instanceof GeneralPiece) {
                    if (piece.isRed()) {
                        redGeneralCount++;
                        if (row < 7 || row > 9 || col < 3 || col > 5) {
                            return false;
                        }

                        if (row != snapshot.getRedGeneralRow()
                                || col != snapshot.getRedGeneralCol()) {
                            return false;
                        }
                    } else {
                        blackGeneralCount++;
                        if (row < 0 || row > 2 || col < 3 || col > 5) {
                            return false;
                        }

                        if (row != snapshot.getBlackGeneralRow()
                                || col != snapshot.getBlackGeneralCol()) {
                            return false;
                        }
                    }
                }
            }
        }

        return redGeneralCount == 1 && blackGeneralCount == 1;
    }
    private boolean samePiece(Piece a, Piece b) {
        if (a == null || b == null) {
            return a == b;
        }

        return a.getClass() == b.getClass()
                && a.isRed() == b.isRed()
                && a.getName().equals(b.getName());
    }
    private boolean sameSnapshot(GameSnapshot a, GameSnapshot b) {
        if (a == null || b == null) {
            return false;
        }

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                if (!samePiece(
                        a.getPieceAt(row, col),
                        b.getPieceAt(row, col))) {
                    return false;
                }
            }
        }

        return a.isRedTurn() == b.isRedTurn()
                && a.getRedGeneralRow() == b.getRedGeneralRow()
                && a.getRedGeneralCol() == b.getRedGeneralCol()
                && a.getBlackGeneralRow() == b.getBlackGeneralRow()
                && a.getBlackGeneralCol() == b.getBlackGeneralCol()
                && a.isGameOver() == b.isGameOver()
                && a.getResult() != null
                && a.getResult().equals(b.getResult());
    }
    private boolean replayStep(Board temporary, GameSnapshot next) {
        if (next == null || temporary.isGameOver()) {
            return false;
        }

        int changedCount = 0;
        int fromRow = -1;
        int fromCol = -1;
        int toRow = -1;
        int toCol = -1;

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                Piece before = temporary.getPieceAt(row, col);
                Piece after = next.getPieceAt(row, col);

                if (samePiece(before, after)) {
                    continue;
                    //跳过循环
                }

                changedCount++;

                if (before != null && after == null) {
                    fromRow = row;
                    fromCol = col;
                } else if (after != null) {
                    toRow = row;
                    toCol = col;
                }
            }
        }

        if (changedCount == 2) {
            if (fromRow == -1 || toRow == -1) {
                return false;
            }

            return temporary.tryMove(fromRow, fromCol, toRow, toCol);
        }

        // 棋盘不变，只可能是认输或协议和棋
        if (changedCount == 0) {
            String resignationResult = temporary.isRedTurn()
                    ? "黑方获胜，对方认输"
                    : "红方获胜，对方认输";

            if (resignationResult.equals(next.getResult())) {
                return temporary.resign();
            }

            if ("双方同意和棋".equals(next.getResult())) {
                return temporary.agreeDraw();
            }
        }

        return false;
    }
    public boolean loadHistorySnapshots(
            ArrayList<GameSnapshot> snapshots) {

        if (snapshots == null || snapshots.isEmpty()) {
            return false;
        }

        // 所有验证都在临时棋盘上进行
        Board temporary = new Board();

        // 第一份必须是标准开局
        if (!sameSnapshot(
                temporary.getSnapshot(0),
                snapshots.get(0))) {
            return false;
        }

        for (int i = 1; i < snapshots.size(); i++) {
            GameSnapshot next = snapshots.get(i);

            if (!replayStep(temporary, next)) {
                return false;
            }

            GameSnapshot actual = temporary.getSnapshot(
                    temporary.getSnapshotCount() - 1
            );

            if (!sameSnapshot(actual, next)) {
                return false;
            }
        }

        // 全部通过，才更新正式对局
        GameSnapshot current = temporary.getSnapshot(
                temporary.getSnapshotCount() - 1
        );

        restoreSnapshot(current);

        history.clear();
        history.addAll(temporary.history);
        records.clear();
        records.addAll(temporary.records);

        return true;
    }
    public String getLastMoveText() {
        for (int i = history.size() - 1; i >= 1; i--) {
            GameSnapshot before = history.get(i - 1);
            GameSnapshot after = history.get(i);

            int fromRow = -1;
            int fromCol = -1;
            int toRow = -1;
            int toCol = -1;

            for (int row = 0; row < ROWS; row++) {
                for (int col = 0; col < COLS; col++) {
                    Piece oldPiece = before.getPieceAt(row, col);
                    Piece newPiece = after.getPieceAt(row, col);

                    if (samePiece(oldPiece, newPiece)) {
                        continue;
                    }

                    if (oldPiece != null && newPiece == null) {
                        fromRow = row;
                        fromCol = col;
                    } else if (newPiece != null) {
                        toRow = row;
                        toCol = col;
                    }
                }
            }

            if (fromRow != -1 && toRow != -1) {
                Piece moved = before.getPieceAt(fromRow, fromCol);
                String side = moved.isRed() ? "红方" : "黑方";
                Piece captured = before.getPieceAt(toRow, toCol);

                String text = side + moved.getName()
                        + "：(" + fromRow + ", " + fromCol + ")"
                        + " → (" + toRow + ", " + toCol + ")";

                if (captured != null) {
                    String capturedSide =
                            captured.isRed() ? "红方" : "黑方";

                    text += "，吃掉" + capturedSide + captured.getName();
                }

                return text;
            }
        }

        return "尚未走棋";
    }
    public ArrayList<Move> getLegalMoves() {
        ArrayList<Move> moves = new ArrayList<>();

        for (int fromRow = 0; fromRow < ROWS; fromRow++) {
            for (int fromCol = 0; fromCol < COLS; fromCol++) {
                Piece piece = pieces[fromRow][fromCol];

                // 跳过空位和非当前方棋子
                if (piece == null || piece.isRed() != redTurn) {
                    continue;
                }

                for (int toRow = 0; toRow < ROWS; toRow++) {
                    for (int toCol = 0; toCol < COLS; toCol++) {
                        if (isLegalMove(
                                fromRow, fromCol,
                                toRow, toCol)) {

                            moves.add(new Move(
                                    fromRow, fromCol,
                                    toRow, toCol
                            ));
                        }
                    }
                }
            }
        }

        return moves;
    }
    public Board copyForSearch() {
        Board copy = new Board();

        GameSnapshot current =
                history.get(history.size() - 1);

        copy.restoreSnapshot(current);

        copy.history.clear();
        copy.recordSnapshot();

        return copy;
    }

    public int getStep() {
        return records.size();
    }

    public String getRecords(int num) {
        if (num < 1 || num > records.size()) {
            return null;
        }
        recordStep step = records.get(num - 1);
        if (step == null) {
            return null;
        }
        String r = step.getRecord();
        return (r == null || r.isEmpty()) ? null : r;
    }
    public java.util.List<Move> recordedMoves() {
        return records.stream().map(recordStep::getMove).toList();
    }
}
