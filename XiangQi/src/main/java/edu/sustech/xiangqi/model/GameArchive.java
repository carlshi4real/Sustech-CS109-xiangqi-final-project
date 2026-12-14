package edu.sustech.xiangqi.model;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class GameArchive {
    private final Path directory;
    private final boolean guest;
    private Path activeSave;

    public void finishGame() {
        activeSave = null;
    }

    public GameArchive(String user) {
        guest = user == null;
        String folder = user == null ? "guest" :
                UUID.nameUUIDFromBytes(user.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
        directory = Path.of("saves", folder);
    }

    public List<String> names() throws IOException {
        if (Files.notExists(directory)) return List.of();
        try (var files = Files.list(directory)) {
            return files.map(path -> path.getFileName().toString())
                    .filter(name -> valid(name) && Files.isRegularFile(directory.resolve(name), LinkOption.NOFOLLOW_LINKS))
                    .sorted(Comparator.reverseOrder()).toList();
        }
    }

    private boolean valid(String name) {
        return name != null && name.matches("[\\p{L}\\p{N}_-][\\p{L}\\p{N} _-]{0,59}[.]xq");
    }

    private Path existing(String name) throws IOException {
        if (!valid(name) || !Files.isRegularFile(directory.resolve(name), LinkOption.NOFOLLOW_LINKS))
            throw new IOException("棋谱不存在或名称无效");
        return directory.resolve(name);
    }

    public String rename(String name, String title) throws IOException {
        String target = title.strip() + ".xq";
        if (!valid(target)) throw new IOException("请输入 1–60 个文字、数字、空格、下划线或短横线");
        Path source = existing(name);
        if (!name.equals(target)) {
            try {
                Files.move(source, directory.resolve(target));
                if (source.equals(activeSave)) finishGame();
            } catch (FileAlreadyExistsException error) {
                throw new IOException("已有同名棋谱，请换一个名称");
            }
        }
        return target;
    }

    public void remove(String name) throws IOException {
        Path source = existing(name);
        Path trash = directory.resolve(".trash");
        Files.createDirectories(trash);
        Files.move(source, trash.resolve(UUID.randomUUID() + "-" + name));
        if (source.equals(activeSave)) finishGame();
    }

    public Integer moveCount(String name) {
        try {
            Path file = existing(name);
            if (Files.size(file) > 1000000) return null;
            // XQ1 首行和 END 结局行不计入着法。
            List<String> lines = Files.readAllLines(file);
            if (lines.size() < 2 || !"XQ1".equals(lines.get(0))
                    || !lines.get(lines.size() - 1).startsWith("END:")) return null;
            return lines.size() - 2;
        } catch (IOException error) {
            return null;
        }
    }

    public long savedAt(String name) throws IOException {
        return Files.getLastModifiedTime(existing(name)).toMillis();
    }

    public void save(Board board) throws IOException {
        if (board.getSnapshotCount() <= 1) {
            if (activeSave != null) remove(activeSave.getFileName().toString());
            return;
        }
        Files.createDirectories(directory);
        List<String> lines = new ArrayList<>();
        lines.add("XQ1");
        for (Move move : board.recordedMoves()) lines.add(move.toUci());
        lines.add("END:" + board.getResult());
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS"));
        Path temp = Files.createTempFile(directory, "game", ".tmp");
        try {
            Files.write(temp, lines);
            if (activeSave == null) {
                Path target = directory.resolve(stamp + ".xq");
                for (int i = 1; Files.exists(target); i++) target = directory.resolve(stamp + "-" + i + ".xq");
                Files.move(temp, target);
                if (guest) activeSave = target;
            } else {
                try {
                    Files.move(temp, activeSave, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temp, activeSave, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public ArrayList<GameSnapshot> read(String name) throws IOException {
        return readBoard(name).getHistorySnapshots();
    }

    public Board readBoard(String name) throws IOException {
        Path file = existing(name);
        if (Files.size(file) > 1000000) throw new IOException("棋谱过大");
        List<String> lines = Files.readAllLines(file);
        if (lines.size() < 2 || !"XQ1".equals(lines.get(0))) throw new IOException("无效棋谱");
        Board replay = new Board();
        for (String move : lines.subList(1, lines.size() - 1)) {
            if (!move.matches("[a-i][0-9][a-i][0-9]") ||
                    !replay.tryMove('9' - move.charAt(1), move.charAt(0) - 'a',
                            '9' - move.charAt(3), move.charAt(2) - 'a')) {
                throw new IOException("棋谱含非法走法");
            }
        }
        String end = lines.get(lines.size() - 1);
        if (end.endsWith("对方认输")) replay.resign();
        if (end.equals("END:双方同意和棋")) replay.agreeDraw();
        if (!end.equals("END:" + replay.getResult())) throw new IOException("棋谱结局不符");
        return replay;
    }
}
