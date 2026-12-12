package edu.sustech.xiangqi.controller;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Base64;

import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
public class AccountController {

    private static final String ACCOUNT_DIR =
            System.getProperty("user.dir") + File.separator + "account";
    private static final String ACCOUNT_FILE =
            ACCOUNT_DIR + File.separator + "accounts.txt";

    private static String currentUser = null;

    static {
        try {
            Files.createDirectories(Paths.get(ACCOUNT_DIR));
            Path p = Paths.get(ACCOUNT_FILE);
            if (!Files.exists(p)) {
                Files.createFile(p);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** 注册：账号不重复、账号非空、密码非空则保存 */
    public static boolean register(String user, String password) {
        if (isBlank(user) || isBlank(password)) return false;
        if (user.contains(":") || user.contains("\n") || user.contains("\r")) return false;
        if (findLine(user) != -1) return false;          // 已存在

        String line = user + ":" + encode(password);
        try (BufferedWriter w = Files.newBufferedWriter(
                Paths.get(ACCOUNT_FILE), StandardCharsets.UTF_8,
                StandardOpenOption.APPEND)) {
            w.write(line);
            w.newLine();
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** 登录：校验账号密码，成功则记录当前用户 */
    public static boolean login(String user, String password) {
        int idx = findLine(user);
        if (idx == -1) return false;
        try {
            java.util.List<String> lines =
                    Files.readAllLines(Paths.get(ACCOUNT_FILE), StandardCharsets.UTF_8);
            String line = lines.get(idx);
            String savedPwd = line.substring(line.indexOf(':') + 1);
            if (isBlank(password)) return false;
            if (savedPwd.startsWith("pbkdf2$")) {
                String[] fields = savedPwd.split("[$]", -1);
                if (fields.length != 3) return false;
                byte[] salt = Base64.getDecoder().decode(fields[1]);
                if (salt.length != 16 || !MessageDigest.isEqual(
                        derive(password, salt), Base64.getDecoder().decode(fields[2]))) return false;
            } else {
                if (!MessageDigest.isEqual(Base64.getDecoder().decode(savedPwd),
                        password.getBytes(StandardCharsets.UTF_8))) return false;
                lines.set(idx, user + ":" + encode(password));
                Path target = Paths.get(ACCOUNT_FILE);
                Path temp = Files.createTempFile(target.getParent(), "accounts", ".tmp");
                try {
                    Files.write(temp, lines, StandardCharsets.UTF_8);
                    Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    Files.deleteIfExists(temp);
                }
            }
            currentUser = user;
            return true;
        } catch (IOException | IllegalArgumentException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static String getCurrentUser() {
        return currentUser;
    }

    public static void logout() {
        currentUser = null;
    }

    // ===== 内部工具 =====

    private static int findLine(String user) {
        try {
            java.util.List<String> lines =
                    Files.readAllLines(Paths.get(ACCOUNT_FILE), StandardCharsets.UTF_8);
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).startsWith(user + ":")) return i;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return -1;
    }

    private static String encode(String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return "pbkdf2$" + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(derive(password, salt));
    }

    private static byte[] derive(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 600000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException(error);
        } finally {
            spec.clearPassword();
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
