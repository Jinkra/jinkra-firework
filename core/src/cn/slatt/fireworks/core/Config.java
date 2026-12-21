package cn.slatt.fireworks.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.configuration.file.YamlConfiguration;

record Config(int port, int maxRockets, int maxPerTick, int patternDotsPerTick, double viewDistance,
              double softMspt, double hardMspt) {
    private static final String DEFAULT = """
        # 改完执行 /jfw reload 生效

        # 网页编辑器端口，只监听本机 127.0.0.1
        web-port: 8766

        # 同时存在的火箭上限
        max-rockets: 150
        # 每 tick 最多生成的火箭（巨型烟花的一次爆炸最多占 20）
        max-per-tick: 24
        # 每 tick 给每名玩家发送的图案点上限
        pattern-dots-per-tick: 200
        # 超过这个距离（格）的玩家不发送图案
        view-distance: 128

        # 每 tick 平均耗时（毫秒）超过 soft 时点缀减半，超过 hard 时只放主体
        soft-mspt: 35
        hard-mspt: 45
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
        return new Config(y.getInt("web-port", 8766), y.getInt("max-rockets", 150),
            Math.max(Show.MAX_GIANT, y.getInt("max-per-tick", 24)), y.getInt("pattern-dots-per-tick", 200),
            y.getDouble("view-distance", 128), y.getDouble("soft-mspt", 35), y.getDouble("hard-mspt", 45));
    }
}
