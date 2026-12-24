package cn.slatt.fireworks.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 一场演出里的观众互动：看向夜空挥手放烟花、聊天祝福上天、给在场的人点名。每一发都带着玩家名字。
 * 数量单独限速，不占用演出本身的火箭上限。只在主线程调用。
 */
final class Crowd {
    /** 每秒最多几发，人多时每个人的间隔随之变长。 */
    private static final double RATE = 12;
    private static final int RISE_TICKS = 12, NAME_TICKS = 56, CLICK_NAME_TICKS = 34, FADE_TICKS = 8;
    private static final long CLICK_MS = 1500, WISH_MS = 6000, ROLL_MS = 14_000;
    /** 点名用的格子：方位角和仰角。 */
    private static final int[] ROLL_SIDE = {-46, -23, 0, 23, 46}, ROLL_UP = {22, 35, 48};

    private record Name(TextDisplay entity, int from, int stay) {}

    private final Stage.Run run;
    private final Show.Crowd plan;
    private final World world;
    private final Config config;
    private final Map<UUID, Long> clickAt = new HashMap<>(), wishAt = new HashMap<>();
    private final List<Entity> rockets = new ArrayList<>();
    private final List<Name> names = new ArrayList<>();
    private final Deque<Player> roll = new ArrayDeque<>();
    private final Deque<int[]> slots = new ArrayDeque<>();
    private long rollNext, rollGap;
    private boolean rolled, told;
    private int tick, window = -1, shots;
    private double tokens;

    Crowd(Stage.Run run, Show.Crowd plan, Config config) {
        this.config = config;
        this.run = run;
        this.plan = plan;
        this.world = run.show.world;
    }

    /** 点名最晚在开始后多久全部熄灭。 */
    static long rollEnd(long from) {
        return from + ROLL_MS + 5000;
    }

    void tick(long now, List<Player> players) {
        tick++;
        tokens = Math.min(3, tokens + RATE / 20);
        rockets.removeIf(r -> !r.isValid());
        names.removeIf(n -> !fade(n));

        int w = plan.window(now);
        if (w != window) {
            window = w;
            if (w >= 0) title(players, "<gradient:#ffcf5c:#ff5fa8>轮到你了</gradient>", "<white>看向夜空，<yellow>点左键</yellow>放出你的烟花");
        }
        if (w >= 0 && tick % 10 == 0) {
            long left = (plan.free().get(w)[1] - now) / 1000;
            for (Player p : players) {
                long wait = clickAt.getOrDefault(p.getUniqueId(), 0L) - now;
                hint(p, wait > 0 ? "<gray>装填中……" : "<yellow>看向夜空，点左键放烟花</yellow> <gray>还剩 " + left + " 秒");
            }
        }
        // 刚开始时大家都看着天，过几秒再说
        if (!told && !config.wishes().isEmpty() && now >= plan.chatFrom() + 5000 && now < plan.chatTo()) {
            told = true;
            for (Player p : players) p.sendRichMessage(config.prefix() + " <yellow>在聊天里发“" + config.wishes().getFirst() + "”，你的名字会和烟花一起飞上夜空");
        }
        if (!rolled && plan.roll() >= 0 && now >= plan.roll()) {
            rolled = true;
            List<Player> all = new ArrayList<>(players);
            Collections.shuffle(all);
            // 从中途开始放时，点名早已过去就不补
            if (now < plan.roll() + 2000 && !all.isEmpty()) {
                roll.addAll(all);
                rollGap = Math.min(700, ROLL_MS / all.size());
                rollNext = now + 1500;
                title(players, "", "<gradient:#ffcf5c:#ff5fa8>" + config.rollTitle() + "</gradient>");
            }
        }
        while (!roll.isEmpty() && now >= rollNext) {
            rollNext += rollGap;
            Player p = roll.poll();
            if (!p.isOnline()) continue;
            if (slots.isEmpty()) {
                List<int[]> all = new ArrayList<>();
                for (int side : ROLL_SIDE) for (int up : ROLL_UP) all.add(new int[] {side, up});
                Collections.shuffle(all);
                slots.addAll(all);
            }
            int[] s = slots.poll();
            shoot(p, eye().add(aim(s[0], s[1]).multiply(58)), NAME_TICKS);
        }
    }

    /** 玩家挥手：在他看的方向放一发。 */
    void click(Player p, long now) {
        if (plan.window(now) < 0 || tokens < 1 || clickAt.getOrDefault(p.getUniqueId(), 0L) > now) return;
        Vector d = p.getEyeLocation().getDirection();
        // 平视或看着地面时抬高一点，免得炸在人群里
        if (d.getY() < 0.2) d.setY(0.2).normalize();
        Location at = clear(p.getEyeLocation(), d, 55);
        if (at == null) {
            hint(p, "<#ff8a2b>这个方向被挡住了，换个角度");
            clickAt.put(p.getUniqueId(), now + 500);
            return;
        }
        tokens--;
        clickAt.put(p.getUniqueId(), now + (long) Math.max(CLICK_MS, world.getPlayerCount() / RATE * 1100));
        shoot(p, at, CLICK_NAME_TICKS);
    }

    /** 玩家在聊天里说了祝福：烟花开在两侧，不挡正中的画面。 */
    void wish(Player p, long now) {
        if (now < plan.chatFrom() || now > plan.chatTo() || tokens < 1 || wishAt.getOrDefault(p.getUniqueId(), 0L) > now) return;
        for (int i = 0; i < 6; i++) {
            double side = (56 + Math.random() * 18) * (Math.random() < 0.5 ? -1 : 1);
            Location at = clear(eye(), aim(side, 14 + Math.random() * 30), 60);
            if (at == null) continue;
            tokens--;
            wishAt.put(p.getUniqueId(), now + WISH_MS);
            shoot(p, at, NAME_TICKS);
            return;
        }
    }

    void close() {
        rockets.forEach(Entity::remove);
        names.forEach(n -> n.entity.remove());
        rockets.clear();
        names.clear();
    }

    private Location eye() {
        return run.world(plan.eye());
    }

    /** 从观众席看出去的方向，side 向右为正，单位度。 */
    private Vector aim(double side, double up) {
        double a = Math.toRadians(side), b = Math.toRadians(up);
        Vec v = new Vec(Math.sin(a) * Math.cos(b), Math.sin(b), Math.cos(a) * Math.cos(b)).rotate(run.show.yaw);
        return new Vector(v.x(), v.y(), v.z());
    }

    /** 沿方向走 distance 格；被建筑挡住就停在前面几格，太近则返回 null。 */
    private Location clear(Location from, Vector direction, double distance) {
        RayTraceResult hit = world.rayTraceBlocks(from, direction, distance + 4, FluidCollisionMode.NEVER, true);
        double d = hit == null ? distance : Math.min(distance, hit.getHitPosition().distance(from.toVector()) - 5);
        return d < 22 ? null : from.clone().add(direction.clone().multiply(d));
    }

    private void shoot(Player p, Location at, int stay) {
        if (!world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) return;
        float hue = (p.getUniqueId().hashCode() & 0xffff) / 65536f;
        Color main = hsb(hue, 0.75f), other = hsb(hue + 0.12f, 0.45f);
        FireworkEffect.Type[] types = {FireworkEffect.Type.BALL_LARGE, FireworkEffect.Type.STAR, FireworkEffect.Type.BURST, FireworkEffect.Type.BALL_LARGE};
        int k = shots++ % types.length;
        List<FireworkEffect> effects = List.of(
            FireworkEffect.builder().with(types[k]).withColor(main).withFade(other).trail(k == 2).build(),
            FireworkEffect.builder().with(FireworkEffect.Type.BALL).withColor(other, Color.WHITE).flicker(true).build());
        RayTraceResult roof = world.rayTraceBlocks(at, new Vector(0, -1, 0), 16, FluidCollisionMode.NEVER, true);
        double rise = roof == null ? 16 : Math.max(1, at.getY() - roof.getHitPosition().getY() - 1);
        rockets.add(run.crowdRocket(at.clone().subtract(0, rise, 0), rise / RISE_TICKS, RISE_TICKS, effects));

        names.add(new Name(world.spawn(at.clone().add(0, 1, 0), TextDisplay.class, t -> {
            t.addScoreboardTag(Stage.TAG);
            t.setPersistent(false);
            t.text(Component.text(p.getName(), TextColor.color(mix(main).asRGB())));
            t.setBillboard(Display.Billboard.CENTER);
            t.setBrightness(new Display.Brightness(15, 15));
            t.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            t.setShadowed(true);
            t.setViewRange(4);
            t.setTextOpacity((byte) 4);
            t.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(9), new Quaternionf()));
            run.showOnly(t);
        }), tick + RISE_TICKS, stay));
    }

    /** 名字渐显、停留、渐隐。透明度低于一成时客户端不画，0 到 3 会被当成不透明，所以从 4 起。 */
    private boolean fade(Name n) {
        int t = tick - n.from;
        if (t >= n.stay + FADE_TICKS || !n.entity.isValid()) {
            n.entity.remove();
            return false;
        }
        if (t >= 0 && t <= FADE_TICKS || t >= n.stay) {
            double k = t < n.stay ? (double) t / FADE_TICKS : 1 - (double) (t - n.stay) / FADE_TICKS;
            n.entity.setTextOpacity((byte) (int) (4 + 251 * k));
        }
        return true;
    }

    private static Color hsb(float hue, float saturation) {
        return Color.fromRGB(java.awt.Color.HSBtoRGB(hue, saturation, 1) & 0xffffff);
    }

    /** 名字比烟花浅一些，亮光里也看得清。 */
    private static Color mix(Color c) {
        return Color.fromRGB((c.getRed() + 255) / 2, (c.getGreen() + 255) / 2, (c.getBlue() + 255) / 2);
    }

    private static void hint(Audience player, String text) {
        player.sendActionBar(MiniMessage.miniMessage().deserialize(text));
    }

    private static void title(List<Player> players, String title, String subtitle) {
        MiniMessage mm = MiniMessage.miniMessage();
        Title t = Title.title(mm.deserialize(title), mm.deserialize(subtitle),
            Title.Times.times(java.time.Duration.ofMillis(400), java.time.Duration.ofMillis(2600), java.time.Duration.ofMillis(600)));
        for (Audience p : players) p.showTitle(t);
    }
}
