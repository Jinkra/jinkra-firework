package cn.slatt.fireworks.core;

import cn.slatt.fireworks.core.Plan.Event;
import cn.slatt.fireworks.core.Show.Burst;
import cn.slatt.fireworks.core.Show.Shell;
import cn.slatt.fireworks.core.Store.Placement;
import cn.slatt.fireworks.loader.Scope;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.util.Vector;

/** 播放引擎：按真实时间推进演出，并执行数量上限和降级。除注明外都在主线程调用。 */
final class Stage {
    private static final String TAG = "jinkrafireworks";
    private static final int GROW_REFRESH = 8, HOLD_REFRESH = 16;

    private final Scope scope;
    private final Store store;
    private final Config config;
    private final Announcer announcer;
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

    final class Run {
        final Prepared show;
        final UUID viewer;
        private final long startNanos;
        private final List<Firework> rockets = new ArrayList<>();
        private final List<PatternShow> patterns = new ArrayList<>();
        private final List<Tail> tails = new ArrayList<>();
        private int next;
        int launched, dropped;

        private Run(Prepared show, long position, long skipBefore, UUID viewer) {
            this.show = show;
            this.viewer = viewer;
            this.startNanos = System.nanoTime() - position * 1_000_000L;
            while (next < show.plan.events().size() && show.plan.events().get(next).ms() < skipBefore) next++;
        }

        long position() {
            return (System.nanoTime() - startNanos) / 1_000_000L;
        }

        private boolean tick() {
            long now = position();
            List<Event> events = show.plan.events();
            Audience audience = new Audience(this);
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
            int[] left = {config.patternDotsPerTick()};
            tails.removeIf(t -> !t.tick(audience, left));
            patterns.removeIf(p -> p.tick(now, audience, left));
            return next >= events.size() && patterns.isEmpty() && now >= show.plan.end();
        }

        private void fire(Event e, Audience audience) {
            Location at = world(e.from());
            switch (e.type()) {
                // 巨型和图案的升空火箭不带爆炸，爆炸由后面的事件负责
                case ROCKET -> launch(at, e.step().rotate(show.yaw), e.ticks(),
                    e.shell().kind() == Show.Kind.ROCKET ? effects(e.shell()) : List.of(), false, e, audience);
                case CLUSTER -> {
                    for (int i = 0; i < e.shell().count(); i++) {
                        Vec d = Plan.cluster(e.shell(), i).rotate(show.yaw);
                        launch(at.clone().add(d.x(), d.y(), d.z()), new Vec(0, 0, 0), e.ticks(), effects(e.shell()), true, e, audience);
                    }
                }
                case GLYPH -> launch(at, new Vec(0, 0, 0), e.ticks(), List.of(FireworkEffect.builder()
                    .with(FireworkEffect.Type.BALL).withColor(Color.fromRGB(e.dot().color())).build()), true, e, audience);
                case PATTERN -> patterns.add(new PatternShow(this, e));
            }
            launched++;
        }

        private void launch(Location at, Vec step, int ticks, List<FireworkEffect> fx, boolean silent, Event e, Audience audience) {
            Firework rocket = show.world.spawn(at, Firework.class, f -> {
                f.addScoreboardTag(TAG);
                f.setPersistent(false);
                f.setSilent(silent);
                FireworkMeta meta = f.getFireworkMeta();
                meta.addEffects(fx);
                f.setFireworkMeta(meta);
                f.setShotAtAngle(true); // 匀速直线，落点与编辑器一致
                f.setVelocity(new Vector(step.x(), step.y(), step.z()));
                f.setTicksToDetonate(ticks);
                audience.restrict(f, e);
            });
            rockets.add(rocket);
            if (e.type() == Plan.Type.ROCKET && e.shell().tail() != null) {
                tails.add(new Tail(rocket, e, step, new Particle.DustOptions(Color.fromRGB(e.shell().tail()), 2.5f)));
            }
            spawnedThisTick++;
        }

        private Location world(Vec v) {
            Vec r = v.rotate(show.yaw);
            return show.origin.clone().add(r.x(), r.y(), r.z());
        }

        private void finish() {
            rockets.forEach(Entity::remove);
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
        private final List<Player> all = new ArrayList<>(), noDetail = new ArrayList<>(), halfDetail = new ArrayList<>(), off = new ArrayList<>();

        Audience(Run run) {
            this.run = run;
            if (run.viewer != null) {
                Player p = Bukkit.getPlayer(run.viewer);
                if (p != null) all.add(p);
                return;
            }
            for (Player p : run.show.world.getPlayers()) {
                switch (store.quality(p.getUniqueId().toString())) {
                    case "off" -> off.add(p);
                    case "low" -> { all.add(p); noDetail.add(p); }
                    case "mid" -> { all.add(p); halfDetail.add(p); }
                    default -> all.add(p);
                }
            }
        }

        void restrict(Entity entity, Event e) {
            if (run.viewer != null) {
                entity.setVisibleByDefault(false);
                for (Player p : all) p.showEntity(scope.plugin(), entity);
                return;
            }
            for (Player p : off) p.hideEntity(scope.plugin(), entity);
            if (e.detail()) {
                for (Player p : noDetail) p.hideEntity(scope.plugin(), entity);
                if (e.index() % 2 == 0) for (Player p : halfDetail) p.hideEntity(scope.plugin(), entity);
            }
        }

        boolean sees(Player p, Event e) {
            return !e.detail() || !noDetail.contains(p) && !(e.index() % 2 == 0 && halfDetail.contains(p));
        }
    }

    /** 升空时的彩色光尾：每 tick 在火箭位置和半步之前各留一点。 */
    private final class Tail {
        private final Firework rocket;
        private final Event event;
        private final Vec step;
        private final Particle.DustOptions color;

        Tail(Firework rocket, Event event, Vec step, Particle.DustOptions color) {
            this.rocket = rocket;
            this.event = event;
            this.step = step;
            this.color = color;
        }

        /** 返回 false 表示火箭已经爆炸。 */
        boolean tick(Audience audience, int[] left) {
            if (!rocket.isValid()) return false;
            if (left[0] < 2) return true;
            left[0] -= 2;
            Location at = rocket.getLocation();
            for (Player p : audience.all) {
                if (!audience.sees(p, event) || p.getWorld() != at.getWorld()
                    || p.getLocation().distanceSquared(at) > config.viewDistance() * config.viewDistance()) continue;
                for (double k = 0; k < 1; k += 0.5) {
                    p.spawnParticle(Particle.DUST, at.getX() - step.x() * k, at.getY() - step.y() * k,
                        at.getZ() - step.z() * k, 1, 0, 0, 0, 0, color, true);
                }
            }
            return true;
        }
    }

    /** 用彩色粉尘画出的图案，分散在多个 tick 里反复刷新。 */
    private final class PatternShow {
        private static final long GROW_MS = 400;
        private final Event event;
        private final Location center;
        private final Vec right;
        private final Particle.DustOptions[] colors;

        PatternShow(Run run, Event event) {
            this.event = event;
            this.center = run.world(event.from());
            this.right = new Vec(1, 0, 0).rotate(run.show.yaw);
            this.colors = event.shell().dots().stream()
                .map(d -> new Particle.DustOptions(Color.fromRGB(d.color()), 3f)).toArray(Particle.DustOptions[]::new);
        }

        /** 返回 true 表示放完了。left 是本场演出本 tick 剩余的点数预算。 */
        boolean tick(long now, Audience audience, int[] left) {
            double age = now - event.ms();
            if (age >= event.shell().hold() * 1000) return true;
            double t = Math.min(1, age / GROW_MS), scale = event.shell().size() * (1 - (1 - t) * (1 - t));
            List<Player> viewers = new ArrayList<>();
            for (Player p : audience.all) {
                if (audience.sees(p, event) && p.getWorld() == center.getWorld()
                    && p.getLocation().distanceSquared(center) <= config.viewDistance() * config.viewDistance()) viewers.add(p);
            }
            if (viewers.isEmpty()) return false;
            List<Show.Dot> dots = event.shell().dots();
            // 粉尘至少存在 24 tick，展开完成后可以放慢刷新，减少一半数据包
            int refresh = age < 2 * GROW_MS ? GROW_REFRESH : HOLD_REFRESH;
            for (int i = tick % refresh; i < dots.size() && left[0] > 0; i += refresh, left[0]--) {
                Show.Dot d = dots.get(i);
                double x = center.getX() + right.x() * d.x() * scale, y = center.getY() + d.y() * scale,
                    z = center.getZ() + right.z() * d.x() * scale;
                for (Player p : viewers) p.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, colors[i], true);
            }
            return false;
        }
    }
}
