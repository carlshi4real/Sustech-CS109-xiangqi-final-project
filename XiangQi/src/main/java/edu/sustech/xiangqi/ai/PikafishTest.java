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
import java.util.ArrayList;
import java.util.Random;
import java.util.Arrays;
import java.util.HashSet;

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
            writer.write("setoption name Threads value 1\n");
            writer.write("setoption name Hash value 16\n");
            writer.write("setoption name MultiPV value 1\n");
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

            Random random = new Random(20261211);
            int maxSteps = 100;
            int gameCount = 60;
            HashSet<String> savedPositions = new HashSet<>();
            BoardEncoder encoder = new BoardEncoder();


            File dataFile = new File("training-guided.csv");
            BufferedWriter dataWriter = new BufferedWriter(
                    new FileWriter(dataFile)
            );

            int sampleCount = 0;
            // AI-assisted：循环共用一个文件，异常或提前返回时也关闭它。
            try {
                // AI-assisted：保留整局编号，训练时按局分组，避免数据泄漏。
                dataWriter.write("game_id,step");
                for (int i = 0; i < 1261; i++) {
                    dataWriter.write(",x" + i);
                }
                dataWriter.write(",red_score_cp");
                dataWriter.newLine();
                for (int game = 1; game <= gameCount; game++) {
                    Board board = new Board();
                    String positionCommand = "position startpos moves";
                    String suggestedMove = "";
                    writer.write("ucinewgame\n");
                    writer.write("isready\n");
                    writer.flush();
                    while ((line = reader.readLine()) != null
                            && !line.equals("readyok")) {
                        // 等待新一局准备完成。
                    }
                    if (line == null) {
                        System.out.println("引擎退出，停止采样。");
                        return;
                    }
                    System.out.println("开始第 " + game + "/" + gameCount + " 局");
                    // AI-assisted：混合引擎建议与随机走法，最多采样 100 步。
                    for (int step = 0; step < maxSteps; step++) {
                        if (board.isGameOver()) {
                            break;
                        }
                        ArrayList<Move> legalMoves = board.getLegalMoves();
                        if (legalMoves.isEmpty()) {
                            break;
                        }
                        Move move = legalMoves.get(random.nextInt(legalMoves.size()));
                        // AI-assisted：开局先随机六步增加变化；之后八成参考引擎，二成随机。
                        // 引擎建议必须仍通过自己的合法走法检查。
                        if (step >= 6 && random.nextDouble() < 0.8) {
                            for (Move candidate : legalMoves) {
                                if (candidate.toUci().equals(suggestedMove)) {
                                    move = candidate;
                                    break;
                                }
                            }
                        }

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
                        if (board.isGameOver()) {
                            System.out.println("对局结束，停止采样：" + board.getResult());
                            break;
                        }


                        // AI-assisted：让 Pikafish 分析与 Java 棋盘相同的局面
                        System.out.println("发送的局面命令：" + positionCommand);

                        writer.write(positionCommand + "\n");
                        writer.write("go depth 10\n");
                        writer.flush();

                        // 4. 读取搜索结果
                        int engineScore = 0;
                        boolean hasScore = false;
                        boolean finished = false;
                        suggestedMove = "";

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
                                String[] bestParts = line.trim().split("\\s+");
                                if (bestParts.length >= 2) {
                                    suggestedMove = bestParts[1];
                                }
                                finished = true;
                                break;
                            }

                            line = reader.readLine();
                        }

                        if (!finished) {
                            System.out.println("引擎提前退出，停止采样。");
                            return;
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
                            double[] input = encoder.encode(board);
                            // 同一完整局面（包括回合）只保存一次。
                            if (!savedPositions.add(Arrays.toString(input))) {
                                continue;
                            }


                            System.out.println("输入长度：" + input.length);
                            System.out.println("回合标记：" + input[1260]);

                            // AI-assisted：将棋盘编码和红方视角评分保存为一行数据
                            dataWriter.write(game + "," + (step + 1) + ",");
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