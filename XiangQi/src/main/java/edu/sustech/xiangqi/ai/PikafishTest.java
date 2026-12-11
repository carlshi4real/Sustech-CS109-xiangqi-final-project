//ai generated

package edu.sustech.xiangqi.ai;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Move;
import java.io.FileWriter;

// AI-assisted：启动 Pikafish，通过 UCI 通信读取局面评分
public class PikafishTest {

    public static void main(String[] args) throws IOException {

        File folder = new File(
                "/Users/carlshi/Downloads/Pikafish.2026-09-06"
        );

        File engineFile = new File(
                folder, "Pikafish-MacOS-universal"
        );

        ProcessBuilder builder = new ProcessBuilder(
                engineFile.getAbsolutePath()
        );

        builder.directory(folder);
        builder.redirectErrorStream(true);

        Process engine = builder.start();

        try {
            BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(engine.getOutputStream())
            );

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(engine.getInputStream())
            );

            // 1. 发送 UCI 握手命令
            writer.write("uci\n");
            writer.flush();

            String line = reader.readLine();

            while (line != null) {
                System.out.println(line);

                if (line.equals("uciok")) {
                    break;
                }

                line = reader.readLine();
            }

            if (line == null) {
                System.out.println("引擎在握手完成前退出。");
                return;
            }

            // 2. 设置神经网络文件，等待引擎准备完成
            writer.write(
                    "setoption name EvalFile value pikafish.nnue\n"
            );
            writer.write("isready\n");
            writer.flush();

            line = reader.readLine();

            while (line != null) {
                System.out.println(line);

                if (line.equals("readyok")) {
                    break;
                }

                line = reader.readLine();
            }

            if (line == null) {
                System.out.println("引擎在准备完成前退出。");
                return;
            }

            // 3. 从标准开局开始，每走一步就分析并保存样本
            Board board = new Board();

            // 按顺序记录要走的两步棋
            Move[] moves = {
                    new Move(7, 1, 7, 4), // 红炮：b2e2
                    new Move(0, 1, 2, 2)  // 黑马：b9c7
            };

            String positionCommand = "position startpos moves";

            File dataFile = new File("training-data.csv");
            BufferedWriter dataWriter = new BufferedWriter(
                    new FileWriter(dataFile)
            );

            int sampleCount = 0;
            // AI-assisted：循环共用一个文件，异常或提前返回时也关闭它。
            try {
                for (Move move : moves) {

                    // 在自己的 Java 棋盘上执行这一步
                    boolean success = board.tryMove(
                            move.fromRow(),
                            move.fromCol(),
                            move.toRow(),
                            move.toCol()
                    );

                    if (!success) {
                        System.out.println("走法不合法：" + move.toUci());
                        return;
                    }

                    // 把同一步棋加入发给 Pikafish 的命令
                    positionCommand = positionCommand + " " + move.toUci();


                    // AI-assisted：让 Pikafish 分析与 Java 棋盘相同的局面
                    System.out.println("发送的局面命令：" + positionCommand);

                    writer.write(positionCommand + "\n");
                    writer.write("go depth 10\n");
                    writer.flush();

                    // 4. 读取搜索结果
                    int engineScore = 0;
                    boolean hasScore = false;
                    boolean finished = false;

                    line = reader.readLine();

                    while (line != null) {
                        System.out.println(line);

                        if (line.startsWith("info ")
                                && line.contains(" score ")) {

                            // 最新评分如果是将杀或边界值，
                            // 就不把之前的普通评分当作最终标签
                            hasScore = false;

                            boolean ordinaryScore =
                                    line.contains(" score cp ")
                                            && !line.contains("lowerbound")
                                            && !line.contains("upperbound");

                            if (ordinaryScore) {
                                String[] parts = line.trim().split("\\s+");

                                for (int i = 0; i < parts.length - 2; i++) {
                                    if (parts[i].equals("score")
                                            && parts[i + 1].equals("cp")) {

                                        engineScore = Integer.parseInt(
                                                parts[i + 2]
                                        );

                                        hasScore = true;
                                        break;
                                    }
                                }
                            }
                        }

                        if (line.startsWith("bestmove ")) {
                            finished = true;
                            break;
                        }

                        line = reader.readLine();
                    }

                    // 将当前行棋方视角的评分统一转换为红方视角
                    if (finished && hasScore) {
                        int redScore;

                        if (board.isRedTurn()) {
                            redScore = engineScore;
                        } else {
                            redScore = -engineScore;
                        }

                        System.out.println("引擎原始 cp 评分：" + engineScore);
                        System.out.println("红方视角 cp 评分：" + redScore);
                        BoardEncoder encoder = new BoardEncoder();
                        double[] input = encoder.encode(board);


                        System.out.println("输入长度：" + input.length);
                        System.out.println("回合标记：" + input[1260]);

                        // 红炮原来位于 (7, 1)，现在位于 (7, 4)
                        // 炮的红方通道编号为 5
                        int oldIndex = 5 * 90 + 7 * 9 + 1;
                        int newIndex = 5 * 90 + 7 * 9 + 4;

                        System.out.println("红炮原位置：" + input[oldIndex]);
                        System.out.println("红炮新位置：" + input[newIndex]);

                        // AI-assisted：将棋盘编码和红方视角评分保存为一行数据
                        for (int i = 0; i < input.length; i++) {
                            dataWriter.write(Double.toString(input[i]));
                            dataWriter.write(",");
                        }

                        // 最后一列保存评分
                        dataWriter.write(Integer.toString(redScore));
                        dataWriter.newLine();
                        dataWriter.flush();

                        sampleCount++;
                        System.out.println("已保存第 " + sampleCount + " 条样本");



                        System.out.println("样本已保存到：" + dataFile.getAbsolutePath());

                    } else {
                        System.out.println("本次没有取得可用的普通评分。");
                    }
                }

            } finally {
                dataWriter.close();
            }
            System.out.println("本次共保存 " + sampleCount + " 条样本");

            writer.write("quit\n");
            writer.flush();

        } finally {
            // 即使中途出错，也清理本次启动的引擎进程
            engine.destroy();
        }
    }
}