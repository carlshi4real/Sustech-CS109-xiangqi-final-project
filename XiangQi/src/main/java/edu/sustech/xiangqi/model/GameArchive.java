package edu.sustech.xiangqi.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class GameArchive {
    private final Path directory;
    private final boolean guest;
    private final boolean admin;
    private static final String[][] DEMOS = {
        {"演示01 开局 中炮跳马出车", "b2e2 b9c7 b0c2 h9g7 a0b0"},
        {"演示02 九宫 飞相补仕移帅", "c0e2 c9e7 d0e1 d9e8 e0d0"},
        {"演示03 兵卒 过河横走", "a3a4 i6i5 a4a5 i5i4 a5b5"},
        {"演示04 特效 隔炮吃马", "b2b9"},
        {"演示05 特效 中炮将军", "e3e4 e6e5 e4e5 a6a5 b2e2"},
        {"演示06 特效 炮打中卒带将", "b2e2 d9e8 e2e6"}
    };
    // 悔棋会回到原快照，同一步数的不同走法则是不同快照。
    private final Map<GameSnapshot, String> saved = new WeakHashMap<>();

    public void markSaved(Board board, String name) {
        saved.put(board.getSnapshot(board.getSnapshotCount() - 1), name);
    }

    public boolean needsSave(Board board) {
        if (guest || board.getSnapshotCount() <= 1) return false;
        String name = saved.get(board.getSnapshot(board.getSnapshotCount() - 1));
        return name == null || !Files.isRegularFile(directory.resolve(name), LinkOption.NOFOLLOW_LINKS);
    }

    public GameArchive(String user) {
        admin = "admin".equals(user);
        guest = user == null;
        String folder = user == null ? "guest" :
                UUID.nameUUIDFromBytes(user.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
        directory = Path.of("saves", folder);
    }

    public List<String> names() throws IOException {
        if (guest) return List.of();
        if (admin) installDemos();
        if (Files.notExists(directory)) return List.of();
        try (var files = Files.list(directory)) {
            return files.map(path -> path.getFileName().toString())
                    .filter(name -> valid(name) && Files.isRegularFile(directory.resolve(name), LinkOption.NOFOLLOW_LINKS))
                    .sorted(Comparator.reverseOrder()).toList();
        }
    }

    // 首次打开管理页时导入，不覆盖已有文件，也不重复创建改名或删除的棋谱。
    private void installDemos() throws IOException {
        Path marker = directory.resolve(".demos-v1");
        if (Files.exists(marker)) return;
        Files.createDirectories(directory);
        for (int i = DEMOS.length - 1; i >= 0; i--) {
            String[] demo = DEMOS[i];
            String data = encode(demo[1].replace(' ', '\n') + "\nEND:\n");
            try {
                Files.writeString(directory.resolve(demo[0] + ".xq"), data, StandardOpenOption.CREATE_NEW);
            } catch (FileAlreadyExistsException ignored) {
                // 保留同名的用户棋谱。
            }
        }
        Files.writeString(marker, "1");
    }

    public boolean isEffectDemo(String name, Board game) {
        if (!admin) return false;
        for (String[] demo : DEMOS) {
            if (demo[0].contains(" 特效 ") && name.equals(demo[0] + ".xq")) {
                return game.recordedMoves().stream().map(Move::toUci).toList()
                        .equals(Arrays.asList(demo[1].split(" ")));
            }
        }
        return false;
    }

    private boolean valid(String name) {
        return name != null && name.matches("[\\p{L}\\p{N}_-][\\p{L}\\p{N} _-]{0,59}[.]xq");
    }

    private Path existing(String name) throws IOException {
        if (guest || !valid(name) || !Files.isRegularFile(directory.resolve(name), LinkOption.NOFOLLOW_LINKS))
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
                saved.replaceAll((snapshot, file) -> file.equals(name) ? target : file);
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
        saved.values().removeIf(name::equals);
    }

    public Integer moveCount(String name) {
        try {
            return payload(name).size() - 1;
        } catch (IOException error) {
            return null;
        }
    }

    public long savedAt(String name) throws IOException {
        return Files.getLastModifiedTime(existing(name)).toMillis();
    }

    public void save(Board board) throws IOException {
        if (needsSave(board)) saveAs(board, null);
    }

    // 自动存档按快照去重；手动另存或覆盖始终执行。
    public String saveAs(Board board, String targetName) throws IOException {
        if (guest) throw new IOException("请登录后保存");
        if (board.getStep() == 0 && !board.isGameOver()) throw new IOException("暂无着法");
        Files.createDirectories(directory);
        Path target;
        if (targetName != null) {
            target = existing(targetName);
        } else {
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS"));
            target = directory.resolve(stamp + ".xq");
            for (int i = 1; Files.exists(target); i++) target = directory.resolve(stamp + "-" + i + ".xq");
        }
        StringBuilder body = new StringBuilder();
        for (Move move : board.recordedMoves()) body.append(move.toUci()).append('\n');
        body.append("END:").append(board.getResult()).append('\n');
        Path temp = Files.createTempFile(directory, "game", ".tmp");
        try {
            Files.writeString(temp, encode(body.toString()));
            if (targetName == null) {
                Files.move(temp, target);
            } else {
                try {
                    Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException unsupported) {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                }
                saved.values().removeIf(targetName::equals);
            }
            String name = target.getFileName().toString();
            markSaved(board, name);
            return name;
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private String encode(String body) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update((directory.getFileName() + "\n").getBytes(StandardCharsets.UTF_8));
            return "XQ2:" + HexFormat.of().formatHex(digest.digest(body.getBytes(StandardCharsets.UTF_8)))
                    + "\n" + body;
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private List<String> payload(String name) throws IOException {
        Path file = existing(name);
        if (Files.size(file) > 1000000) throw new IOException("棋谱过大");
        String text = Files.readString(file);
        int split = text.indexOf('\n');
        if (split < 0) throw new IOException("棋谱格式错误");
        String body = text.substring(split + 1);
        // XQ1 没有摘要，仍逐步验证合法性；新存档同时校验账号和内容。
        if (!text.startsWith("XQ1\n") && !text.startsWith("XQ1\r\n") && !text.equals(encode(body)))
            throw new IOException("棋谱校验失败，文件可能被修改或损坏");
        List<String> lines = body.lines().toList();
        if (lines.isEmpty() || !lines.get(lines.size() - 1).startsWith("END:")
                || (lines.size() == 1 && !lines.get(0).equals("END:黑方获胜，对方认输")
                    && !lines.get(0).equals("END:双方同意和棋")))
            throw new IOException("棋谱缺少着法或结局");
        return lines;
    }

    public ArrayList<GameSnapshot> read(String name) throws IOException {
        return readBoard(name).getHistorySnapshots();
    }

    public Board readBoard(String name) throws IOException {
        List<String> lines = payload(name);
        Board replay = new Board();
        for (String move : lines.subList(0, lines.size() - 1)) {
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
