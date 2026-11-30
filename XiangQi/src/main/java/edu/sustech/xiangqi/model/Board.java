package edu.sustech.xiangqi.model;

// 保存棋盘数据，并统一检查和执行移动

public class Board {
    // 定义棋盘大小
    public static final int ROWS = 10;
    public static final int COLS = 9;

    // 存储棋子位置
    private final Piece[][] pieces = new Piece[ROWS][COLS];
    private boolean redTurn = true;

    public Board() {
        initializePieces();
    }
    public boolean isRedTurn() {
        return redTurn;
    }

    //实时记录帅的位置来判断将军
    private int redGeneralRow = 9;
    private int redGeneralCol = 4;
    private int blackGeneralRow = 0;
    private int blackGeneralCol = 4;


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

    public boolean tryMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (!isInside(fromRow, fromCol) || !isInside(toRow, toCol)) {
            return false;
        }
        if (fromRow == toRow && fromCol == toCol) {
            return false;
        }

        Piece piece = getPieceAt(fromRow, fromCol);
        if (piece == null) {
            return false;
        }
        Piece target = getPieceAt(toRow, toCol);

        // TODO: 加入回合检查，只允许当前一方移动自己的棋子，已完成
        if (piece.isRed() != redTurn) {
            return false;
        }



        // TODO: 区分己方占用与敌方棋子，并实现吃子
        if (target != null && target.isRed() == piece.isRed()) {
            return false;
        }

        if (!piece.canMove(this, fromRow, fromCol, toRow, toCol)) {
            return false;
        }



        pieces[fromRow][fromCol] = null;
        pieces[toRow][toCol] = piece;
        // TODO: 检查走完后己方将帅是否安全
        int oldRedRow = redGeneralRow;
        int oldRedCol = redGeneralCol;
        int oldBlackRow = blackGeneralRow;
        int oldBlackCol = blackGeneralCol;

        if(piece instanceof GeneralPiece){
            if (piece.isRed()) {
                redGeneralRow = toRow;
                redGeneralCol = toCol;
            } else {
                blackGeneralRow = toRow;
                blackGeneralCol = toCol;
            }
        }

        pieces[toRow][toCol] = piece;
        pieces[fromRow][fromCol] = null;

        if (isInCheck(piece.isRed())) {
            // 恢复棋盘
            pieces[fromRow][fromCol] = piece;
            pieces[toRow][toCol] = target;

            // 恢复将帅坐标
            redGeneralRow = oldRedRow;
            redGeneralCol = oldRedCol;
            blackGeneralRow = oldBlackRow;
            blackGeneralCol = oldBlackCol;

            return false;
        }





        // TODO: 仅在成功移动后切换回合，并判断将军、胜负等状态
        redTurn = !redTurn;  //切换回合


        return true;
    }
    public boolean isInCheck(boolean isRed) {
        //将军则返回true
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
}
