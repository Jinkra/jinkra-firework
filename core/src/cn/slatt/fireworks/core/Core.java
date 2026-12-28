package cn.slatt.fireworks.core;

import cn.slatt.fireworks.loader.CoreModule;
import cn.slatt.fireworks.loader.Scope;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 核心入口：组装各部分并处理命令。 */
public final class Core implements CoreModule {
    static final String ADMIN = "jinkrafireworks.admin";
    static final String VERSION = "1.9.5";
    static final Map<String, String> TIERS = Map.of("高", "high", "中", "mid", "低", "low", "关", "off");
    private Scope scope;
    private Store store;
    private Config config;
    private Announcer announcer;
    private Guide guide;
    private Help help;
    private Stage stage;
    private Placer placer;
    private Timetable timetable;
    private Web web;

    @Override
    public int api() {
        return API;
    }

    @Override
    public void start(Scope scope) throws Exception {
        this.scope = scope;
        Path dir = scope.dataDir();
        config = Config.load(dir);
        if (!Files.exists(dir.resolve("shows"))) {
            Files.createDirectories(dir.resolve("shows"));
            try (InputStream in = Core.class.getClassLoader().getResourceAsStream("demo.json")) {
                if (in != null) Files.copy(in, dir.resolve("shows/demo.json"));
            }
        }
        store = new Store(dir, scope.log());
        guide = new Guide(scope, store, config);
        help = new Help(scope, store, guide, config.edition());
        announcer = new Announcer(scope, config, store, guide);
        stage = new Stage(scope, store, config, announcer);
        placer = new Placer(scope, store);
        timetable = new Timetable(scope, store, stage, announcer, guide, config.countdown(), config.tips());
        try {
            web = new Web(scope, store, this, config);
        } catch (IOException e) {
            // 端口被占用不应影响定时燃放
            scope.log().log(Level.SEVERE, "网页编辑器启动失败，其余功能正常", e);
        }
        scope.log().info("核心已启动，演出 " + store.shows().size() + " 场");
    }

    @Override
    public boolean busy() {
        long soon = System.currentTimeMillis() + 60_000;
        return stage.busy() || timetable.items().stream().anyMatch(i -> i.state.equals("waiting") && i.at < soon);
    }

    Stage stage() {
        return stage;
    }

    Timetable timetable() {
        return timetable;
    }

    /** 检测所有人的画面设置并提醒，返回人数。 */
    int remind() {
        return announcer.remind(timetable.next(), !stage.busy());
    }

    /** viewer 为 null 时所有人可见。 */
    CompletableFuture<Void> play(String show, long from, UUID viewer) {
        if (viewer == null) guide.fold();
        return stage.prepare(show).thenAccept(p -> stage.start(p, from, from, viewer));
    }

    JsonObject state() {
        JsonObject o = new JsonObject();
        JsonArray shows = new JsonArray();
        store.shows().forEach((id, e) -> {
            JsonObject s = new JsonObject();
            s.addProperty("id", id);
            s.addProperty("name", e.show().name());
            s.addProperty("placed", store.placement(id) != null);
            shows.add(s);
        });
        o.add("shows", shows);
        JsonArray schedules = new JsonArray();
        timetable.items().forEach(i -> schedules.add(i.json()));
        o.add("schedules", schedules);
        JsonArray players = new JsonArray();
        Bukkit.getOnlinePlayers().stream().filter(p -> p.hasPermission(ADMIN)).forEach(p -> players.add(p.getName()));
        o.add("admins", players);
        JsonArray runs = new JsonArray();
        for (Stage.Run r : stage.runs()) {
            JsonObject j = new JsonObject();
            j.addProperty("show", r.show.id);
            j.addProperty("position", r.position());
            j.addProperty("launched", r.launched);
            j.addProperty("dropped", r.dropped);
            j.addProperty("private", r.viewer != null);
            runs.add(j);
        }
        o.add("runs", runs);
        o.addProperty("rockets", stage.rockets());
        o.addProperty("peakRockets", stage.peakRockets());
        o.addProperty("mspt", Math.round(stage.mspt() * 10) / 10.0);
        o.addProperty("online", Bukkit.getOnlinePlayers().size());
        o.addProperty("maxRockets", config.maxRockets());
        o.addProperty("maxPerTick", config.maxPerTick());
        o.addProperty("now", System.currentTimeMillis());
        return o;
    }

    @Override
    public void command(CommandSender sender, String[] args) {
        String sub = args.length == 0 ? "help" : args[0].toLowerCase(java.util.Locale.ROOT);
        try {
            // 只有 check、quality、info 和帮助对所有人开放
            if (sub.equals("check")) {
                Player p = player(sender);
                if (args.length < 2) announcer.check(p, timetable.next());
                else if (!args[1].equalsIgnoreCase("off")) throw new IllegalArgumentException("用法：/jfw check 打开面板，/jfw check off 关闭面板");
                else p.sendRichMessage(guide.close(p) ? "<green>面板已关闭，输入 /jfw check 可以再打开" : "<gray>面板没有打开");
            } else if (sub.equals("quality")) {
                quality(sender, args);
            } else if (sub.equals("info")) {
                help.info(sender);
            } else if (sub.equals("help")) {
                help.show(sender, args.length < 2 ? "1" : args[1]);
            } else if (!sender.hasPermission(ADMIN)) {
                throw new IllegalArgumentException("没有权限，这个指令只有 OP 能用");
            } else {
                admin(sender, sub, args);
            }
        } catch (IllegalArgumentException e) {
            sender.sendRichMessage("<red><msg>", net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("msg", String.valueOf(e.getMessage())));
        } catch (IOException e) {
            scope.log().log(Level.SEVERE, "命令执行失败", e);
            sender.sendRichMessage("<red>保存文件失败，原因见控制台");
        }
    }

    private void quality(CommandSender sender, String[] args) throws IOException {
        if (!(sender instanceof Player p)) throw new IllegalArgumentException("只能由玩家执行");
        String tier = args.length < 2 ? null : TIERS.getOrDefault(args[1], args[1]);
        if (tier == null || !TIERS.containsValue(tier)) throw new IllegalArgumentException("用法：/jfw quality 高|中|低|关");
        store.quality(p.getUniqueId().toString(), tier);
        // 从帮助卡片点过来的：重发卡片盖住原来的位置，看起来像原地选中
        if (args.length == 3 && args[2].equals("card")) help.show(p, "1");
        else p.sendRichMessage("<green>烟花画质已设为 " + args[1]);
    }

    private void admin(CommandSender sender, String sub, String[] args) throws IOException {
        switch (sub) {
            case "list" -> store.shows().forEach((id, e) -> sender.sendRichMessage("<aqua>" + id + "</aqua> "
                + (e.plan() == null ? "空" : e.plan().end() / 1000 + " 秒") + (store.placement(id) == null ? "，<yellow>未选点" : "，已选点")));
            case "web" -> {
                if (web == null) throw new IllegalArgumentException("网页编辑器没有启动，请看控制台");
                if (!(sender instanceof Player)) throw new IllegalArgumentException(
                    "为避免令牌写进日志，请在游戏里执行，或查看 plugins/JinkraFireworks/web-token.txt");
                String open = web.publicUrl();
                if (open != null) sender.sendRichMessage("<green><click:copy_to_clipboard:'" + open + "'>[点击复制外网链接]</click></green> <gray>首次打开会提示证书不受信任，核对指纹后继续，用账号密码登录");
                sender.sendRichMessage("<green><click:copy_to_clipboard:'" + web.url() + "'>[点击复制本机链接]</click></green> <gray>先建立 SSH 隧道再打开。链接含令牌，不要发给别人");
            }
            case "place" -> placer.place(player(sender), arg(args, 1, "演出 ID"));
            case "face" -> {
                String id = arg(args, 1, "演出 ID");
                double yaw;
                if (args.length > 2) {
                    if (!args[2].matches("-?\\d{1,3}")) throw new IllegalArgumentException("角度应为整数，例如 180");
                    yaw = Integer.parseInt(args[2]);
                } else {
                    yaw = player(sender).getYaw();
                }
                sender.sendRichMessage("<green>" + id + " 的朝向已改为 " + Math.round(placer.face(id, yaw)) + "°，下次燃放生效。<white>/jfw test " + id);
            }
            case "preview" -> placer.preview(player(sender), arg(args, 1, "演出 ID"));
            case "test" -> launch(sender, arg(args, 1, "演出 ID"), seconds(args), player(sender).getUniqueId());
            case "play" -> launch(sender, arg(args, 1, "演出 ID"), seconds(args), null);
            case "countdown" -> {
                String id = arg(args, 1, "演出 ID"), text = args.length > 2 ? args[2] : "10";
                if (!text.matches("\\d{1,4}") || Integer.parseInt(text) < 3) throw new IllegalArgumentException("秒数应为 3 到 9999");
                timetable.countdown(id, Integer.parseInt(text));
                sender.sendRichMessage("<green>" + id + " 将在 " + text + " 秒后燃放，/jfw stop 可取消");
            }
            case "tips" -> sender.sendRichMessage("<green>已检测并提醒 " + remind() + " 名玩家");
            case "stop" -> {
                int cancelled = args.length > 1 ? 0 : timetable.cancelCountdowns();
                sender.sendRichMessage("<yellow>已停止 " + stage.stop(args.length > 1 ? args[1] : null) + " 场演出"
                    + (cancelled > 0 ? "，取消 " + cancelled + " 个倒计时" : ""));
            }
            case "schedule" -> schedule(sender, args);
            case "unschedule" -> {
                String id = arg(args, 1, "编号");
                if (!id.matches("\\d{1,9}") || !timetable.remove(Integer.parseInt(id))) throw new IllegalArgumentException("没有这个编号：" + id);
                sender.sendRichMessage("<green>已取消定时 #" + id);
            }
            case "status" -> {
                sender.sendRichMessage(String.format("<aqua>每 tick 耗时</aqua> %.1f ms  <aqua>火箭</aqua> %d / %d（最高 %d）",
                    stage.mspt(), stage.rockets(), config.maxRockets(), stage.peakRockets()));
                for (Stage.Run r : stage.runs()) {
                    sender.sendRichMessage("正在燃放 " + r.show.id + "：第 " + r.position() / 1000 + " 秒，已放 " + r.launched + "，跳过 " + r.dropped);
                }
            }
            default -> help.show(sender, "1");
        }
    }

    private void schedule(CommandSender sender, String[] args) throws IOException {
        if (args.length < 2 || args[1].equals("list")) {
            if (timetable.items().isEmpty()) sender.sendRichMessage("<gray>没有定时");
            Map<String, String> names = Map.of("waiting", "等待", "started", "已燃放", "missed", "已错过", "failed", "失败");
            timetable.items().forEach(i -> sender.sendRichMessage("#" + i.id + " <aqua>" + i.show + "</aqua> "
                + Timetable.format(i.at) + (i.alignBurst ? " 首爆" : " 升空") + "，" + names.get(i.state)));
            return;
        }
        long at = Timetable.parse(arg(args, 2, "日期") + " " + arg(args, 3, "时间"));
        Timetable.Item i = timetable.add(args[1], at, !(args.length > 4 && args[4].equals("launch")));
        sender.sendRichMessage("<green>已定时 #" + i.id + "：" + i.show + "，北京时间 " + Timetable.format(at)
            + (i.alignBurst ? " 第一发爆炸" : " 第一发升空"));
    }

    private void launch(CommandSender sender, String id, long from, UUID viewer) {
        play(id, from, viewer).whenComplete((v, error) -> {
            if (error == null) {
                sender.sendRichMessage("<green>开始燃放 " + id + (viewer == null ? "" : "（只有你能看到）"));
            } else {
                scope.log().log(Level.WARNING, "燃放失败", error);
                sender.sendRichMessage("<red>燃放失败，原因见控制台");
            }
        });
    }

    private static Player player(CommandSender sender) {
        if (sender instanceof Player p) return p;
        throw new IllegalArgumentException("只能由玩家执行");
    }

    private static String arg(String[] args, int i, String name) {
        if (args.length <= i) throw new IllegalArgumentException("缺少参数：" + name);
        return args[i];
    }

    private static long seconds(String[] args) {
        if (args.length < 3) return 0;
        if (!args[2].matches("\\d{1,4}")) throw new IllegalArgumentException("起始秒数应为整数");
        return Long.parseLong(args[2]) * 1000;
    }

    @Override
    public List<String> complete(CommandSender sender, String[] args) {
        Stream<String> options = Stream.empty();
        boolean admin = sender.hasPermission(ADMIN);
        if (args.length == 1) {
            options = admin ? Stream.of("web", "list", "place", "face", "preview", "test", "play", "countdown", "tips", "stop", "schedule", "unschedule",
                "status", "quality", "check", "info", "reload", "help") : Stream.of("check", "quality", "info", "help");
        } else if (args[0].equals("check") && args.length == 2) {
            options = Stream.of("off");
        } else if (args[0].equals("help") && args.length == 2) {
            options = Help.pages();
        } else if (args[0].equals("quality") && args.length == 2) {
            options = Stream.of("高", "中", "低", "关");
        } else if (admin && args.length == 2) {
            options = switch (args[0]) {
                case "place", "face", "preview", "test", "play", "countdown", "stop" -> store.shows().keySet().stream();
                case "schedule" -> Stream.concat(Stream.of("list"), store.shows().keySet().stream());
                case "unschedule" -> new ArrayList<>(timetable.items()).stream().map(i -> "" + i.id);
                default -> options;
            };
        } else if (admin && args[0].equals("schedule") && args.length == 3) {
            options = Stream.of("2027-01-01");
        } else if (admin && args[0].equals("schedule") && args.length == 4) {
            options = Stream.of("00:00:00");
        }
        return options.filter(s -> s.startsWith(args[args.length - 1])).toList();
    }
}
