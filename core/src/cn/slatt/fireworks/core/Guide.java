package cn.slatt.fireworks.core;

import cn.slatt.fireworks.loader.Scope;
import com.destroystokyo.paper.ClientOption;
import com.destroystokyo.paper.ClientOption.ParticleVisibility;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToIntFunction;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 看烟花前的全息面板：浮在玩家面前、只有本人看得到，显示倒计时并实时检测画面设置。点关闭按钮或输入 /jfw check off 才收起，开场前统一收起。
 * 渲染距离和粒子效果能检测，标“待办”或“完成”；云读不到，标“自查”；音量也读不到，给一个试听按钮。只在主线程使用。
 */
final class Guide {
    /** 大厅视距是 8。实测 8 能看到全部爆炸，6 会漏个别，4 只剩七成左右。 */
    static final int VIEW = 8;
    /** 开场前这么久收起所有面板，不挡倒计时。 */
    static final long CLEAR_MS = 12_000;

/** 1.19.4 起才有悬浮文字，1.21.2 起客户端才上报粒子设置。 */
    private static final int PANEL_VERSION = 762, PARTICLE_VERSION = 768, CLICK_VERSION = 771, CLOUD_VERSION = 774;

    private static final MiniMessage MM = MiniMessage.miniMessage();
    // 尺寸单位是格，原点在面板正中，面板离眼睛 DISTANCE 格；贴着墙时整体等比缩小
    private static final double DISTANCE = 2.4, WIDTH = 2.72, HEIGHT = 2.52;
    private static final int ROWS = 3;
    private static final double PIXEL = 0.025, BODY = 0.62, ROW = BODY * PIXEL * 10, BODY_BOTTOM = 0.025, BODY_TOP = BODY_BOTTOM + ROW * (ROWS + 2);
    private static final double VERDICT_Y = -0.175, HINT_Y = -0.325, BOX_Y = -0.715, BOX_H = 0.32, FOOT_Y = -1.0, EXIT_Y = -1.18;
    /** 正文最宽的一行，40 个空格共 160 像素，用来固定面板宽度和左边缘。 */
    private static final int BAR = 40;
    /** 聊天卡片上下分隔线的空格数，共 240 像素，聊天栏默认宽 320 像素。 */
    private static final int RULE = 60;
    private static final int SCAN_FROM = 15, SCAN_STEP = 9, READY = SCAN_FROM + SCAN_STEP * ROWS + 3, FOLD = 6;
    /** 装了这个数据包，大厅就没有云。1.21.11 起的客户端才认。 */
    private static final String NO_CLOUDS = "jinkra-no-clouds";

    private static final Color AMBER = Color.fromRGB(0xffb347), GREEN = Color.fromRGB(0x5dff9b), RED = Color.fromRGB(0xff5c6c),
        BUTTON = Color.fromRGB(0x2a304c), LIT = Color.fromRGB(0x4a5484), PICKED = Color.fromRGB(0xb8791c), CLOSING = Color.fromRGB(0xc83c50);

    /** 面板的组成部分。z 是离底板多远，前后错开才有立体感。 */
    private enum Part {
        PLATE(0), BOX(0.01), TOP(0.015), BOTTOM(0.015), SCAN(0.03), BODY(0.04), HINT(0.04), LABEL(0.04), EXIT(0.04), COUNT(0.07), VERDICT(0.08), TITLE(0.12),
        LOW(0.05), MID(0.05), HIGH(0.05), LISTEN(0.05), CLOSE(0.05);

        final double z;

        Part(double z) {
            this.z = z;
        }
    }

    /** 按钮：文字、中心横坐标、底边、画质档（不是画质按钮则为 null）、准星指着时的说明。 */
    private record Button(String text, double x, double y, String tier, String tip) {
        static final double WIDTH = 0.56, FOOT = 1.2, SCALE = 0.6, HEIGHT = 11 * PIXEL * SCALE;

        double width() {
            return tier == null ? FOOT : WIDTH;
        }
    }

    private static final Map<Part, Button> BUTTONS = new EnumMap<>(Map.of(
        Part.LOW, new Button("低", -0.24, BOX_Y + 0.0775, "low", "低：高峰时少放一些烟花，电脑更流畅"),
        Part.MID, new Button("中", 0.35, BOX_Y + 0.0775, "mid", "中：默认，烟花基本全放"),
        Part.HIGH, new Button("高", 0.94, BOX_Y + 0.0775, "high", "高：烟花和点缀全部放"),
        Part.LISTEN, new Button("试听烟花声", -0.66, FOOT_Y, null, "没听到？在 音乐和声音 里调高 环境"),
        Part.CLOSE, new Button("关闭", 0.66, FOOT_Y, null, "收起面板，聊天栏里可以再打开")));

    private final boolean noClouds = Bukkit.getDatapackManager().getEnabledPacks().stream().anyMatch(d -> d.getName().contains(NO_CLOUDS));
    private final ToIntFunction<Player> version = Stage.clientVersions();
    private final Scope scope;
    private final Store store;
    private final Config config;
    private final Map<UUID, Panel> panels = new HashMap<>();

    Guide(Scope scope, Store store, Config config) {
        this.scope = scope;
        this.config = config;
        this.store = store;
        scope.everyTick(() -> List.copyOf(panels.values()).forEach(Panel::tick));
        scope.on(PlayerAnimationEvent.class, EventPriority.MONITOR, e -> {
            Panel p = panels.get(e.getPlayer().getUniqueId());
            if (p != null) p.click();
        });
        // 点面板时别把后面的方块敲掉
        scope.on(PlayerInteractEvent.class, EventPriority.LOWEST, e -> {
            Panel p = panels.get(e.getPlayer().getUniqueId());
            if (p != null && p.hover != null && e.getAction() == Action.LEFT_CLICK_BLOCK) e.setCancelled(true);
        });
        scope.onClose(() -> List.copyOf(panels.values()).forEach(Panel::remove));
    }

    /** at 是开场时间，0 表示还没有定时。 */
    void open(Player p, String name, long at) {
        Panel old = panels.get(p.getUniqueId());
        if (old != null) old.remove();
        panels.put(p.getUniqueId(), new Panel(p, name, at));
    }

    /** 已经开着就不重新弹，免得打断正在看的人。 */
    void openIfAbsent(Player p, String name, long at) {
        Panel old = panels.get(p.getUniqueId());
        if (old == null || old.closing >= 0) open(p, name, at);
        else old.at = at;
    }

    /** 立刻移除，不等收起动画，面板卡住时也能关掉。返回之前是否开着。 */
    boolean close(Player p) {
        Panel old = panels.get(p.getUniqueId());
        if (old != null) old.remove();
        return old != null;
    }

    /** 聊天栏卡片，和面板一起出现。看得到面板的人只提醒去开面板，看不到的才逐项列出。总共不超过 8 行，聊天栏不打开时只显示 10 行。 */
    void notice(Player p, long at) {
        boolean ok = missing(p).isEmpty(), panel = panel(p);
        String rule = "<st><gradient:" + (ok ? "#5dff9b:#7ad7ff" : "#ff5c6c:#ffb347") + ">" + " ".repeat(RULE) + "</gradient></st>";
        List<String> lines = new ArrayList<>();
        lines.add(rule);
        lines.add(config.prefix() + " <yellow>" + lead(at) + "</yellow>");
        if (!panel) lines.addAll(rows(p));
        lines.add(ok ? "<bold><green>[你已符合观看标准，坐等烟花升空]</green></bold>" : "<bold><red>[你还没符合观看标准，请按" + (panel ? "面板" : "上面") + "调整]</red></bold>");
        if (panel) {
            lines.add("<gray>请打开面板，逐项检查自己的画面设置");
            lines.add(link("打开面板", "/jfw check") + "    " + link("关闭面板", "/jfw check off"));
        } else lines.add("<gray>在 <white>" + (bedrock(p) ? "设置 → 视频" : "Esc → 选项 → 视频设置") + "</white> 里调整");
        lines.add(rule);
        p.sendRichMessage(String.join("<newline><reset>", lines));
    }

    private static String link(String what, String command) {
        return "<click:run_command:'" + command + "'><hover:show_text:'点一下，或者自己输入这条指令'><gray>" + what + "</gray> <aqua><u>" + command + "</u></aqua></hover></click>";
    }

    /** 每一项的状态：待办、完成或自查。面板和聊天卡片共用。基岩版没有对应的粒子选项，不列。 */
    private List<String> rows(Player p) {
        List<String> rows = new ArrayList<>();
        int view = p.getClientViewDistance();
        rows.add(item(view >= VIEW, "渲染距离", view + "", VIEW + " 或更高"));
        ParticleVisibility dust = p.getClientOption(ClientOption.PARTICLE_VISIBILITY);
        String all = "<lang:" + ParticleVisibility.ALL.translationKey() + ">";
        if (particles(p)) rows.add(item(dust == ParticleVisibility.ALL, "粒子效果", "<lang:" + dust.translationKey() + ">", all));
        else if (!bedrock(p)) rows.add("<#ffcf5c>自查</#ffcf5c>  <white>粒子效果</white>  <gray>请确认选的是 <#ffcf5c>" + all);
        // 6 个空格其中 3 个加粗，正好补足三个汉字的宽度，和上面两行对齐
        String cloud = "<white>云   <bold>   </bold></white>  <gray>";
        rows.add(clouds(p) ? "<#ffcf5c>自查</#ffcf5c>  " + cloud + "请关掉，会挡住烟花" : "<#5dff9b>完成</#5dff9b>  " + cloud + "大厅里已经没有云");
        return rows;
    }

    private static String item(boolean ok, String what, String now, String want) {
        return ok ? "<#5dff9b>完成</#5dff9b>  <white>" + what + "</white>  <gray>" + now
            : "<#ff5c6c>待办</#ff5c6c>  <white>" + what + "</white>  <gray>" + now + "，改成 <#ffcf5c>" + want;
    }

    /** 基岩版画不出悬浮面板。Geyser 会写明客户端名，Floodgate 的 UUID 前一半全是 0。 */
    static boolean bedrock(Player p) {
        String brand = p.getClientBrandName();
        return p.getUniqueId().getMostSignificantBits() == 0 || brand != null && brand.toLowerCase(java.util.Locale.ROOT).contains("geyser");
    }

    /** 这个客户端能不能显示面板。 */
    boolean panel(Player p) {
        int v = version.applyAsInt(p);
        return !bedrock(p) && (v == 0 || v >= PANEL_VERSION);
    }

    /** 这个客户端点聊天文字时能不能发自定义点击（1.21.6 起）。 */
    boolean customClicks(Player p) {
        int v = version.applyAsInt(p);
        return !bedrock(p) && (v == 0 || v >= CLICK_VERSION);
    }

    /** 这个玩家还看得到云，需要自己关。 */
    private boolean clouds(Player p) {
        int v = version.applyAsInt(p);
        return !noClouds || bedrock(p) || v > 0 && v < CLOUD_VERSION;
    }

    /** 能不能检测到这个客户端的粒子设置。 */
    private boolean particles(Player p) {
        int v = version.applyAsInt(p);
        return !bedrock(p) && (v == 0 || v >= PARTICLE_VERSION);
    }

    static String lead(long at) {
        long left = at - System.currentTimeMillis();
        return left <= 0 ? "烟花即将开始" : "距离烟花开始还有 <gold><bold>" + left(left) + "</bold></gold>";
    }

    void fold() {
        panels.values().forEach(Panel::fold);
    }

    /** 还需要调整的项目，空表示已就绪。 */
    List<String> missing(Player p) {
        List<String> list = new ArrayList<>();
        if (p.getClientViewDistance() < VIEW) list.add("渲染距离");
        if (particles(p) && p.getClientOption(ClientOption.PARTICLE_VISIBILITY) != ParticleVisibility.ALL) list.add("粒子效果");
        return list;
    }

    static String left(long ms) {
        long s = Math.max(0, (ms + 999) / 1000), m = s / 60, h = m / 60;
        if (h >= 24) return h / 24 + " 天 " + h % 24 + " 小时";
        if (h > 0) return h + " 小时 " + m % 60 + " 分";
        return m > 0 ? m + " 分 " + s % 60 + " 秒" : s + " 秒";
    }

    private final class Panel {
        private final Player player;
        private final World world;
        private final String name;
        private final long opened = System.currentTimeMillis();
        private long at;
        private final Map<Part, TextDisplay> parts = new EnumMap<>(Part.class);
        private final Map<Part, float[]> poses = new EnumMap<>(Part.class);
        private Vector eye;
        private float yaw, pitch;
        private double near = 1;
        private boolean turning;
        private List<String> missing = List.of("");
        private String body = "";
        private Part hover;
        private String hint = "";
        private int t, changed = -100, closing = -1;

        Panel(Player player, String name, long at) {
            this.player = player;
            this.world = player.getWorld();
            this.name = name;
            this.at = at;
            Location e = player.getEyeLocation();
            eye = e.toVector();
            yaw = e.getYaw();
            pitch = tilt(e);
            near = room();
            for (Part part : Part.values()) {
                poses.put(part, new float[5]);
                parts.put(part, world.spawn(place(), TextDisplay.class, d -> {
                    d.addScoreboardTag(Stage.TAG);
                    d.setPersistent(false);
                    d.setVisibleByDefault(false);
                    d.setLineWidth(100_000);
                    d.setAlignment(part == Part.BODY ? TextDisplay.TextAlignment.LEFT : TextDisplay.TextAlignment.CENTER);
                    d.setBillboard(Display.Billboard.FIXED);
                    d.setBrightness(new Display.Brightness(15, 15));
                    d.setTeleportDuration(4);
                    d.text(Component.text(" "));
                    d.setBackgroundColor(switch (part) {
                        case PLATE -> Color.fromARGB(0xd0, 0x0a, 0x0c, 0x1c);
                        case BOX -> Color.fromARGB(0xb0, 0x1a, 0x1f, 0x38);
                        case TOP, BOTTOM -> AMBER;
                        case SCAN -> Color.fromARGB(0xc0, 0x7a, 0xd7, 0xff);
                        default -> Color.fromARGB(0, 0, 0, 0);
                    });
                    d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(), new Quaternionf()));
                    player.showEntity(scope.plugin(), d);
                }));
            }
        }

        void tick() {
            t++;
            if (!player.isOnline() || player.getWorld() != world || player.isDead()) {
                remove();
                return;
            }
            follow();
            if (closing >= 0) {
                if (t >= closing + FOLD) remove();
                return;
            }
            // 先拉出一条亮线，再上下展开
            if (t == 2) {
                for (Part p : List.of(Part.PLATE, Part.TOP, Part.BOTTOM)) bar(p, -0.01, WIDTH, 0.02, 5);
                sound(Sound.BLOCK_BEACON_ACTIVATE, 0.35f, 1.9f);
            } else if (t == 8) {
                bar(Part.PLATE, -HEIGHT / 2, WIDTH, HEIGHT, 6);
                bar(Part.TOP, HEIGHT / 2, WIDTH, 0.014, 6);
                bar(Part.BOTTOM, -HEIGHT / 2 - 0.014, WIDTH, 0.014, 6);
            } else if (t == 12) {
                title();
                count();
                hint("稍等一下就好");
                write(Part.VERDICT, "<#7ad7ff>正在看你的画面设置……");
                write(Part.LABEL, "<white>烟花画质");
                write(Part.EXIT, "<gray>点击 <white>关闭</white> 或输入 <#7ad7ff>/jfw check off</#7ad7ff> 来关闭窗口");
                words(Part.BODY, 0, BODY_BOTTOM, BODY, 0);
                words(Part.TITLE, 0, 1.0, 0.72, 5);
                words(Part.COUNT, 0, 0.83, 0.52, 5);
                words(Part.VERDICT, 0, VERDICT_Y, 0.58, 5);
                words(Part.HINT, 0, HINT_Y, 0.42, 5);
                words(Part.EXIT, 0, EXIT_Y, 0.42, 5);
                bar(Part.BOX, BOX_Y, WIDTH - 0.12, BOX_H, 5);
                words(Part.LABEL, -0.88, BOX_Y + 0.085, 0.56, 5);
                BUTTONS.forEach((part, b) -> {
                    write(part, "<white>" + pad(b));
                    words(part, b.x, b.y, Button.SCALE, 5);
                });
                paint();
                bar(Part.SCAN, BODY_TOP, WIDTH, 0.012, 0);
            } else if (t == SCAN_FROM) {
                bar(Part.SCAN, BODY_BOTTOM, WIDTH, 0.012, SCAN_STEP * ROWS);
            } else if (t == READY) {
                bar(Part.SCAN, BODY_BOTTOM, 0, 0.012, 4);
            }
            if (t > 12 && t % 4 == 0) title();
            if (t > 12 && t % 20 == 0) count();
            if (t >= SCAN_FROM && t < READY && (t - SCAN_FROM) % SCAN_STEP == 0) sound(Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 1 + (t - SCAN_FROM) * 0.03f);
            if (t >= READY && (t == READY || t % 5 == 0)) check();
            if (t > READY) hover();
            if (t >= SCAN_FROM) body();
            if (t == changed + 4) words(Part.VERDICT, 0, VERDICT_Y, 0.58, 4);
        }

        /** 读一次设置，有变化才更新结论。 */
        private void check() {
            List<String> now = missing(player);
            if (now.equals(missing)) return;
            boolean first = t == READY, better = !first && now.size() < missing.size();
            missing = now;
            changed = t;
            if (now.isEmpty()) {
                if (better) notice(player, at);
                write(Part.VERDICT, better ? "<gradient:#5dff9b:#7ad7ff>调好了，今晚的烟花一朵都不会漏</gradient>" : "<gradient:#5dff9b:#7ad7ff>检测通过，坐等烟花升空</gradient>");
                sound(Sound.ENTITY_PLAYER_LEVELUP, 0.5f, 1.5f);
                player.spawnParticle(Particle.FIREWORK, place(), 24, 0.7, 0.4, 0.7, 0.06);
            } else {
                write(Part.VERDICT, "<gradient:#ffcf5c:#ff7a5c>还有 " + now.size() + " 项待办，完成后看得更全</gradient>");
                sound(better ? Sound.ENTITY_EXPERIENCE_ORB_PICKUP : Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 1);
            }
            tip();
            Color c = now.isEmpty() ? GREEN : RED;
            parts.get(Part.TOP).setBackgroundColor(c);
            parts.get(Part.BOTTOM).setBackgroundColor(c);
            words(Part.VERDICT, 0, VERDICT_Y - 0.01, 0.68, 2);
        }

        private void title() {
            // 色带来回流动
            write(Part.TITLE, "<bold><gradient:#ffcf5c:#ff5fa8:#7ad7ff:" + String.format(java.util.Locale.ROOT, "%.2f", Math.sin(t * 0.04)) + "><name></gradient>");
        }

        private void count() {
            long left = at - System.currentTimeMillis();
            write(Part.COUNT, left <= 0 ? "<gray>烟花盛宴即将开始" : "<gray>距离烟花盛宴还有 <#ffcf5c><bold>" + left(left) + "</bold>");
        }

        /** 正文五行：进度条、三个项目、分隔线。扫描线经过之后才显示对应的行。 */
        private void body() {
            int shown = t >= READY ? ROWS : (t - SCAN_FROM) / SCAN_STEP;
            List<String> rows = rows(player);
            // 从打开到开场走完整条
            long now = System.currentTimeMillis();
            int full = at <= opened ? 0 : (int) Math.clamp(BAR * (now - opened) / (at - opened), 0, BAR);
            StringBuilder b = new StringBuilder("<st><#ffcf5c>").append(" ".repeat(full)).append("</#ffcf5c><#3a4060>").append(" ".repeat(BAR - full)).append("</#3a4060></st>");
            for (int i = 0; i < ROWS; i++) b.append("<newline><reset>").append(i < shown ? rows.get(i) : " ");
            b.append("<newline><reset><st><#3a4060>").append(" ".repeat(BAR));
            if (b.toString().equals(body)) return;
            body = b.toString();
            write(Part.BODY, body);
        }

        private String tier() {
            return store.quality(player.getUniqueId().toString());
        }

        /** 准星指着哪个按钮。 */
        private void hover() {
            Location e = player.getEyeLocation();
            Quaternionf back = turn().invert();
            Vector3f from = back.transform(e.toVector().subtract(place().toVector()).toVector3f()), to = back.transform(e.getDirection().toVector3f());
            Part now = null;
            if (to.z < -0.01) {
                double k = -from.z / to.z, x = (from.x + to.x * k) / near, y = (from.y + to.y * k) / near;
                for (Map.Entry<Part, Button> b : BUTTONS.entrySet()) {
                    Button q = b.getValue();
                    if (Math.abs(x - q.x) < q.width() / 2 && y > q.y - 0.03 && y < q.y + Button.HEIGHT + 0.03) now = b.getKey();
                }
            }
            if (now == hover) return;
            hover = now;
            paint();
            tip();
            if (now != null) sound(Sound.BLOCK_NOTE_BLOCK_HAT, 0.25f, 1.8f);
        }

        /** 选中的画质是金色，准星指着的按钮变亮。 */
        private void paint() {
            BUTTONS.forEach((part, b) -> parts.get(part).setBackgroundColor(tier().equals(b.tier) ? PICKED
                : part != hover ? BUTTON : part == Part.CLOSE ? CLOSING : LIT));
        }

        /** 小字：指着按钮时解释按钮，否则告诉玩家去哪里调。 */
        private void tip() {
            hint(hover != null ? BUTTONS.get(hover).tip
                : !missing.isEmpty() ? "<white>Esc → 选项 → 视频设置</white>，调好会自动变成完成"
                : clouds(player) ? "云在 <white>Esc → 选项 → 视频设置</white> 里关" : "开场前会自动收起");
        }

        private void hint(String text) {
            if (text.equals(hint)) return;
            hint = text;
            write(Part.HINT, "<gray>" + text);
        }

        void click() {
            if (closing >= 0 || t <= READY || hover == null) return;
            switch (hover) {
                case CLOSE -> fold();
                case LISTEN -> {
                    // 和真烟花同一个音量滑块，听得到就说明没静音
                    player.playSound(player, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, SoundCategory.AMBIENT, 1, 1);
                    player.playSound(player, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, SoundCategory.AMBIENT, 1, 1);
                }
                default -> {
                    try {
                        store.quality(player.getUniqueId().toString(), BUTTONS.get(hover).tier);
                        sound(Sound.UI_BUTTON_CLICK, 0.4f, 1.2f);
                        paint();
                    } catch (IOException e) {
                        scope.log().log(Level.SEVERE, "保存画质失败", e);
                    }
                }
            }
        }

        /** 用空格把按钮撑到指定宽度，汉字宽 9 像素，空格宽 4 像素。 */
        private static String pad(Button b) {
            int pixels = (int) (b.width() / (PIXEL * Button.SCALE)) - b.text.length() * 9;
            String side = " ".repeat(Math.max(0, pixels / 8));
            return side + b.text + side;
        }

        /** 走动时跟着人，转头时等偏得多了再慢慢转过来，这样才能看着面板点。 */
        private void follow() {
            if (t % 3 != 0) return;
            Location e = player.getEyeLocation();
            float dy = wrap(e.getYaw() - yaw), dp = tilt(e) - pitch;
            if (Math.abs(dy) > 50 || Math.abs(dp) > 40) turning = true;
            else if (Math.abs(dy) < 5 && Math.abs(dp) < 5) turning = false;
            boolean moved = eye.distanceSquared(e.toVector()) > 0.0025;
            if (!turning && !moved && t % 30 != 0) return;
            if (turning) {
                yaw = wrap(yaw + dy * 0.45f);
                pitch += dp * 0.45f;
            }
            eye = e.toVector();
            double room = room();
            boolean scaled = Math.abs(room - near) > 0.04;
            if (scaled) near = room;
            if (!turning && !moved && !scaled) return;
            Location to = place();
            for (Map.Entry<Part, TextDisplay> p : parts.entrySet()) {
                p.getValue().teleport(to);
                if (scaled) pose(p.getKey(), 3);
            }
        }

        private static float tilt(Location e) {
            return Math.clamp(e.getPitch(), -35, 20);
        }

        private static float wrap(float a) {
            return (float) Math.IEEEremainder(a, 360);
        }

        /** 正中和四角到墙的距离，取最挤的，免得面板插进墙里。 */
        private double room() {
            double k = 1;
            Quaternionf q = turn();
            for (int i = 0; i < 5; i++) {
                double x = i == 0 ? 0 : (i % 2 * 2 - 1) * WIDTH / 2, y = i == 0 ? 0 : (i < 3 ? 1 : -1) * HEIGHT / 2;
                Vector d = Vector.fromJOML(q.transform(new Vector3f((float) x, (float) y, (float) -DISTANCE)));
                RayTraceResult hit = world.rayTraceBlocks(eye.toLocation(world), d, d.length(), FluidCollisionMode.NEVER, true);
                if (hit != null) k = Math.min(k, hit.getHitPosition().distance(eye) / d.length() - 0.06);
            }
            return Math.max(0.2, k);
        }

        /** 面板朝向：正面对着玩家。 */
        private Quaternionf turn() {
            return new Quaternionf().rotationYXZ((float) Math.toRadians(-(yaw + 180)), (float) Math.toRadians(-pitch), 0);
        }

        private Location place() {
            Vector d = Vector.fromJOML(turn().transform(new Vector3f(0, 0, (float) (-DISTANCE * near))));
            Location at = eye.clone().add(d).toLocation(world);
            at.setYaw(yaw + 180);
            at.setPitch(-pitch);
            return at;
        }

        private void write(Part part, String text) {
            parts.get(part).text(MM.deserialize(text, Placeholder.unparsed("name", name)));
        }

        /** 纯色条：一个空格的背景是 5×11 像素，左右差半个像素。 */
        private void bar(Part part, double bottom, double w, double h, int ticks) {
            float sx = (float) (w / (5 * PIXEL)), sy = (float) (h / (11 * PIXEL));
            poses.put(part, new float[] {(float) (-0.5 * PIXEL * sx), (float) bottom, (float) part.z, sx, sy});
            pose(part, ticks);
        }

        private void words(Part part, double x, double bottom, double scale, int ticks) {
            poses.put(part, new float[] {(float) x, (float) bottom, (float) part.z, (float) scale, (float) scale});
            pose(part, ticks);
        }

        private void pose(Part part, int ticks) {
            float[] p = poses.get(part);
            float k = (float) near;
            TextDisplay d = parts.get(part);
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(ticks);
            d.setTransformation(new Transformation(new Vector3f(p[0] * k, p[1] * k, p[2] * k), new Quaternionf(), new Vector3f(p[3] * k, p[4] * k, 1), new Quaternionf()));
        }

        private void sound(Sound s, float volume, float pitch) {
            player.playSound(player, s, SoundCategory.MASTER, volume, pitch);
        }

        void fold() {
            if (closing >= 0) return;
            closing = t;
            for (Part p : Part.values()) {
                float[] o = poses.get(p);
                poses.put(p, new float[] {o[0], 0, o[2], o[3], 0});
                pose(p, FOLD - 1);
            }
            sound(Sound.BLOCK_BEACON_DEACTIVATE, 0.25f, 1.9f);
        }

        void remove() {
            parts.values().forEach(TextDisplay::remove);
            panels.remove(player.getUniqueId(), this);
        }
    }
}
