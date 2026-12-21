package cn.slatt.fireworks.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

/** 演出、摆放位置、定时任务和玩家画质的内存副本与磁盘文件。所有方法线程安全。 */
final class Store {
    record Placement(String world, double x, double y, double z, double yaw) {}

    /** 编辑器用 rev 判断文件是否被别处改过。 */
    record Entry(Show show, Plan plan, String json, String rev) {}

    static final class Conflict extends RuntimeException {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private final Path dir;
    private final Map<String, Entry> shows = new ConcurrentHashMap<>();
    private final Map<String, Placement> placements = new ConcurrentHashMap<>();
    private final Map<String, String> quality = new ConcurrentHashMap<>();

    Store(Path dir, Logger log) throws IOException {
        this.dir = dir;
        Files.createDirectories(dir.resolve("shows"));
        try (Stream<Path> files = Files.list(dir.resolve("shows"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                String id = f.getFileName().toString().replaceAll("\\.json$", "");
                try {
                    shows.put(id, entry(id, Files.readString(f)));
                } catch (IllegalArgumentException | IOException e) {
                    log.log(Level.WARNING, "跳过无效的演出文件 " + f.getFileName() + "：" + e.getMessage());
                }
            }
        }
        for (var e : object("placements.json").entrySet()) {
            JsonObject p = e.getValue().getAsJsonObject();
            placements.put(e.getKey(), new Placement(p.get("world").getAsString(), p.get("x").getAsDouble(),
                p.get("y").getAsDouble(), p.get("z").getAsDouble(), p.get("yaw").getAsDouble()));
        }
        for (var e : object("quality.json").entrySet()) quality.put(e.getKey(), e.getValue().getAsString());
    }

    private static Entry entry(String id, String json) {
        Show show = Show.parse(id, json);
        // 允许保存还没有条目的草稿，此时没有 plan
        Plan plan = show.cues().stream().allMatch(c -> c.points().isEmpty()) ? null : Plan.of(show);
        return new Entry(show, plan, json, Integer.toHexString(json.hashCode()) + "-" + json.length());
    }

    Map<String, Entry> shows() {
        return new TreeMap<>(shows);
    }

    Entry show(String id) {
        return shows.get(id);
    }

    /** baseRev 为 null 表示新建；与当前版本不一致时抛 Conflict。 */
    synchronized Entry saveShow(String id, String json, String baseRev) throws IOException {
        Entry old = shows.get(id);
        if (!java.util.Objects.equals(old == null ? null : old.rev, baseRev)) throw new Conflict();
        Entry next = entry(id, json);
        write("shows/" + id + ".json", json);
        shows.put(id, next);
        return next;
    }

    synchronized boolean deleteShow(String id) throws IOException {
        if (shows.remove(id) == null) return false;
        // 改名保留，误删时可以手动恢复
        Path f = dir.resolve("shows/" + id + ".json");
        Files.move(f, dir.resolve("shows/" + id + ".json.deleted"), StandardCopyOption.REPLACE_EXISTING);
        return true;
    }

    Placement placement(String id) {
        return placements.get(id);
    }

    synchronized void place(String id, Placement p) throws IOException {
        placements.put(id, p);
        write("placements.json", GSON.toJson(new TreeMap<>(placements)));
    }

    String quality(String uuid) {
        return quality.getOrDefault(uuid, "mid");
    }

    synchronized void quality(String uuid, String tier) throws IOException {
        quality.put(uuid, tier);
        write("quality.json", GSON.toJson(new TreeMap<>(quality)));
    }

    List<JsonObject> readSchedules() throws IOException {
        Path f = dir.resolve("schedules.json");
        if (!Files.exists(f)) return List.of();
        JsonArray a = JsonParser.parseString(Files.readString(f)).getAsJsonArray();
        return a.asList().stream().map(JsonElement::getAsJsonObject).toList();
    }

    synchronized void writeSchedules(JsonArray a) throws IOException {
        write("schedules.json", GSON.toJson(a));
    }

    private JsonObject object(String file) throws IOException {
        Path f = dir.resolve(file);
        return Files.exists(f) ? JsonParser.parseString(Files.readString(f)).getAsJsonObject() : new JsonObject();
    }

    /** 先写临时文件再替换，写到一半断电也不会损坏原文件。 */
    private void write(String file, String text) throws IOException {
        Path target = dir.resolve(file), tmp = dir.resolve(file + ".tmp");
        Files.writeString(tmp, text);
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
