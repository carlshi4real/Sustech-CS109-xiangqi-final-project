package edu.sustech.xiangqi.model;

public class recordStep {
    private Move move;
    private Piece piece;
    private String record = "";
    public recordStep(Move move,Piece piece){
        this.move = move;
        this.piece = piece;
    }
    //棋子名称 + 原始竖线 + 移动方式 + 目标位置
    public String getHorizontalRecord(Move move) {
        String[] CHINESE_NUM = {"", "一", "二", "三", "四", "五", "六", "七", "八", "九"};
        String[] NUM = {"", "1", "2", "3", "4", "5", "6", "7", "8", "9"};


        // 计算列的差值（绝对值）
        int diff = Math.abs(move.fromCol() - move.toCol());
        // 如果差值为 0，说明没有横向移动，可以返回空或特殊处理
        if(move.fromRow()- move.toRow()==0) {
            if (diff == 0) {
                return "";
            } else if (move.toCol() < 1 || move.toCol() > 9) {
                return "";
            } else {
                if(piece.isRed()){
                    return CHINESE_NUM[move.fromCol()]+"平" + CHINESE_NUM[move.toCol()];
                }else{
                    return NUM[move.fromCol()]+"平" + NUM[move.toCol()];
                }
            }
        }else{
            return "";
        }

    }
    public String getVerticalRecord(Move move) {
        String[] CHINESE_NUM = {"", "一", "二", "三", "四", "五", "六", "七", "八", "九"};
        String[] NUM = {"", "1", "2", "3", "4", "5", "6", "7", "8", "9"};

        String[] dirs ={"进","退"};
        // 计算列的差值（绝对值）
        int diff = Math.abs(move.fromRow() - move.toRow());
        // 如果差值为 0，说明没有横向移动，可以返回空或特殊处理
        if(move.fromCol()- move.toCol()==0) {
            if (diff == 0) {
                return "";
            } else if (move.toRow() < 1 || move.toRow() > 9) {
                return "";
            } else{
                if(piece.isRed()){
                    return CHINESE_NUM[move.fromCol()]+"平" + CHINESE_NUM[move.toCol()];
                }else{
                    return NUM[move.fromCol()]+"平"+NUM[move.toCol()];
                }
            }
        }else{
            return "";
        }
    }
    public String getRecord(Piece piece,Move move){
        return piece.getName()+getHorizontalRecord(move)+getVerticalRecord(move);
    }
}
