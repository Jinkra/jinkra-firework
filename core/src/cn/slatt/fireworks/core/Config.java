package cn.slatt.fireworks.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;

record Config(int port, int publicPort, String publicAddress, String webUser, int maxRockets, int maxPerTick, int patternDotsPerTick, double viewDistance,
              double softMspt, double hardMspt,
              boolean broadcast, String prefix, List<Integer> countdown, boolean midnight) {
    private static final String DEFAULT = """
        # 改完执行 /jfw reload 生效

        # 网页编辑器端口，只监听本机 127.0.0.1
        web-port: 8766
        # 对外访问（HTTPS）。两项都填才开启，填 0 或留空就关闭
        # web-public-port 是服务器上监听的端口，web-public-address 是浏览器里实际输入的“域名或IP:外部端口”
        web-public-port: 0
        web-public-address: ""
        # 对外访问的登录账号。密码写进同目录的 web-password.txt 再重载，插件存成哈希后会删掉这个文件
        web-user: admin

        # 同时存在的火箭上限
        max-rockets: 150
        # 每 tick 最多生成的火箭（巨型烟花的一次爆炸最多占 20）
        max-per-tick: 24
        # 每 tick 给每名玩家发送的粒子上限（文字、LOGO 和彩色尾迹）
        pattern-dots-per-tick: 200
        # 超过这个距离（格）的玩家不发送图案
        view-distance: 128

        # 每 tick 平均耗时（毫秒）超过 soft 时点缀减半，超过 hard 时只放主体
        soft-mspt: 35
        hard-mspt: 45

        # 聊天栏全局播报（倒计时、开始、结束），只给自己看的试放不播报
        broadcast: true
        prefix: "<gold>[Jinkra Firework]</gold>"
        # 剩余多少秒时播报
        countdown: [10, 5, 3, 2, 1]

        # 倒计时 10 秒时切换到午夜并锁定，放完从午夜继续
        midnight: true
        """;

    static Config load(Path dir) throws IOException {
        Path f = dir.resolve("config.yml");
        if (!Files.exists(f)) Files.writeString(f, DEFAULT);
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.loadFromString(Files.readString(f));
        } catch (org.bukkit.configuration.InvalidConfigurationException e) {
            throw new IOException("config.yml 格式错误", e);
        }
        return new Config(y.getInt("web-port", 8766), y.getInt("web-public-port", 0),
            y.getString("web-public-address", "").strip(), y.getString("web-user", "admin").strip(), y.getInt("max-rockets", 150),
            Math.max(Show.MAX_GIANT, y.getInt("max-per-tick", 24)), y.getInt("pattern-dots-per-tick", 200),
            y.getDouble("view-distance", 128), y.getDouble("soft-mspt", 35), y.getDouble("hard-mspt", 45),
            y.getBoolean("broadcast", true), y.getString("prefix", "<gold>[Jinkra Firework]</gold>"),
            y.contains("countdown") ? y.getIntegerList("countdown") : List.of(10, 5, 3, 2, 1),
            y.getBoolean("midnight", true));
    }
}
