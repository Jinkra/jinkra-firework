package cn.slatt.fireworks.core;

import cn.slatt.fireworks.loader.Scope;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import org.bukkit.Bukkit;

/** 定时燃放，固定使用北京时间。先落盘标记为已执行再开始，所以重启不会重放。只在主线程使用。 */
final class Timetable {
    static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
        .withResolverStyle(java.time.format.ResolverStyle.STRICT);
    private static final long PREPARE_MS = 30_000, GRACE_MS = 60_000;

    static final class Item {
        int id;
        String show;
        long at;
        /** true 表示第一发爆炸对准 at，false 表示第一发升空对准 at。 */
        boolean alignBurst;
        /** waiting / started / missed / failed */
        String state = "waiting";
        /** 由 /jfw countdown 发起，/jfw stop 会一并取消。 */
        boolean manual;
        private long lastLeft = Long.MIN_VALUE;
        private boolean preparing;
        private Stage.Prepared ready;

        /** 演出时间线的零点对应的真实时间。 */
        long zero(Plan plan) {
            return at - (alignBurst ? plan.firstBurst() : plan.firstLaunch());
        }

        JsonObject json() {
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            o.addProperty("show", show);
            o.addProperty("at", at);
            o.addProperty("time", format(at));
            o.addProperty("alignBurst", alignBurst);
            o.addProperty("manual", manual);
            o.addProperty("state", state);
            return o;
        }
    }

    private final Scope scope;
    private final Store store;
    /** 倒计时剩这么久时天色开始转为午夜。 */
    private static final long DARK_MS = 10_000;
    private final Stage stage;
    private final Announcer announcer;
    private final Guide guide;
    private final List<Integer> countdown, tips;
    private final List<Item> items = new ArrayList<>();

    Timetable(Scope scope, Store store, Stage stage, Announcer announcer, Guide guide, List<Integer> countdown, List<Integer> tips) throws IOException {
        this.announcer = announcer;
        this.guide = guide;
        this.countdown = countdown;
        this.tips = tips;
        this.scope = scope;
        this.store = store;
        this.stage = stage;
        for (JsonObject o : store.readSchedules()) {
            Item i = new Item();
            i.id = o.get("id").getAsInt();
            i.show = o.get("show").getAsString();
            i.at = o.get("at").getAsLong();
            i.alignBurst = o.get("alignBurst").getAsBoolean();
            i.manual = o.has("manual") && o.get("manual").getAsBoolean();
            i.state = o.get("state").getAsString();
            items.add(i);
        }
        scope.everyTick(this::tick);
    }

    static long parse(String text) {
        try {
            return LocalDateTime.parse(text, FORMAT).atZone(ZONE).toInstant().toEpochMilli();
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("时间格式应为 2027-01-01 00:00:00（北京时间）");
        }
    }

    static String format(long ms) {
        return FORMAT.format(Instant.ofEpochMilli(ms).atZone(ZONE));
    }

    /** 倒计时后燃放：多留半秒，保证完整播报第一个数字。 */
    Item countdown(String show, int seconds) throws IOException {
        Item i = add(show, System.currentTimeMillis() + seconds * 1000L + 500, false);
        i.manual = true;
        save();
        return i;
    }

    int cancelCountdowns() throws IOException {
        int n = 0;
        for (Item i : List.copyOf(items)) {
            if (i.manual && i.state.equals("waiting") && remove(i.id)) n++;
        }
        return n;
    }

    /** 跨过某个播报点时播报；卡顿时一次跨过多个，只播报最近的。 */
    private void announce(Item i, long left) {
        long before = i.lastLeft;
        i.lastLeft = left;
        if (before == Long.MIN_VALUE) return;
        countdown.stream().filter(s -> crossed(s, before, left)).min(Integer::compare).ifPresent(announcer::countdown);
        tips.stream().filter(m -> crossed(m * 60L, before, left)).findFirst().ifPresent(m -> announcer.tips(i));
    }

    private static boolean crossed(long seconds, long before, long left) {
        return before > seconds * 1000 && left <= seconds * 1000 && left > (seconds - 1) * 1000;
    }

    Item add(String show, long at, boolean alignBurst) throws IOException {
        Store.Entry entry = store.show(show);
        if (entry == null) throw new IllegalArgumentException("没有这场演出：" + show);
        if (entry.plan() == null) throw new IllegalArgumentException("演出里还没有燃放条目");
        if (store.placement(show) == null) throw new IllegalArgumentException("还没有选点，请先在游戏里执行 /jfw place " + show);
        if (at <= System.currentTimeMillis()) throw new IllegalArgumentException("这个时间已经过去了");
        Item i = new Item();
        i.id = items.stream().mapToInt(x -> x.id).max().orElse(0) + 1;
        i.show = show;
        i.at = at;
        i.alignBurst = alignBurst;
        items.add(i);
        save();
        return i;
    }

    boolean remove(int id) throws IOException {
        Item i = items.stream().filter(x -> x.id == id).findFirst().orElse(null);
        if (i == null) return false;
        items.remove(i);
        if (i.ready != null) i.ready.release();
        save();
        return true;
    }

    List<Item> items() {
        return items;
    }

    /** 最近一场等待中的定时，没有则为 null。 */
    Item next() {
        return items.stream().filter(i -> i.state.equals("waiting")).min(java.util.Comparator.comparingLong(i -> i.at)).orElse(null);
    }

    private void save() throws IOException {
        JsonArray a = new JsonArray();
        items.forEach(i -> a.add(i.json()));
        store.writeSchedules(a);
    }

    private void tick() {
        long now = System.currentTimeMillis();
        for (Item i : List.copyOf(items)) {
            if (!i.state.equals("waiting")) continue;
            Store.Entry entry = store.show(i.show);
            if (entry == null || entry.plan() == null) {
                if (now >= i.at) end(i, "failed", "演出不存在或是空的");
                continue;
            }
            announce(i, i.at - now);
            if (i.at - now <= Guide.CLEAR_MS) guide.fold();
            if (i.ready != null && i.at - now <= DARK_MS) stage.darken(i.ready.world);
            Plan plan = i.ready != null ? i.ready.plan : entry.plan();
            long zero = i.zero(plan), first = zero + plan.firstLaunch();
            if (now > first + GRACE_MS) {
                end(i, "missed", "已经晚了超过 60 秒");
            } else if (!i.preparing && now >= first - PREPARE_MS) {
                prepare(i);
            } else if (i.ready != null && now >= zero) {
                begin(i, now - zero);
            }
        }
    }

    private void prepare(Item i) {
        i.preparing = true;
        try {
            stage.prepare(i.show).whenComplete((p, error) -> {
                if (error != null) end(i, "failed", error.getMessage());
                else if (!items.contains(i) || !i.state.equals("waiting")) p.release();
                else i.ready = p;
            });
        } catch (IllegalArgumentException e) {
            end(i, "failed", e.getMessage());
        }
    }

    private void begin(Item i, long offset) {
        i.state = "started";
        try {
            save();
        } catch (IOException e) {
            // 演出照常进行；最坏情况是 60 秒内重启会接着放
            scope.log().log(Level.SEVERE, "保存定时状态失败", e);
        }
        scope.log().info("定时演出 " + i.show + " 开始");
        // 正常情况会晚几毫秒到一个 tick，不能因此跳过对准整点的第一发；只有明显迟到（例如刚重启完）才跳过
        stage.start(i.ready, offset, offset > 1000 ? offset : 0, null);
        i.ready = null;
    }

    private void end(Item i, String state, String reason) {
        i.state = state;
        if (i.ready != null) i.ready.release();
        i.ready = null;
        String text = "定时演出 " + i.show + "（" + format(i.at) + "）没有燃放：" + reason;
        scope.log().severe(text);
        Bukkit.getOnlinePlayers().stream().filter(p -> p.hasPermission(Core.ADMIN))
            .forEach(p -> p.sendRichMessage("<red>" + text));
        try {
            save();
        } catch (IOException e) {
            scope.log().log(Level.SEVERE, "保存定时状态失败", e);
        }
    }
}
