package cn.slatt.fireworks.core;

import cn.slatt.fireworks.loader.Scope;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * 燃放时把世界切到午夜并锁定，放完恢复时间流动，从午夜接着走。
 * 只给自己看的试放只改那名玩家看到的时间。
 */
final class Night {
    private static final long MIDNIGHT = 18000;
    private static final int GLIDE_TICKS = 60;

    private final Scope scope;
    private final Path file;
    /** 世界名 → 原来时间是否流动。写进文件，服务器中途崩溃后也能恢复。 */
    private final Map<String, Boolean> locked = new HashMap<>();
    private final Map<String, Integer> glide = new HashMap<>();
    private final Set<UUID> viewers = new HashSet<>();

    Night(Scope scope) {
        this.scope = scope;
        this.file = scope.dataDir().resolve("night.json");
        try {
            if (Files.exists(file)) {
                for (var e : JsonParser.parseString(Files.readString(file)).getAsJsonObject().entrySet()) {
                    locked.put(e.getKey(), e.getValue().getAsBoolean());
                }
            }
        } catch (IOException | RuntimeException e) {
            scope.log().log(Level.WARNING, "night.json 读取失败", e);
        }
        scope.onClose(() -> update(Set.of(), Set.of()));
    }

    /** 每 tick 调用：worlds 是正在公开燃放的世界，privately 是正在单独试放的玩家。 */
    void update(Set<World> worlds, Set<UUID> privately) {
        for (World w : worlds) {
            if (!locked.containsKey(w.getName())) {
                locked.put(w.getName(), Boolean.TRUE.equals(w.getGameRuleValue(GameRules.ADVANCE_TIME)));
                save();
                w.setGameRule(GameRules.ADVANCE_TIME, false);
                w.getPlayers().forEach(Player::resetPlayerTime);
                glide.put(w.getName(), GLIDE_TICKS);
            }
            // 天色在 3 秒内滑到午夜，之后有人改时间也会被拉回来
            long rest = Math.floorMod(MIDNIGHT - w.getTime(), 24000L);
            int left = glide.merge(w.getName(), -1, (a, b) -> Math.max(0, a + b));
            if (rest != 0) w.setFullTime(w.getFullTime() + (left == 0 ? rest : (rest + left) / (left + 1)));
        }
        locked.entrySet().removeIf(e -> {
            World w = Bukkit.getWorld(e.getKey());
            if (w == null || worlds.contains(w)) return false;
            w.setGameRule(GameRules.ADVANCE_TIME, e.getValue());
            glide.remove(e.getKey());
            return true;
        });
        if (locked.isEmpty() && Files.exists(file)) save();

        for (UUID id : privately) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && viewers.add(id)) p.setPlayerTime(MIDNIGHT, false);
        }
        viewers.removeIf(id -> {
            if (privately.contains(id)) return false;
            Player p = Bukkit.getPlayer(id);
            // 从午夜接着走；重新进服或公开燃放时回到世界时间
            if (p != null) p.setPlayerTime(MIDNIGHT - p.getWorld().getTime(), true);
            return true;
        });
    }

    private void save() {
        try {
            if (locked.isEmpty()) {
                Files.deleteIfExists(file);
                return;
            }
            JsonObject o = new JsonObject();
            locked.forEach(o::addProperty);
            Files.writeString(file, o.toString());
        } catch (IOException e) {
            scope.log().log(Level.WARNING, "night.json 保存失败", e);
        }
    }
}
