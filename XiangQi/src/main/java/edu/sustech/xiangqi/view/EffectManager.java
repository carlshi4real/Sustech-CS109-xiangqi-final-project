package edu.sustech.xiangqi.view;

import javax.sound.sampled.*;
import javax.swing.Timer;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
    private boolean capture, check, checkPlayed;
    private volatile int generation;
    private int pendingAudio;

    boolean isPlaying() {
        // 将军光圈会持续闪动，只等一次性的动画和语音。
        return pendingAudio > 0 || (timer.isRunning() &&
                ((visuals && elapsedMillis() < delay() + InkBurst.DURATION)
                        || (sound && check && !checkPlayed)));
    }

    EffectManager(BoardPanel panel) {
        timer = new Timer(16, event -> {
            long elapsed = elapsedMillis();
            if (check && !checkPlayed && pendingAudio == 0 && elapsed >= delay() + InkBurst.IMPACT - 40) {
                checkPlayed = true;
                playAudio(() -> loadVoice("check.wav"));
            }
            panel.repaint();
            if (!panel.isShowing() || elapsed >= delay() + InkBurst.DURATION) {
                ((Timer) event.getSource()).setDelay(60);
                if (!panel.isShowing() || !check || (!visuals && (checkPlayed || !sound))) {
                    ((Timer) event.getSource()).stop();
                }
            }
        });
    }

    void stop() {
        timer.stop();
        generation++;
        pendingAudio = 0;
    }

    void land(boolean captured, boolean inCheck) {
        stop();
        capture = captured;
        check = inCheck;
        start = System.nanoTime();
        checkPlayed = false;
        // 原录音保留约 200 ms 前导，落子即启动，让起音与丝带一起进入。
        if (capture) playAudio(() -> loadVoice("capture.wav"));
        else if (!check) play(690);
        if ((visuals && (capture || check)) || (sound && check)) {
            timer.setDelay(16);
            timer.restart();
        }
    }

    private long elapsedMillis() {
        return (System.nanoTime() - start) / 1_000_000;
    }

    private int delay() { return capture && check ? InkBurst.DURATION : 0; }

    int haloAlpha() {
        return visuals && check && timer.isRunning()
                ? 95 + (int) (50 * Math.sin(elapsedMillis() * .006)) : 70;
    }

    void paint(Graphics2D graphics, int width, int height) {
        if (!visuals || !timer.isRunning()) return;
        long elapsed = elapsedMillis();
        boolean showingCheck = check && elapsed >= delay();
        long phase = showingCheck ? elapsed - delay() : elapsed;
        // 小范围模式只覆盖棋盘，不遮挡着法记录。
        int w = full ? width : Math.min(width, 488);
        int h = full ? height : Math.min(height, 540);
        Graphics2D layer = (Graphics2D) graphics.create(0, 0, w, h);
        InkBurst.paint(layer, w, h, showingCheck, phase);
        layer.dispose();
    }

    private static final AudioFormat FORMAT = new AudioFormat(22050, 16, 1, true, false);

    static byte[] loadVoice(String file) throws IOException, UnsupportedAudioFileException {
        var url = EffectManager.class.getResource(file);
        if (url == null) {
            Path path = Path.of("src/main/java/edu/sustech/xiangqi/view", file);
            if (!Files.exists(path)) path = Path.of("XiangQi").resolve(path);
            url = path.toUri().toURL();
        }
        try (AudioInputStream input = AudioSystem.getAudioInputStream(url)) {
            if (!FORMAT.matches(input.getFormat())) throw new IOException("人声音频格式不匹配");
            return input.readAllBytes();
        }
    }

    private void play(int frequency) {
        playAudio(() -> {
            int samples = 2200;
            byte[] pcm = new byte[samples * 2];
            for (int index = 0; index < samples; index++) {
                double time = index / 22050.0;
                double angle = 2 * Math.PI * frequency * time * (1 - time * .5);
                int value = (int) (7300 * Math.min(1, index / 32.0) * Math.exp(-6.0 * index / samples)
                        * (Math.sin(angle) + .35 * Math.sin(angle * 2.72)));
                pcm[index * 2] = (byte) value;
                pcm[index * 2 + 1] = (byte) (value >> 8);
            }
            return pcm;
        });
    }

    @FunctionalInterface
    private interface SoundSource {
        byte[] read() throws IOException, UnsupportedAudioFileException;
    }

    private void playAudio(SoundSource source) {
        if (!sound) return;
        int token = generation;
        pendingAudio++;
        Thread audio = new Thread(() -> {
            try {
                byte[] pcm = source.read();
                try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
                    line.open(FORMAT, 4096);
                    if (!sound || token != generation) return;
                    line.start();
                    // 切换回放步数或关闭音效时，及时丢弃上一手的声音。
                    for (int offset = 0; offset < pcm.length && sound && token == generation;) {
                        int written = line.write(pcm, offset, Math.min(1024, pcm.length - offset));
                        if (written <= 0) break;
                        offset += written;
                    }
                    if (sound && token == generation) line.drain();
                    else line.flush();
                }
            } catch (IOException | UnsupportedAudioFileException error) {
                System.err.println("人声音效加载失败：" + error.getMessage());
            } catch (LineUnavailableException | IllegalArgumentException | SecurityException ignored) {
                // 无音频设备时仍允许对局继续。
            } finally {
                java.awt.EventQueue.invokeLater(() -> {
                    if (token == generation) pendingAudio--;
                });
            }
        }, "xiangqi-audio");
        audio.setDaemon(true);
        audio.start();
    }
}
