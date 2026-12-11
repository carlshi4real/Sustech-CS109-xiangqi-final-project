package edu.sustech.xiangqi.ai;

import edu.sustech.xiangqi.model.Board;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;

// AI-assisted：读取训练权重，用普通循环完成 1261→32→1 的神经网络推理。
// 评分统一为红方视角；加载失败时使用原 Evaluator。
public class NeuralEvaluator extends Evaluator {
    private static final int INPUT_SIZE = 1261;
    private static final int HIDDEN_SIZE = 32;
    private final double[][] w1 = new double[INPUT_SIZE][HIDDEN_SIZE];
    private final double[] b1 = new double[HIDDEN_SIZE];
    private final double[] w2 = new double[HIDDEN_SIZE];
    private double b2;
    private boolean modelLoaded;
    private final BoardEncoder encoder = new BoardEncoder();

    public NeuralEvaluator() {
        this(defaultModelFile());
    }

    public NeuralEvaluator(File file) {
        modelLoaded = load(file);
        if (modelLoaded) {
            System.out.println("AI 已加载自己的训练模型：" + file.getAbsolutePath());
        } else {
            System.err.println("AI 模型不可用，使用原手工评分：" + file.getAbsolutePath());
        }
    }

    private static File defaultModelFile() {
        // IDEA 以 XiangQi 为工作目录，或从仓库根目录启动，均可找到模型。
        File file = new File("models-v2/weights.txt");
        if (file.isFile()) {
            return file;
        }
        return new File("XiangQi/models-v2/weights.txt");
    }

    private boolean load(File file) {
        // AI-assisted：自动关闭文件，并拒绝格式错误、缺少数据或非有限数值的权重。
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            if (!"XIANGQI_MLP_V1".equals(reader.readLine())
                    || !"1261 32 1000".equals(reader.readLine())) {
                return false;
            }
            for (int i = 0; i < INPUT_SIZE; i++) {
                for (int j = 0; j < HIDDEN_SIZE; j++) {
                    String line = reader.readLine();
                    if (line == null) return false;
                    w1[i][j] = Double.parseDouble(line);
                    if (!Double.isFinite(w1[i][j])) return false;
                }
            }
            for (int j = 0; j < HIDDEN_SIZE; j++) {
                String line = reader.readLine();
                if (line == null) return false;
                b1[j] = Double.parseDouble(line);
                if (!Double.isFinite(b1[j])) return false;
            }
            for (int j = 0; j < HIDDEN_SIZE; j++) {
                String line = reader.readLine();
                if (line == null) return false;
                w2[j] = Double.parseDouble(line);
                if (!Double.isFinite(w2[j])) return false;
            }
            String line = reader.readLine();
            if (line == null) return false;
            b2 = Double.parseDouble(line);
            return Double.isFinite(b2) && reader.readLine() == null;
        } catch (IOException | NumberFormatException error) {
            System.err.println("模型读取失败：" + error.getMessage());
            return false;
        }
    }

    public boolean isModelLoaded() {
        return modelLoaded;
    }

    // 包内可见，供 Java/Python 预测一致性检查使用。
    double predict(double[] input) {
        double[] hidden = b1.clone();
        for (int i = 0; i < INPUT_SIZE; i++) {
            // 棋盘编码大部分为 0，跳过可避免不必要的乘法。
            if (input[i] == 0) continue;
            for (int j = 0; j < HIDDEN_SIZE; j++) {
                hidden[j] += input[i] * w1[i][j];
            }
        }
        double output = b2;
        for (int j = 0; j < HIDDEN_SIZE; j++) {
            output += Math.tanh(hidden[j]) * w2[j];
        }
        return output * 1000;
    }

    @Override
    public int evaluate(Board board) {
        if (!modelLoaded) {
            return super.evaluate(board);
        }
        double score = predict(encoder.encode(board));
        // 普通评分不能超过 SearchAi 的确定胜负分数 ±1000000。
        return (int) Math.round(Math.max(-999999, Math.min(999999, score)));
    }
}
