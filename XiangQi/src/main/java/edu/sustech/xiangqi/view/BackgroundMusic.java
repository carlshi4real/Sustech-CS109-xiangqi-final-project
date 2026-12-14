package edu.sustech.xiangqi.view;

import javax.sound.sampled.*;
import java.io.IOException;
import java.net.URL;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.prefs.Preferences;

public final class BackgroundMusic {
    private static final Preferences SETTINGS = Preferences.userNodeForPackage(BackgroundMusic.class);
    private static final ExecutorService PLAYER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "xiangqi-music");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile int generation;

    private BackgroundMusic() {}

    public static boolean enabled() {
        return SETTINGS.getBoolean("backgroundMusic", true);
    }

    public static void setEnabled(boolean enabled) {
        SETTINGS.putBoolean("backgroundMusic", enabled);
        start();
    }

    public static synchronized void start() {
        int token = ++generation;
        if (enabled()) PLAYER.execute(() -> loop(token));
    }

    static URL track() throws IOException {
        URL url = BackgroundMusic.class.getResource("background.wav");
        if (url != null) return url;
        Path file = Path.of("src/main/java/edu/sustech/xiangqi/view/background.wav");
        if (!Files.exists(file)) file = Path.of("XiangQi").resolve(file);
        return file.toUri().toURL();
    }

    // 分块读取，避免把整首音乐加载进内存。开关切换时先结束旧播放。
    private static void loop(int token) {
        try {
            URL url = track();
            AudioFormat format = AudioSystem.getAudioFileFormat(url).getFormat();
            try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
                line.open(format, 8192);
                line.start();
                byte[] buffer = new byte[4096];
                while (token == generation) {
                    try (AudioInputStream stream = AudioSystem.getAudioInputStream(url)) {
                        int count;
                        while (token == generation && (count = stream.read(buffer)) != -1) {
                            line.write(buffer, 0, count);
                        }
                    }
                }
                line.stop();
                line.flush();
            }
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException
                 | IllegalArgumentException | SecurityException error) {
            System.err.println("背景音乐无法播放：" + error.getMessage());
        }
    }
}
