package cn.slatt.fireworks.core;

import cn.slatt.fireworks.core.Plan.Event;
import cn.slatt.fireworks.core.Show.Burst;
import cn.slatt.fireworks.core.Show.Shell;
import cn.slatt.fireworks.core.Store.Placement;
import cn.slatt.fireworks.loader.Scope;
import io.papermc.paper.event.player.AsyncChatEvent;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.util.Vector;

/** 播放引擎：按真实时间推进演出，并执行数量上限和降级。除注明外都在主线程调用。 */
final class Stage {
    static final String TAG = "jinkrafireworks";
    private static final Color NIGHT = Color.fromRGB(0x05070f);

    private final Scope scope;
    private final Store store;
    private final Config config;
    private final Announcer announcer;
    private final Night night;
    private final Set<World> darkened = new HashSet<>();
    private final Predicate<Player> legacy = legacyClients();
    private final List<Run> runs = new ArrayList<>();
    private final Map<Long, Integer> tickets = new HashMap<>();
    private final Map<Shell, List<FireworkEffect>> effects = new IdentityHashMap<>();
    private int tick, spawnedThisTick, peakRockets;
    private double mspt;

    Stage(Scope scope, Store store, Config config, Announcer announcer) {
        this.announcer = announcer;
        this.scope = scope;
        this.store = store;
        this.config = config;
        this.night = new Night(scope);
        scope.onClose(this::stopAll);
        scope.everyTick(this::tick);
        scope.on(ServerTickEndEvent.class, EventPriority.MONITOR,
            e -> mspt += (e.getTickDuration() - mspt) * 0.1);
        scope.on(EntityDamageByEntityEvent.class, EventPriority.LOWEST, e -> {
            if (e.getDamager().getScoreboardTags().contains(TAG)) e.setCancelled(true);
        });
        // 火箭碰到飞过的玩家或生物时直接穿过，否则会提前爆炸
        scope.on(ProjectileHitEvent.class, EventPriority.LOWEST, e -> {
            if (e.getHitEntity() != null && e.getEntity().getScoreboardTags().contains(TAG)) e.setCancelled(true);
        });
        if (!config.interactive()) return;
        scope.on(PlayerAnimationEvent.class, EventPriority.MONITOR, e -> crowd(e.getPlayer(), Crowd::click));
        // 聊天在异步线程，回到主线程再放
        scope.on(AsyncChatEvent.class, EventPriority.LOWEST, e -> {
            String said = PlainTextComponentSerializer.plainText().serialize(e.message()).toLowerCase(Locale.ROOT);
            if (config.wishes().stream().anyMatch(w -> said.contains(w.toLowerCase(Locale.ROOT)))) {
                scope.sync(() -> crowd(e.getPlayer(), Crowd::wish));
            }
        });
    }

    private interface CrowdAction {
        void run(Crowd crowd, Player player, long now);
    }

    private void crowd(Player p, CrowdAction action) {
        for (Run r : runs) {
            if (r.crowd != null && p.getWorld() == r.show.world && (r.viewer == null || r.viewer.equals(p.getUniqueId()))) action.run(r.crowd, p, r.position());
        }
    }

    /** 准备好、可以随时开始的演出，已占用沿途区块。不再需要时必须 release。 */
    final class Prepared {
        final String id;
        final Plan plan;
        final World world;
        final Location origin;
        final double yaw;
        private final Set<Long> chunks;
        private boolean released;

        private Prepared(String id, Plan plan, World world, Placement at, Set<Long> chunks) {
            this.id = id;
            this.plan = plan;
            this.world = world;
            this.origin = new Location(world, at.x(), at.y(), at.z());
            this.yaw = at.yaw();
            this.chunks = chunks;
        }

        void release() {
            if (released) return;
            released = true;
            for (long key : chunks) {
                if (tickets.merge(key ^ world.getUID().hashCode(), -1, Integer::sum) == 0) {
                    tickets.remove(key ^ world.getUID().hashCode());
                    world.removePluginChunkTicket((int) key, (int) (key >> 32), scope.plugin());
                }
            }
        }
    }

    /** 异步加载区块。返回的 future 在主线程完成。 */
    CompletableFuture<Prepared> prepare(String id) {
        Store.Entry entry = store.show(id);
        if (entry == null) throw new IllegalArgumentException("没有这场演出：" + id);
        if (entry.plan() == null) throw new IllegalArgumentException("演出里还没有燃放条目");
        Placement at = store.placement(id);
        if (at == null) throw new IllegalArgumentException("还没有选点，请先在游戏里执行 /jfw place " + id);
        World world = Bukkit.getWorld(at.world());
        if (world == null) throw new IllegalArgumentException("世界没有加载：" + at.world());

        Set<Long> chunks = chunks(entry.plan(), at);
        CompletableFuture<?>[] loads = chunks.stream()
            .map(k -> world.getChunkAtAsync((int) (long) k, (int) (k >> 32))).toArray(CompletableFuture[]::new);
        CompletableFuture<Prepared> result = new CompletableFuture<>();
        CompletableFuture.allOf(loads).orTimeout(20, TimeUnit.SECONDS).whenComplete((v, error) -> scope.sync(() -> {
            if (error != null) {
                result.completeExceptionally(new IllegalStateException("燃放区域的区块加载失败", error));
                return;
            }
            for (long key : chunks) {
                if (tickets.merge(key ^ world.getUID().hashCode(), 1, Integer::sum) == 1) {
                    world.addPluginChunkTicket((int) key, (int) (key >> 32), scope.plugin());
                }
            }
            result.complete(new Prepared(id, entry.plan(), world, at, chunks));
        }));
        return result;
    }

    /** 只占用火箭飞行会经过的区块。 */
    private static Set<Long> chunks(Plan plan, Placement at) {
        Set<Long> set = new HashSet<>();
        for (Event e : plan.events()) {
            int samples = e.step() == null ? 0 : Math.max(1, (int) (len(e.step()) * e.ticks() / 8));
            for (int i = 0; i <= samples; i++) {
                Vec p = (samples == 0 ? e.from() : e.from().plus(e.step().times(e.ticks() * (double) i / samples))).rotate(at.yaw());
                double r = e.type() == Plan.Type.CLUSTER ? e.shell().radius() : 0;
                long x1 = (long) Math.floor((at.x() + p.x() + r) / 16), z1 = (long) Math.floor((at.z() + p.z() + r) / 16);
                for (long cx = (long) Math.floor((at.x() + p.x() - r) / 16); cx <= x1; cx++) {
                    for (long cz = (long) Math.floor((at.z() + p.z() - r) / 16); cz <= z1; cz++) {
                        set.add(cx & 0xffffffffL | cz << 32);
                    }
                }
            }
        }
        return set;
    }

    private static double len(Vec v) {
        return Math.sqrt(v.x() * v.x() + v.y() * v.y() + v.z() * v.z());
    }

    /** 从时间线的 position 毫秒处开始，skipBefore 之前的内容不放；viewer 不为空时只有该玩家能看到。 */
    void start(Prepared prepared, long position, long skipBefore, UUID viewer) {
        runs.add(new Run(prepared, position, skipBefore, viewer));
        if (viewer == null) announcer.started(name(prepared.id));
    }

    private String name(String id) {
        Store.Entry e = store.show(id);
        return e == null ? id : e.show().name();
    }

    int stop(String id) {
        return stop(id, true);
    }

    private int stop(String id, boolean announce) {
        int n = 0;
        for (Iterator<Run> it = runs.iterator(); it.hasNext(); ) {
            Run run = it.next();
            if (id != null && !run.show.id.equals(id)) continue;
            it.remove();
            run.finish();
            if (announce && run.viewer == null) announcer.stopped(name(run.show.id));
            n++;
        }
        return n;
    }

    private void stopAll() {
        stop(null, false);
        for (World w : Bukkit.getWorlds()) w.removePluginChunkTickets(scope.plugin());
    }

    /** 玩家客户端的协议号，查不到时为 0。没有安装 ViaVersion 时所有人都和服务器同版本。 */
    static ToIntFunction<Player> clientVersions() {
        var via = Bukkit.getPluginManager().getPlugin("ViaVersion");
        if (via == null) return p -> 0;
        try {
            ClassLoader loader = via.getClass().getClassLoader();
            Object api = loader.loadClass("com.viaversion.viaversion.api.Via").getMethod("getAPI").invoke(null);
            var version = loader.loadClass("com.viaversion.viaversion.api.ViaAPI").getMethod("getPlayerVersion", UUID.class);
            return p -> {
                try {
                    return Math.max(0, (int) version.invoke(api, p.getUniqueId()));
                } catch (ReflectiveOperationException e) {
                    return 0;
                }
            };
        } catch (ReflectiveOperationException e) {
            return p -> 0;
        }
    }

    /** 客户端是否低于 1.21.4。 */
    private static Predicate<Player> legacyClients() {
        ToIntFunction<Player> version = clientVersions();
        return p -> {
            int v = version.applyAsInt(p);
            return v > 0 && v < 769;
        };
    }

    /** 倒计时阶段提前切到午夜，需要每 tick 调用；停止调用就会恢复。 */
    void darken(World world) {
        darkened.add(world);
    }

    /** 每 tick 给每人发多少个粒子包。一个包连同网络开销约 84 字节。 */
    private int budget(int players) {
        double share = config.maxMbps() * 1e6 / 8 / 20 / 84 / Math.max(1, players);
        return (int) Math.max(20, Math.min(config.patternDotsPerTick(), share));
    }

    boolean busy() {
        return !runs.isEmpty();
    }

    List<Run> runs() {
        return runs;
    }

    int rockets() {
        int n = 0;
        for (Run r : runs) n += r.rockets.size();
        return n;
    }

    int peakRockets() {
        return peakRockets;
    }

    double mspt() {
        return mspt;
    }

    private void tick() {
        tick++;
        spawnedThisTick = 0;
        Set<World> dark = new HashSet<>(config.midnight() ? darkened : Set.of());
        darkened.clear();
        Set<UUID> viewers = new HashSet<>();
        if (config.midnight()) {
            for (Run r : runs) {
                if (r.viewer == null) dark.add(r.show.world);
                else viewers.add(r.viewer);
            }
        }
        night.update(dark, viewers);
        if (runs.isEmpty()) return;
        for (Run r : runs) r.rockets.removeIf(f -> !f.isValid());
        for (Iterator<Run> it = runs.iterator(); it.hasNext(); ) {
            Run run = it.next();
            boolean done;
            try {
                done = run.tick();
            } catch (RuntimeException e) {
                scope.log().log(java.util.logging.Level.SEVERE, "演出 " + run.show.id + " 出错，已停止", e);
                done = true;
            }
            if (done) {
                it.remove();
                run.finish();
                if (run.viewer == null) announcer.finished(name(run.show.id));
            }
        }
        peakRockets = Math.max(peakRockets, rockets());
    }

    private List<FireworkEffect> effects(Shell shell) {
        return effects.computeIfAbsent(shell, s -> {
            List<FireworkEffect> list = new ArrayList<>();
            for (Burst b : s.bursts()) {
                FireworkEffect.Builder f = FireworkEffect.builder().with(FireworkEffect.Type.valueOf(b.shape()))
                    .withColor(b.colors().stream().map(Color::fromRGB).toList()).flicker(b.flicker()).trail(b.trail());
                if (!b.fades().isEmpty()) f.withFade(b.fades().stream().map(Color::fromRGB).toList());
                list.add(f.build());
            }
            return list;
        });
    }

    private static FireworkEffect petal(Show.Petal p, int color) {
        FireworkEffect.Builder f = FireworkEffect.builder().with(FireworkEffect.Type.valueOf(p.shape()))
            .withColor(Color.fromRGB(color)).flicker(p.flicker()).trail(p.trail());
        if (p.fade() != null) f.withFade(Color.fromRGB(p.fade()));
        return f.build();
    }

    private static void ready(Firework f, Vec step, int ticks, List<FireworkEffect> fx, boolean silent) {
        f.addScoreboardTag(TAG);
        f.setPersistent(false);
        f.setSilent(silent);
        FireworkMeta meta = f.getFireworkMeta();
        meta.addEffects(fx);
        f.setFireworkMeta(meta);
        f.setShotAtAngle(true); // 匀速直线，落点与编辑器一致
        f.setVelocity(new Vector(step.x(), step.y(), step.z()));
        f.setTicksToDetonate(ticks);
    }

    final class Run {
        final Prepared show;
        final UUID viewer;
        private final long startNanos;
        private final List<Firework> rockets = new ArrayList<>();
        private final List<PatternShow> patterns = new ArrayList<>();
        private final List<Tail> tails = new ArrayList<>();
        private final Map<Ink, Long> inks = new java.util.LinkedHashMap<>();
        private final Crowd crowd;
        private Audience audience;
        private int next;
        int launched, dropped;

        private Run(Prepared show, long position, long skipBefore, UUID viewer) {
            this.show = show;
            this.viewer = viewer;
            this.audience = new Audience(this);
            this.crowd = show.plan.crowd() == null || !config.interactive() ? null : new Crowd(this, show.plan.crowd(), config);
            this.startNanos = System.nanoTime() - position * 1_000_000L;
            while (next < show.plan.events().size() && show.plan.events().get(next).ms() < skipBefore) next++;
        }

        long position() {
            return (System.nanoTime() - startNanos) / 1_000_000L;
        }

        private boolean tick() {
            long now = position();
            List<Event> events = show.plan.events();
            audience = new Audience(this);
            while (next < events.size() && events.get(next).ms() <= now) {
                Event e = events.get(next);
                long late = now - e.ms();
                boolean skip = e.detail() && (mspt > config.hardMspt() || mspt > config.softMspt() && e.index() % 2 == 0);
                if (skip || late > (e.detail() ? 500 : 2000)) {
                    dropped++;
                } else if (spawnedThisTick + e.rockets() > config.maxPerTick()
                    || rockets() + e.rockets() > config.maxRockets()) {
                    // 超出上限先顺延；顺延太久就放弃，避免越积越多
                    if (late <= (e.detail() ? 150 : 500)) break;
                    dropped++;
                } else {
                    fire(e, audience);
                }
                next++;
            }
            int[] left = {budget(audience.all.size())};
            tails.removeIf(t -> !t.tick(audience, left));
            patterns.removeIf(p -> p.tick(now, audience, left));
            inks.entrySet().removeIf(s -> s.getKey().tick((int) ((now - s.getValue()) / 50)));
            if (crowd != null) crowd.tick(now, audience.all);
            return next >= events.size() && patterns.isEmpty() && inks.isEmpty() && now >= show.plan.end();
        }

        private void fire(Event e, Audience audience) {
            Location at = world(e.from());
            switch (e.type()) {
                // 巨型和图案的升空火箭不带爆炸，爆炸由后面的事件负责
                case ROCKET -> launch(at, e.step().rotate(show.yaw), e.ticks(),
                    e.shell().kind() == Show.Kind.ROCKET ? effects(e.shell()) : List.of(), false, e, 0, audience);
                case CLUSTER -> {
                    for (int i = 0; i < e.shell().count(); i++) {
                        Vec d = Plan.cluster(e.shell(), i).rotate(show.yaw);
                        launch(at.clone().add(d.x(), d.y(), d.z()), new Vec(0, 0, 0), e.ticks(), effects(e.shell()), true, e, i, audience);
                    }
                }
                case GLYPH -> launch(at, e.step().rotate(show.yaw), e.ticks(), List.of(petal(e.shell().petal(), e.dot().color())), true, e, 0, audience);
                case PATTERN -> patterns.add(new PatternShow(this, e));
                case INK -> inks.put(new Ink(this, e), e.ms());
            }
            launched++;
        }

        private void launch(Location at, Vec step, int ticks, List<FireworkEffect> fx, boolean silent, Event e, int part, Audience audience) {
            Firework rocket = show.world.spawn(at, Firework.class, f -> {
                ready(f, step, ticks, fx, silent);
                audience.restrict(f, e.detail(), e.index(), e.low().shows(part));
            });
            rockets.add(rocket);
            if (e.type() == Plan.Type.ROCKET && e.shell().tail() != null) {
                tails.add(new Tail(rocket, e, step, Color.fromRGB(e.shell().tail())));
            }
            spawnedThisTick++;
        }

        /** 观众放的火箭，竖直升空，不计入演出的上限。 */
        Firework crowdRocket(Location at, double speed, int ticks, List<FireworkEffect> fx) {
            return show.world.spawn(at, Firework.class, f -> {
                ready(f, new Vec(0, speed, 0), ticks, fx, true);
                showOnly(f);
            });
        }

        List<Player> viewers(Location at, Event e) {
            return audience.near(at, e);
        }

        void light(List<Player> viewers, Location from, Location to, int life, Color color, int count, double blur) {
            Stage.this.light(viewers, from, to, life, color, count, blur);
        }

        /** 只让看得到这场演出的人看到。 */
        void showOnly(Entity entity) {
            audience.restrict(entity, false, 0, true);
        }

        Location world(Vec v) {
            Vec r = v.rotate(show.yaw);
            return show.origin.clone().add(r.x(), r.y(), r.z());
        }

        private void finish() {
            rockets.forEach(Entity::remove);
            if (crowd != null) crowd.close();
            inks.keySet().forEach(Ink::close);
            rockets.clear();
            show.release();
            if (dropped > 0) {
                scope.log().info("演出 " + show.id + " 为保护性能跳过了 " + dropped + " 个燃放，已放 " + launched + " 个");
            }
        }
    }

    /** 本 tick 谁能看到什么。 */
    private final class Audience {
        private final Run run;
        private final List<Player> all = new ArrayList<>(), noDetail = new ArrayList<>(), halfDetail = new ArrayList<>(), low = new ArrayList<>(), off = new ArrayList<>();

        Audience(Run run) {
            this.run = run;
            if (run.viewer != null) {
                Player p = Bukkit.getPlayer(run.viewer);
                if (p != null) all.add(p);
                // 试放时也按自己选的低画质来，方便对比
                if (p != null && store.quality(p.getUniqueId().toString()).equals("low")) low.add(p);
                return;
            }
            for (Player p : run.show.world.getPlayers()) {
                switch (store.quality(p.getUniqueId().toString())) {
                    case "off" -> off.add(p);
                    case "low" -> { all.add(p); noDetail.add(p); low.add(p); }
                    case "mid" -> { all.add(p); halfDetail.add(p); }
                    default -> all.add(p);
                }
            }
        }

        void restrict(Entity entity, boolean detail, int index, boolean forLow) {
            if (run.viewer != null) {
                entity.setVisibleByDefault(false);
                for (Player p : all) if (forLow || !low.contains(p)) p.showEntity(scope.plugin(), entity);
                return;
            }
            for (Player p : off) p.hideEntity(scope.plugin(), entity);
            if (!forLow) for (Player p : low) p.hideEntity(scope.plugin(), entity);
            if (detail) {
                for (Player p : noDetail) p.hideEntity(scope.plugin(), entity);
                if (index % 2 == 0) for (Player p : halfDetail) p.hideEntity(scope.plugin(), entity);
            }
        }

        /** 能看到这个燃放、并且离得不太远的玩家。 */
        List<Player> near(Location at, Event e) {
            List<Player> list = new ArrayList<>();
            for (Player p : all) {
                if (sees(p, e) && p.getWorld() == at.getWorld()
                    && p.getLocation().distanceSquared(at) <= config.viewDistance() * config.viewDistance()) list.add(p);
            }
            return list;
        }

        boolean sees(Player p, Event e) {
            if (e.low() == Show.Low.NONE && low.contains(p)) return false;
            return !e.detail() || !noDetail.contains(p) && !(e.index() % 2 == 0 && halfDetail.contains(p));
        }
    }

    /** 升空时的彩色光尾：每 tick 在火箭后方撒几点缓缓下落的光。 */
    private final class Tail {
        private final Firework rocket;
        private final Event event;
        private final Vec step;
        private final Color color;

        Tail(Firework rocket, Event event, Vec step, Color color) {
            this.rocket = rocket;
            this.event = event;
            this.step = step;
            this.color = color;
        }

        /** 返回 false 表示火箭已经爆炸。 */
        boolean tick(Audience audience, int[] left) {
            if (!rocket.isValid()) return false;
            if (left[0] < 1) return true;
            left[0]--;
            Location at = rocket.getLocation().subtract(step.x() * 0.5, step.y() * 0.5, step.z() * 0.5);
            light(audience.near(at, event), at, at.clone().subtract(0, 2, 0), 22, color, 3, 0.2);
            return true;
        }
    }

    /** 一处光点，从 from 匀速飞到 to，正好存在 life tick。旧客户端没有这种粒子，用原地的粉尘代替。 */
    private void light(List<Player> viewers, Location from, Location to, int life, Color color, int count, double blur) {
        Particle.Trail trail = new Particle.Trail(to, color, life);
        for (Player p : viewers) {
            if (legacy.test(p)) {
                p.spawnParticle(Particle.DUST, from.getX(), from.getY(), from.getZ(), 1, 0, 0, 0, 0, new Particle.DustOptions(color, 2.5f), true);
            } else {
                p.spawnParticle(Particle.TRAIL, from.getX(), from.getY(), from.getZ(), count, blur, blur, blur, 0, trail, true);
            }
        }
    }

    /** 巨玉的声音：开头几声低沉的大响叠在一起，接一串错开的爆炸，最后是噼啪的闪烁声。 */
    private record Boom(int tick, Sound sound, float volume, float pitch) {}

    private static final List<Boom> BOOMS = List.of(
        new Boom(0, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1, 0.5f),
        new Boom(0, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST_FAR, 1, 0.6f),
        new Boom(2, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 0.9f, 0.7f),
        new Boom(5, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.8f, 0.8f),
        new Boom(8, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST_FAR, 0.8f, 0.9f),
        new Boom(12, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.7f, 1),
        new Boom(15, Sound.ENTITY_FIREWORK_ROCKET_BLAST_FAR, 0.7f, 0.8f),
        new Boom(20, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST_FAR, 0.6f, 1.1f),
        new Boom(26, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.8f, 1),
        new Boom(36, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE_FAR, 0.7f, 0.9f));

    /** 粒子图案：每个点先飞入，再停留或旋转，最后飞出。每个点只在需要时发送一次，由客户端负责移动。 */
    private final class PatternShow {
        private static final int STILL_TICKS = 40, SPIN_TICKS = 10, OVERLAP = 4, STEP = 4, TWINKLE_TICKS = 6, EMBER_TICKS = 14;
        private final Run run;
        private final Event event;
        private final Shell shell;
        private final Location center;
        private final int enter, holdEnd, end;
        /** due 是下一次需要发送的时刻，stage：0 未出现，1 停留，2 已飞出。 */
        private final int[] due, stage;
        private final double cosLean, sinLean;
        private int cursor;
        private final boolean ember;
        /** 保留多少比例的光点，-1 表示还没确定。人多带宽紧时变小。 */
        private double keep = -1;
        private int booms;

        PatternShow(Run run, Event event) {
            this.run = run;
            this.event = event;
            this.shell = event.shell();
            this.center = run.world(event.from());
            this.enter = Math.max(1, (int) Math.round(shell.enter() * 20));
            this.ember = shell.in() == null && shell.streak() && shell.hold() <= 0;
            this.holdEnd = enter + (int) Math.round((shell.reveal() + shell.hold()) * 20) + (ember ? EMBER_TICKS : 0);
            this.end = holdEnd + (shell.out() != null ? (int) Math.ceil(shell.exit() * 20) : shell.to().isEmpty() ? 0 : 10);
            int n = shell.dots().size();
            this.due = new int[n];
            this.stage = new int[n];
            for (int i = 0; i < n; i++) due[i] = (int) (shell.reveal() * 20 * i / n);
            this.cosLean = Math.cos(Math.toRadians(shell.lean()));
            this.sinLean = Math.sin(Math.toRadians(shell.lean()));
        }

        /** 第 t tick 时第 i 个点的位置。飞入期间就按落点时刻的角度计算，衔接处不会跳。 */
        private Location at(int i, double t) {
            Show.Dot d = shell.dots().get(i);
            double a = Math.toRadians(shell.spin() * Math.max(0, t - (shell.in() == null ? enter : 0)) / 20), c = Math.cos(a), s = Math.sin(a);
            double x = d.x() * c - d.z() * s, z = d.x() * s + d.z() * c;
            double grow = shell.in() == Show.In.BURST ? 1 - Math.pow(1 - Math.clamp((t - start(i)) / enter, 0, 1), 3) : 1, fall = 0;
            if (shell.out() == Show.Out.FALL) {
                double v = Math.clamp(leave(i, t), 0, 1);
                fall = shell.drop() * Math.pow(v, 1.6);
                grow *= 1 + 0.12 * v;
            }
            return world(new Vec(x * grow, (d.y() * cosLean - z * sinLean) * grow - fall, (d.y() * sinLean + z * cosLean) * grow));
        }

        /** 每个点固定的参差值，0 到 1。网页预览用同一公式。 */
        private static double vary(int i) {
            return ((i * 7) % 10) / 9.0;
        }

        private int start(int i) {
            return (int) (shell.reveal() * 20 * i / shell.dots().size());
        }

        /** 退场进度，1 表示已经熄灭。各点熄灭的时间略有先后。 */
        private double leave(int i, double t) {
            return (t - holdEnd) / (shell.exit() * 20 * (0.7 + 0.3 * vary(i)));
        }

        /** 第 t tick 时的亮度。粒子不能半透明，靠压暗颜色融进夜空。 */
        private double glow(int i, double t) {
            double k = 1;
            if (shell.in() == Show.In.FADE) {
                double late = 0.45 * vary(i);
                k = Math.clamp(((t - start(i)) / enter - late) / (1 - late), 0, 1);
            }
            double v = Math.clamp(leave(i, t), 0, 1);
            return shell.out() == null ? k : k * (shell.out() == Show.Out.FALL ? 1 - v * v : 1 - v);
        }

        private static Color mix(Color a, Color b, double k) {
            return Color.fromRGB((int) (a.getRed() + (b.getRed() - a.getRed()) * k),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * k), (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * k));
        }

        /** 内置进出场的一小段：从现在的位置飞到 STEP tick 之后的位置，返回下一段的时刻。 */
        private int hop(int i, int t, Color color, List<Player> viewers) {
            boolean bursting = shell.in() == Show.In.BURST && t < holdEnd;
            // 刚炸开时飞得快，要密一些；后面变慢，拉长间隔省流量
            double u = (double) (t - start(i)) / enter;
            int step = bursting ? u < 0.35 ? STEP : STEP * 2 : shell.out() == Show.Out.FALL && t >= holdEnd ? STEP + 2 : STEP;
            double glow = glow(i, t + step / 2.0);
            if (glow <= 0.04) return t + STEP / 2;
            if (shell.fade() != null) color = mix(color, Color.fromRGB(shell.fade()), Math.clamp((u - 0.3) / 0.6, 0, 1));
            if (bursting) color = mix(Color.WHITE, color, Math.min(1, 6 * u));
            else if (shell.twinkle() && t >= holdEnd) {
                if (Math.random() < 0.4) return t + step;
                if (Math.random() < 0.3) color = Color.WHITE;
            }
            // 光丝：寿命远长于间隔，前后几段叠在一起连成线
            light(viewers, at(i, t), at(i, t + step), shell.streak() ? step + STEP * 3 : step + 2, mix(NIGHT, color, glow),
                shell.streak() ? 3 : 2, shell.streak() ? 0.18 : 0.12);
            return t + step;
        }

        private Location world(Vec v) {
            Vec r = v.times(shell.size()).rotate(run.show.yaw);
            return center.clone().add(r.x(), r.y(), r.z());
        }

        /** 返回 true 表示放完了。left 是本场演出本 tick 剩余的点数预算。 */
        boolean tick(long now, Audience audience, int[] left) {
            int t = (int) ((now - event.ms()) / 50), n = shell.dots().size();
            if (t >= end) return true;
            List<Player> viewers = audience.near(center, event);
            if (viewers.isEmpty()) return false;
            // 原地渐显的文字、LOGO、星空不减，否则看不清
            if (keep < 0) keep = shell.in() == Show.In.FADE ? 1 : Math.clamp(budget(audience.all.size()) / 150.0, 0.4, 1);
            boolean leaving = t >= holdEnd;
            while (shell.boom() && booms < BOOMS.size() && t >= BOOMS.get(booms).tick()) {
                Boom b = BOOMS.get(booms++);
                for (Player p : viewers) p.playSound(p, b.sound(), SoundCategory.AMBIENT, b.volume(), b.pitch());
            }
            for (int k = 0; k < n; k++) {
                int i = (cursor + k) % n;
                if (left[0] <= 0) {
                    cursor = i;
                    break;
                }
                if (keep < 1 && i * 0.618034 % 1 >= keep) continue;
                Color color = Color.fromRGB(shell.dots().get(i).color());
                if (leaving && shell.out() != null) {
                    // 渐隐途中 due 可能还停在停留段，从退场开始重新排，并错开到不同 tick
                    if (stage[i] != 2) {
                        stage[i] = 2;
                        due[i] = holdEnd + i % STEP;
                    }
                    if (t < due[i] || leave(i, t) >= 1) continue;
                    due[i] = hop(i, t, color, viewers);
                } else if (leaving) {
                    if (stage[i] == 2 || shell.to().isEmpty()) continue;
                    stage[i] = 2;
                    // 长短略有参差，散开时更自然
                    int life = Math.max(2, (int) (shell.exit() * 20 * (0.75 + 0.25 * ((i * 7) % 10) / 9.0)));
                    light(viewers, at(i, holdEnd), world(shell.to().get(i)), life, color, 2, 0.12);
                } else if (t < due[i]) {
                    continue;
                } else if (shell.in() != null && t < start(i) + enter) {
                    due[i] = Math.min(hop(i, t, color, viewers), shell.hold() > 0 ? start(i) + enter : Integer.MAX_VALUE);
                } else if (shell.in() != null && shell.hold() <= 0) {
                    due[i] = Integer.MAX_VALUE;
                } else if (shell.twinkle() && (shell.in() != null || stage[i] != 0)) {
                    due[i] = t + TWINKLE_TICKS;
                    if (Math.random() < 0.45) continue;
                    light(viewers, at(i, t), at(i, t + TWINKLE_TICKS), TWINKLE_TICKS, Math.random() < 0.35 ? Color.WHITE : color, 1, 0.05);
                } else if (stage[i] == 0 && shell.in() == null) {
                    stage[i] = 1;
                    int life = Math.max(1, enter - (t - due[i]));
                    Location from = shell.from().isEmpty() ? center : world(shell.from().get(i));
                    boolean hold = shell.hold() > 0;
                    light(viewers, from, at(i, t + life), life + (hold ? 1 : 0), color, 2, 0.12);
                    due[i] = hold || ember ? t + life : Integer.MAX_VALUE;
                    // 半程再留一点光，看起来是一条线而不是一个点
                    if (ember) {
                        left[0]--;
                        light(viewers, from, from.clone().add(at(i, t + life)).multiply(0.5), life, mix(NIGHT, color, 0.7), 1, 0.1);
                    }
                } else if (ember) {
                    light(viewers, at(i, t), at(i, t).subtract(0, 1.6, 0), EMBER_TICKS, mix(NIGHT, color, 0.45), 1, 0.1);
                    due[i] = Integer.MAX_VALUE;
                } else {
                    // 第一次停留的时长错开，避免所有点挤在同一 tick 刷新
                    int step = shell.spin() != 0 ? SPIN_TICKS : STILL_TICKS;
                    if (t <= enter + shell.reveal() * 20 + 2) step = step / 2 + i % step;
                    int life = Math.min(step + (shell.spin() != 0 ? 1 : OVERLAP), holdEnd - t + 1);
                    light(viewers, at(i, t), at(i, t + life), life, color, 2, 0.12);
                    due[i] = t + step;
                }
                left[0]--;
            }
            return false;
        }
    }
}
