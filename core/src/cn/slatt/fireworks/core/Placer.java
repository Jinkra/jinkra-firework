package cn.slatt.fireworks.core;

import cn.slatt.fireworks.core.Store.Placement;
import cn.slatt.fireworks.loader.Scope;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** 游戏内选点：跟随准星的范围框，只有操作者自己看得到。 */
final class Placer {
    private static final int REACH = 96, FLOAT_DISTANCE = 40;
    private final Scope scope;
    private final Store store;
    private final Map<UUID, Session> sessions = new HashMap<>();
    private int tick;

    private final class Session {
        final String id;
        final Plan plan;
        final List<BlockDisplay> parts = new ArrayList<>();
        /** 标出观众在哪一侧，始终面向操作者。 */
        TextDisplay label;
        double yaw;
        Location at;
        /** 大于 0 时只是查看已保存的位置，到这个 tick 消失。 */
        int expires;
        int lastClick;
        Boolean red;

        Session(String id, Plan plan) {
            this.id = id;
            this.plan = plan;
        }

        void close() {
            parts.forEach(BlockDisplay::remove);
            if (label != null) label.remove();
            label = null;
        }
    }

    Placer(Scope scope, Store store) {
        this.scope = scope;
        this.store = store;
        scope.onClose(() -> {
            sessions.values().forEach(Session::close);
            sessions.clear();
        });
        scope.everyTick(this::tick);
        scope.on(PlayerInteractEvent.class, EventPriority.LOWEST, this::click);
        scope.on(PlayerQuitEvent.class, EventPriority.MONITOR, e -> cancel(e.getPlayer()));
    }

    private Session open(Player p, String id) {
        Store.Entry entry = store.show(id);
        if (entry == null) throw new IllegalArgumentException("没有这场演出：" + id);
        if (entry.plan() == null) throw new IllegalArgumentException("演出里还没有燃放条目");
        cancel(p);
        Session s = new Session(id, entry.plan());
        sessions.put(p.getUniqueId(), s);
        return s;
    }

    void place(Player p, String id) {
        Session s = open(p, id);
        s.yaw = Math.round(p.getYaw() / 15) * 15;
        p.sendRichMessage("<aqua>选点 " + id + "</aqua>：左键确认，右键旋转 15°（潜行右键反向），潜行左键取消。箭头所指是<yellow>远离观众</yellow>的方向");
    }

    /** 只改朝向，位置不变。返回新的朝向。 */
    double face(String id, double yaw) throws IOException {
        Placement at = store.placement(id);
        if (at == null) throw new IllegalArgumentException("还没有选点，请先执行 /jfw place " + id);
        double fixed = (yaw % 360 + 360) % 360;
        store.place(id, new Placement(at.world(), at.x(), at.y(), at.z(), fixed));
        return fixed;
    }

    void preview(Player p, String id) {
        Placement at = store.placement(id);
        if (at == null) throw new IllegalArgumentException("还没有选点，请先执行 /jfw place " + id);
        World w = Bukkit.getWorld(at.world());
        if (w != p.getWorld()) throw new IllegalArgumentException("这场演出在另一个世界：" + at.world());
        Session s = open(p, id);
        s.at = new Location(w, at.x(), at.y(), at.z());
        s.yaw = at.yaw();
        s.expires = tick + 20 * 20;
        draw(p, s);
    }

    void cancel(Player p) {
        Session s = sessions.remove(p.getUniqueId());
        if (s != null) s.close();
    }

    private void tick() {
        tick++;
        if (tick % 2 != 0 || sessions.isEmpty()) return;
        for (Iterator<Map.Entry<UUID, Session>> it = sessions.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Session s = e.getValue();
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null || s.expires > 0 && (tick > s.expires || p.getWorld() != s.at.getWorld())) {
                s.close();
                it.remove();
            } else if (s.expires == 0) {
                if (s.at != null && s.at.getWorld() != p.getWorld()) {
                    s.close();
                    s.parts.clear();
                }
                s.at = target(p);
                draw(p, s);
                // 按 Audience 调用，避开 Player 上依赖 bungee 库的旧重载
                ((net.kyori.adventure.audience.Audience) p).sendActionBar(net.kyori.adventure.text.Component.text(String.format("%s  %.0f %.0f %.0f  朝向 %.0f°  范围 %.0f×%.0f×%.0f",
                    s.id, s.at.getX(), s.at.getY(), s.at.getZ(), ((s.yaw % 360) + 360) % 360,
                    s.plan.max().x() - s.plan.min().x(), s.plan.max().y() - s.plan.min().y(), s.plan.max().z() - s.plan.min().z())));
            }
        }
    }

    private static Location target(Player p) {
        Location eye = p.getEyeLocation();
        RayTraceResult hit = p.getWorld().rayTraceBlocks(eye, eye.getDirection(), REACH, FluidCollisionMode.ALWAYS, true);
        Vector v = hit != null ? hit.getHitPosition() : eye.toVector().add(eye.getDirection().multiply(FLOAT_DISTANCE));
        return new Location(p.getWorld(), Math.floor(v.getX()) + 0.5, Math.round(v.getY()), Math.floor(v.getZ()) + 0.5);
    }

    private void click(PlayerInteractEvent e) {
        Session s = sessions.get(e.getPlayer().getUniqueId());
        if (s == null || e.getAction() == Action.PHYSICAL) return;
        if (s.expires > 0) {
            if (e.getAction().isRightClick() && s.lastClick != tick) {
                s.lastClick = tick;
                e.getPlayer().sendRichMessage("<yellow>这个位置已经保存，右键不会再旋转。要改方向：站在观众的位置看向烟花，输入 /jfw face " + s.id);
            }
            return;
        }
        e.setCancelled(true);
        // 对着方块右键会触发两只手各一次，同一 tick 只算一次
        if (s.lastClick == tick) return;
        s.lastClick = tick;
        Player p = e.getPlayer();
        if (e.getAction().isRightClick()) {
            s.yaw += p.isSneaking() ? -15 : 15;
        } else if (p.isSneaking()) {
            cancel(p);
            p.sendRichMessage("<yellow>已取消选点");
        } else if (s.at != null) {
            confirm(p, s);
        }
    }

    private void confirm(Player p, Session s) {
        try {
            store.place(s.id, new Placement(s.at.getWorld().getName(), s.at.getX(), s.at.getY(), s.at.getZ(), ((s.yaw % 360) + 360) % 360));
        } catch (IOException ex) {
            scope.log().log(java.util.logging.Level.SEVERE, "保存选点失败", ex);
            p.sendRichMessage("<red>保存失败，原因见控制台");
            return;
        }
        s.expires = tick + 20 * 10;
        p.sendRichMessage("<green>已保存 " + s.id + " 的位置，朝向 " + Math.round((s.yaw % 360 + 360) % 360) + "°。<white>/jfw test " + s.id + " 可以只给自己试放");
        if (outside(s)) p.sendRichMessage("<red>注意：范围超出了世界高度，超出部分可能看不到");
        int blocked = blocked(s);
        if (blocked > 0) p.sendRichMessage("<red>注意：有 " + blocked + " 条升空路线被方块挡住，火箭会停在方块下面爆炸");
    }

    private static boolean outside(Session s) {
        World w = s.at.getWorld();
        return s.at.getY() + s.plan.max().y() > w.getMaxHeight() || s.at.getY() + s.plan.min().y() < w.getMinHeight();
    }

    private static int blocked(Session s) {
        Set<String> checked = new HashSet<>();
        int n = 0;
        for (Plan.Event e : s.plan.events()) {
            if (e.type() != Plan.Type.ROCKET || !checked.add(e.from() + "" + e.step()) || checked.size() > 300) continue;
            Vec from = e.from().rotate(s.yaw), step = e.step().rotate(s.yaw);
            Vector dir = new Vector(step.x(), step.y(), step.z());
            Location start = s.at.clone().add(from.x(), from.y(), from.z());
            double length = dir.length() * e.ticks();
            if (length < 0.1 || !start.isChunkLoaded() || !start.clone().add(dir.clone().multiply(e.ticks())).isChunkLoaded()) continue;
            if (s.at.getWorld().rayTraceBlocks(start.add(0, 0.2, 0), dir, length, FluidCollisionMode.NEVER, true) != null) n++;
        }
        return n;
    }

    /** 12 条棱 + 方向箭头 + 每个用到的发射点。模型用实体朝向旋转，移动时只需传送。 */
    private void draw(Player p, Session s) {
        Location at = s.at.clone();
        at.setYaw((float) s.yaw);
        at.setPitch(0);
        if (s.parts.isEmpty()) {
            Vec a = s.plan.min(), b = s.plan.max();
            float w = 0.15f, dx = (float) (b.x() - a.x()), dy = (float) (b.y() - a.y()), dz = (float) (b.z() - a.z());
            for (int i = 0; i < 4; i++) {
                double x = (i & 1) == 0 ? a.x() : b.x(), y = (i & 1) == 0 ? a.y() : b.y();
                double y2 = (i & 2) == 0 ? a.y() : b.y(), z2 = (i & 2) == 0 ? a.z() : b.z();
                part(p, s, at, Material.WHITE_CONCRETE, a.x(), y, z2, dx, w, w);
                part(p, s, at, Material.WHITE_CONCRETE, x, a.y(), z2, w, dy, w);
                part(p, s, at, Material.WHITE_CONCRETE, x, y2, a.z(), w, w, dz);
            }
            part(p, s, at, Material.GOLD_BLOCK, -0.15, 0, 0, 0.3f, 0.3f, 6);
            part(p, s, at, Material.GOLD_BLOCK, -1, 0, 5, 2, 0.3f, 0.3f);
            Set<Vec> points = new HashSet<>();
            for (Plan.Event e : s.plan.events()) {
                if (e.type() == Plan.Type.ROCKET && points.size() < 60 && points.add(e.from())) {
                    part(p, s, at, Material.SEA_LANTERN, e.from().x() - 0.4, e.from().y(), e.from().z() - 0.4, 0.8f, 0.8f, 0.8f);
                }
            }
        } else {
            for (BlockDisplay d : s.parts) d.teleport(at);
        }
        Vec front = new Vec(0, 4, s.plan.min().z() - 3).rotate(s.yaw);
        Location side = s.at.clone().add(front.x(), front.y(), front.z());
        if (s.label == null) {
            s.label = side.getWorld().spawn(side, TextDisplay.class, d -> {
                d.setPersistent(false);
                d.setVisibleByDefault(false);
                d.text(net.kyori.adventure.text.Component.text("观众在这一侧（文字正面）"));
                d.setBillboard(Display.Billboard.CENTER);
                d.setSeeThrough(true);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setViewRange(8);
                d.setTeleportDuration(2);
                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(8, 8, 8), new Quaternionf()));
                p.showEntity(scope.plugin(), d);
            });
        } else {
            s.label.teleport(side);
        }
        boolean red = outside(s);
        if (s.red == null || s.red != red) {
            s.red = red;
            for (BlockDisplay d : s.parts) d.setGlowColorOverride(red ? Color.RED : Color.AQUA);
        }
    }

    private void part(Player p, Session s, Location at, Material block, double x, double y, double z, float sx, float sy, float sz) {
        s.parts.add(at.getWorld().spawn(at, BlockDisplay.class, d -> {
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.setBlock(block.createBlockData());
            d.setBrightness(new Display.Brightness(15, 15));
            d.setViewRange(8);
            d.setGlowing(true);
            d.setTeleportDuration(2);
            // 展示实体的 X 轴与“观众右侧”相反
            d.setTransformation(new Transformation(new Vector3f((float) -x - sx, (float) y, (float) z),
                new Quaternionf(), new Vector3f(sx, sy, sz), new Quaternionf()));
            p.showEntity(scope.plugin(), d);
        }));
    }
}
