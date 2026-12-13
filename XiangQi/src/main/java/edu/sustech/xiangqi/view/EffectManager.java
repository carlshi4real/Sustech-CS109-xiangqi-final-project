package edu.sustech.xiangqi.view;

import javax.sound.sampled.*;
import javax.swing.Timer;
import java.awt.*;
import java.util.prefs.Preferences;

final class EffectManager {
    private static final Preferences SETTINGS = Preferences.userNodeForPackage(EffectManager.class);
    static boolean visuals = SETTINGS.getBoolean("visuals", true);
    static boolean full = SETTINGS.getBoolean("full", true);

    static void setFull(boolean enabled) {
        full = enabled;
        SETTINGS.putBoolean("full", enabled);
    }
    static volatile boolean sound = SETTINGS.getBoolean("sound", true);

    static void configure(boolean effects, boolean audio) {
        visuals = effects;
        sound = audio;
        SETTINGS.putBoolean("visuals", effects);
        SETTINGS.putBoolean("sound", audio);
    }

    private final Timer timer;
    private long start;
    private int centerX, centerY;
    private boolean capture, check, drumPlayed;
    private volatile int generation;

    EffectManager(BoardPanel panel) {
        timer = new Timer(16, event -> {
            long elapsed = elapsedMillis();
            if (check && !drumPlayed && elapsed >= delay()) {
                drumPlayed = true;
                play(105);
            }
            panel.repaint();
            if (!panel.isShowing() || elapsed >= (check ? delay() + 700 : 420)) {
                ((Timer) event.getSource()).setDelay(60);
                if (!panel.isShowing() || !check || !visuals) stop();
            }
        });
    }

    void stop() {
        timer.stop();
        generation++;
    }

    void land(int column, int row, boolean captured, boolean inCheck) {
        stop();
        centerX = column;
        centerY = row;
        capture = captured;
        check = inCheck;
        start = System.nanoTime();
        drumPlayed = false;
        if (capture || !check) play(capture ? 420 : 690);
        if ((visuals && (capture || check)) || (sound && check)) {
            timer.setDelay(16);
            timer.restart();
        }
    }

    private long elapsedMillis() {
        return (System.nanoTime() - start) / 1_000_000;
    }

    private int delay() { return capture ? 240 : 0; }

    int haloAlpha() {
        return visuals && check && timer.isRunning()
                ? 95 + (int) (50 * Math.sin(elapsedMillis() * .006)) : 70;
    }

    void paint(Graphics2D graphics, int width, int height) {
        if (!visuals || !timer.isRunning()) return;
        if (!full || !InkBurst.ready()) {
            paintLocal(graphics, 244, 270);
            return;
        }
        InkBurst.paint(graphics, width, height, centerX, centerY, capture, check,
                elapsedMillis(), delay());
    }

    private void paintLocal(Graphics2D graphics, int middleX, int middleY) {
        if (!visuals || !timer.isRunning()) return;
        long elapsed = elapsedMillis();
        Graphics2D layer = (Graphics2D) graphics.create();
        if (capture && elapsed < 270) {
            double progress = elapsed / 270.0;
            layer.setComposite(AlphaComposite.SrcOver.derive((float) (1 - progress)));
            int radius = 19 + (int) (38 * Math.sqrt(progress));
            layer.setColor(new Color(255, 192, 47));
            layer.setStroke(new BasicStroke(4));
            layer.drawOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
            layer.setColor(new Color(84, 44, 19));
            for (int index = 0; index < 13; index++) {
                double angle = index * 2.4;
                double distance = 18 + progress * (28 + index % 4 * 8);
                layer.fillOval(centerX + (int) (distance * Math.cos(angle)),
                        centerY + (int) (distance * Math.sin(angle)), 3 + index % 4, 4);
            }
        }
        double phase = (elapsed - delay()) / 700.0;
        if (check && phase >= 0 && phase < 1) {
            layer.translate(middleX, middleY);
            layer.rotate(-.055);
            double scale = 1 + .45 * Math.pow(Math.max(0, 1 - phase * 5), 2);
            layer.scale(scale, scale);
            layer.setComposite(AlphaComposite.SrcOver.derive((float) Math.min(1, (1 - phase) * 3)));
            layer.setPaint(new RadialGradientPaint(0, 0, 119, new float[]{0, 1},
                    new Color[]{new Color(132, 13, 8, 165), new Color(145, 22, 8, 0)}));
            layer.fillOval(-120, -75, 240, 150);
            layer.setColor(new Color(255, 239, 196, 235));
            layer.fillRoundRect(-75, -39, 150, 78, 12, 12);
            layer.setColor(new Color(169, 26, 15));
            layer.setStroke(new BasicStroke(4));
            layer.drawRoundRect(-73, -37, 146, 74, 10, 10);
            layer.setFont(new Font(Font.SERIF, Font.BOLD, 55));
            FontMetrics metrics = layer.getFontMetrics();
            layer.drawString("将军", -metrics.stringWidth("将军") / 2,
                    (metrics.getAscent() - metrics.getDescent()) / 2);
        }
        layer.dispose();
    }

    private void play(int frequency) {
        if (!sound) return;
        int token = generation;
        Thread audio = new Thread(() -> {
            AudioFormat format = new AudioFormat(22050, 16, 1, true, false);
            int samples = frequency == 105 ? 6600 : 2200;
            byte[] pcm = new byte[samples * 2];
            for (int index = 0; index < samples; index++) {
                double time = index / 22050.0;
                double angle = 2 * Math.PI * frequency * time * (1 - time * .5);
                int value = (int) (9000 * Math.exp(-6.0 * index / samples)
                        * (Math.sin(angle) + .35 * Math.sin(angle * 2.72)));
                pcm[index * 2] = (byte) value;
                pcm[index * 2 + 1] = (byte) (value >> 8);
            }
            try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
                line.open(format);
                if (!sound || token != generation) return;
                line.start();
                line.write(pcm, 0, pcm.length);
                line.drain();
            } catch (LineUnavailableException | IllegalArgumentException | SecurityException ignored) {
                return;
            }
        }, "xiangqi-audio");
        audio.setDaemon(true);
        audio.start();
    }
}
