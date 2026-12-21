package cn.slatt.fireworks.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.logging.Logger;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** 对外入口的账号密码登录。磁盘上只留加盐哈希，登录状态只在内存里，重载后要重新登录。 */
final class Login {
    private static final int ROUNDS = 300_000, MAX_FAILS = 5, MIN_LENGTH = 8;
    private static final long LOCK = 5 * 60_000L, SESSION = 12 * 3600_000L;
    private final String user;
    private final byte[] salt, hash;
    private final Map<String, Long> sessions = new HashMap<>();
    private final Map<String, long[]> fails = new HashMap<>();

    Login(Path dir, String user, Logger log) throws IOException, GeneralSecurityException {
        this.user = user;
        Path plain = dir.resolve("web-password.txt"), saved = dir.resolve("web-password.hash");
        if (Files.exists(plain)) {
            // 记事本可能写入 BOM
            String p = new String(Files.readAllBytes(plain), StandardCharsets.UTF_8).replace("\uFEFF", "").strip();
            if (p.length() < MIN_LENGTH) throw new IOException("web-password.txt 里的密码至少要 " + MIN_LENGTH + " 位");
            byte[] s = new byte[16];
            new SecureRandom().nextBytes(s);
            Files.writeString(saved, HexFormat.of().formatHex(s) + ":" + HexFormat.of().formatHex(derive(p, s)));
            Files.delete(plain);
            log.info("网页登录密码已更新，明文文件已删除");
        }
        if (!Files.exists(saved)) throw new IOException("还没有设置密码，请把密码写进 " + plain.getFileName() + " 再重载");
        String[] parts = Files.readString(saved).strip().split(":");
        if (parts.length != 2) throw new IOException("web-password.hash 已损坏，请重新设置密码");
        salt = HexFormat.of().parseHex(parts[0]);
        hash = HexFormat.of().parseHex(parts[1]);
    }

    /** 成功返回登录凭证。整个方法串行，避免有人同时发大量请求占满 CPU。 */
    synchronized String login(String ip, String name, String password) throws GeneralSecurityException {
        long now = System.currentTimeMillis();
        fails.values().removeIf(f -> f[1] < now - LOCK);
        long[] f = fails.computeIfAbsent(ip, k -> new long[2]);
        if (f[0] >= MAX_FAILS) throw new IllegalArgumentException("输错次数太多，请 5 分钟后再试");
        f[1] = now;
        boolean right = MessageDigest.isEqual(derive(password.length() > 200 ? "" : password, salt), hash);
        if (!right || !name.equalsIgnoreCase(user)) {
            long left = MAX_FAILS - ++f[0];
            throw new IllegalArgumentException(left > 0 ? "账号或密码不对，还可以试 " + left + " 次" : "账号或密码不对，已锁定 5 分钟");
        }
        fails.remove(ip);
        sessions.values().removeIf(t -> t < now);
        byte[] b = new byte[24];
        new SecureRandom().nextBytes(b);
        String id = HexFormat.of().formatHex(b);
        sessions.put(id, now + SESSION);
        return id;
    }

    synchronized boolean valid(String id) {
        Long until = id == null ? null : sessions.get(id);
        return until != null && until > System.currentTimeMillis();
    }

    private static byte[] derive(String password, byte[] salt) throws GeneralSecurityException {
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(new PBEKeySpec(password.toCharArray(), salt, ROUNDS, 256)).getEncoded();
    }
}
