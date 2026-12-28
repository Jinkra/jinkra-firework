package cn.slatt.fireworks.core;

import cn.slatt.fireworks.loader.Scope;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.nbt.api.BinaryTagHolder;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;

/** 聊天框里的帮助：点标签或箭头翻页，点指令直接用。没有权限的指令显示成暗色，点了没反应。控制台一次列出全部。 */
final class Help {
    /** run 为 true 表示点一下就执行；其余要填参数或影响所有人，点了只填进聊天栏。 */
    private record Item(String command, String args, String what, String tip, boolean admin, boolean run) {
        String usage() {
            return "/jfw " + command + (args.isEmpty() ? "" : " " + args);
        }
    }

    private record Page(String name, List<Item> items) {}

    private static final List<Page> PAGES = List.of(
        new Page("观看", List.of(
            new Item("check", "", "检测画面", "检测你的画面设置适不适合看烟花", false, true),
            new Item("check off", "", "关闭面板", "收起画面检测面板", false, true),
            new Item("quality", "高|中|低|关", "烟花画质", "只影响你自己；电脑卡就选低，会少放一些烟花", false, false),
            new Item("info", "", "插件信息", "版本和作者", false, true))),
        new Page("编排", List.of(
            new Item("web", "", "网页编辑", "获取编辑器链接，编排烟花、烟花字和 LOGO", true, true),
            new Item("list", "", "演出列表", "查看全部演出、时长和是否选好位置", true, true),
            new Item("place", "ID", "选择位置", "范围框跟着准星走，左键确认，右键旋转", true, false),
            new Item("face", "ID [角度]", "调整朝向", "站在观众位置看向烟花再输入，文字会正对你", true, false),
            new Item("preview", "ID", "查看范围", "显示已经选好的燃放范围", true, false))),
        new Page("燃放", List.of(
            new Item("test", "ID [从第几秒]", "自己试放", "只放给你自己看", true, false),
            new Item("play", "ID [从第几秒]", "立即燃放", "马上放给所有人看", true, false),
            new Item("countdown", "ID [秒数]", "倒数燃放", "全服播报倒计时后燃放，默认 10 秒", true, false),
            new Item("stop", "[ID]", "停止燃放", "立即停止；不带 ID 时全部停止，也取消倒计时", true, false),
            new Item("tips", "", "提醒观众", "检测所有人的画面设置，不合格的弹出面板", true, false))),
        new Page("定时", List.of(
            new Item("schedule", "ID 日期 时间 [launch]", "定时燃放", "例如 ID 2027-01-01 00:00:00，默认第一发爆炸对准这一刻，加 launch 改为升空对准", true, false),
            new Item("schedule list", "", "查看定时", "列出全部定时和编号", true, true),
            new Item("unschedule", "编号", "取消定时", "编号在“查看定时”里看", true, false),
            new Item("status", "", "查看负载", "服务器耗时、火箭数和正在燃放的演出", true, true),
            new Item("reload", "[--force]", "重新加载", "更换核心或改完配置后执行；正在燃放时要加 --force", true, false))));

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final String KEY = "jinkrafireworks", HOME = "jinkra.slatt.cn", SOURCE = "github.com/Jinkra/jinkra-firework";
    private static final String RULE = "<st><gradient:#ffcf5c:#ff5fa8>" + " ".repeat(68) + "</gradient></st>";
    private static final int ROWS = PAGES.stream().mapToInt(g -> g.items.size()).max().orElseThrow();

    private final Store store;
    private final Guide guide;
    private final String title;

    Help(Scope scope, Store store, Guide guide, String edition) {
        this.store = store;
        this.guide = guide;
        title = "<gradient:#ffcf5c:#ff5fa8><bold>Jinkra Firework</bold></gradient> <gray>金坷垃粒子烟花插件</gray>" + (edition.isEmpty() ? "" : " <#ffcf5c>" + edition + "</#ffcf5c>");
        // 新客户端翻页走自定义点击而不是指令：连续快速翻页不会被当成刷屏踢出
        scope.on(PlayerCustomClickEvent.class, EventPriority.NORMAL, e -> {
            Key key = e.getIdentifier();
            if (key.namespace().equals(KEY) && key.value().matches("help/[1-" + PAGES.size() + "]") && e.getCommonConnection() instanceof PlayerGameConnection c) {
                scope.sync(() -> show(c.getPlayer(), key.value().substring(5)));
            }
        });
    }

    static Stream<String> pages() {
        return IntStream.rangeClosed(1, PAGES.size()).mapToObj(String::valueOf);
    }

    void show(CommandSender sender, String page) {
        if (sender instanceof Player p) {
            if (!page.matches("[1-" + PAGES.size() + "]")) throw new IllegalArgumentException("页码应为 1 到 " + PAGES.size());
            card(p, Integer.parseInt(page) - 1);
            return;
        }
        List<String> lines = new ArrayList<>(List.of(title));
        for (Page g : PAGES) {
            lines.add("<yellow>" + g.name);
            for (Item i : g.items) lines.add(MM.escapeTags(i.usage()) + " <gray>" + i.what + "：" + i.tip + "</gray>");
        }
        sender.sendRichMessage(String.join("<newline><reset>", lines));
    }

    /** 插件信息。网址直接写出来，点不了聊天文字的客户端和控制台也能照着输入。 */
    void info(CommandSender sender) {
        List<String> lines = new ArrayList<>(List.of(
            title,
            "<#ffe08a>当前版本</#ffe08a>  <#5dff9b>v" + Core.VERSION + "</#5dff9b>",
            "<#ffe08a>插件作者</#ffe08a>  <white>Jinkra",
            site("作者主页", HOME), site("开源仓库", SOURCE)));
        if (sender instanceof Player) {
            lines.add("<click:run_command:'/jfw help'>" + hover("打开帮助", "<#7ad7ff>[查看帮助]</#7ad7ff>") + "</click>");
            lines.addFirst(RULE);
            lines.add(RULE);
        }
        sender.sendRichMessage(String.join("<newline><reset>", lines));
    }

    private static String site(String what, String address) {
        return "<click:open_url:'https://" + address + "'>" + hover("点一下，在浏览器里打开", "<#ffe08a>" + what + "</#ffe08a>  <#7ad7ff><u>" + address + "</u></#7ad7ff>") + "</click>";
    }

    /** 每一页行数相同，翻页时新卡片正好盖住旧卡片的位置，看起来像原地换页。总共 11 行，不打开聊天栏时只有最上面的装饰线看不到。 */
    private void card(Player p, int n) {
        List<String> lines = new ArrayList<>();
        lines.add(RULE);
        lines.add(title);
        StringBuilder tabs = new StringBuilder("<#ffe08a>分类：</#ffe08a>");
        for (int k = 0; k < PAGES.size(); k++) {
            String name = PAGES.get(k).name;
            tabs.append(k == n ? " <#ffcf5c><bold>[" + name + "]</bold></#ffcf5c>" : " " + turn(k, "<gray>[" + name + "]</gray>"));
        }
        lines.add(tabs.toString());
        List<Item> items = PAGES.get(n).items;
        for (int k = 0; k < ROWS; k++) lines.add(k < items.size() ? row(p, items.get(k)) : " ");
        int before = Math.floorMod(n - 1, PAGES.size()), after = (n + 1) % PAGES.size();
        boolean typed = Guide.bedrock(p);
        lines.add(turn(before, "<#7ad7ff>◀ 上一页</#7ad7ff>") + "  <gray>" + (n + 1) + " / " + PAGES.size() + "</gray>  " + turn(after, "<#7ad7ff>下一页 ▶</#7ad7ff>") + "   "
            + (typed ? "<gray>输入 /jfw help 页码 翻页" : p.hasPermission(Core.ADMIN) ? "<gray>点指令就能用" : "<gray>暗的需要管理员权限"));
        lines.add(RULE);
        p.sendRichMessage(String.join("<newline><reset>", lines), clicks(p));
    }

    private String row(Player p, Item i) {
        String usage = MM.escapeTags(i.usage()), args = i.args.isEmpty() ? "" : " " + MM.escapeTags(i.args);
        String tip = MM.escapeTags(i.what + "：" + i.tip);
        if (i.admin && !p.hasPermission(Core.ADMIN)) return hover(tip + "<newline><#ff7a7a>需要管理员权限", "<dark_gray>" + i.what + "  " + usage + "</dark_gray>");
        if (i.command.equals("quality")) return hover(tip, "<#ffe08a>" + i.what + "</#ffe08a>  <white>/jfw quality</white> ") + tiers(p);
        String text = "<#ffe08a>" + i.what + "</#ffe08a>  <white><u>/jfw " + i.command + "</u></white><gray>" + args + "</gray>";
        return "<click:" + (i.run ? "run" : "suggest") + "_command:'/jfw " + i.command + (i.run || args.isEmpty() ? "" : " ") + "'>"
            + hover(tip + (i.run ? "<newline><#5dff9b>点一下就执行" : "<newline><#7ad7ff>点一下填进输入框，确认后再发送"), text) + "</click>";
    }

    /** 画质四档直接点选，当前这一档高亮，点完马上刷新。 */
    private String tiers(Player p) {
        String now = store.quality(p.getUniqueId().toString());
        StringBuilder b = new StringBuilder();
        for (String t : List.of("高", "中", "低", "关")) {
            b.append(' ').append(Core.TIERS.get(t).equals(now) ? hover("现在用的就是这一档", "<#5dff9b><bold>[" + t + "]</bold></#5dff9b>")
                : "<click:run_command:'/jfw quality " + t + " card'>" + hover("改成“" + t + "”", "<gray>[" + t + "]</gray>") + "</click>");
        }
        return b.toString();
    }

    private static String hover(String tip, String text) {
        return "<hover:show_text:'" + tip.replace("'", "\\'") + "'>" + text + "</hover>";
    }

    private static String turn(int page, String text) {
        return "<page" + (page + 1) + ">" + hover("翻到“" + PAGES.get(page).name + "”", text) + "</page" + (page + 1) + ">";
    }

    private TagResolver clicks(Player p) {
        boolean custom = guide.customClicks(p);
        return TagResolver.resolver(pages().map(k -> Placeholder.styling("page" + k,
            custom ? ClickEvent.custom(Key.key(KEY, "help/" + k), BinaryTagHolder.binaryTagHolder("{}")) : ClickEvent.runCommand("/jfw help " + k))).toList());
    }
}
