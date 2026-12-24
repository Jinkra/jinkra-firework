package cn.slatt.fireworks.core;

import cn.slatt.fireworks.loader.Scope;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;

/** 可翻页的帮助。新客户端用原版对话框，旧客户端和基岩版用聊天卡片，控制台直接列全部。没有权限的指令显示成暗色。 */
final class Help {
    /** run 为 true 表示点一下就执行；其余要填参数或影响所有人，点了只填进聊天栏。 */
    private record Item(String command, String args, String what, String tip, boolean admin, boolean run) {
        String usage() {
            return "/jfw " + command + (args.isEmpty() ? "" : " " + args);
        }
    }

    private record Page(String name, List<Item> items) {}

    /** 对话框一行两个按钮，每页的指令数必须是偶数，翻页按钮才会单独成行。 */
    private static final List<Page> PAGES = List.of(
        new Page("观看", List.of(
            new Item("check", "", "检测画面", "检测你的画面设置适不适合看烟花", false, true),
            new Item("check off", "", "关闭面板", "收起画面检测面板", false, true),
            new Item("quality", "高|中|低|关", "烟花画质", "只影响你自己，默认中；电脑卡就选低，会少放一些烟花", false, false),
            new Item("info", "", "插件信息", "版本和作者", false, true))),
        new Page("编排", List.of(
            new Item("web", "", "网页编辑器", "获取编辑器链接，编排烟花、烟花字和 LOGO", true, true),
            new Item("list", "", "演出列表", "查看全部演出、时长和是否选好位置", true, true),
            new Item("place", "ID", "选位置", "范围框跟着准星走，左键确认，右键旋转", true, false),
            new Item("face", "ID [角度]", "改朝向", "站在观众位置看向烟花再输入，文字会正对你", true, false),
            new Item("preview", "ID", "查看范围", "显示已经选好的燃放范围", true, false),
            new Item("test", "ID [从第几秒]", "试放", "只放给你自己看", true, false))),
        new Page("燃放", List.of(
            new Item("play", "ID [从第几秒]", "立即燃放", "马上放给所有人看", true, false),
            new Item("countdown", "ID [秒数]", "倒计时燃放", "全服播报倒计时后燃放，默认 10 秒", true, false),
            new Item("stop", "[ID]", "停止", "立即停止；不带 ID 时全部停止，也取消倒计时", true, false),
            new Item("tips", "", "提醒观众", "检测所有人的画面设置，不合格的弹出面板", true, false))),
        new Page("定时和维护", List.of(
            new Item("schedule", "ID 日期 时间 [launch]", "定时燃放", "例如 ID 2027-01-01 00:00:00，默认第一发爆炸对准这一刻，加 launch 改为升空对准；不带参数查看已有定时", true, false),
            new Item("unschedule", "编号", "取消定时", "编号在定时列表里看", true, false),
            new Item("status", "", "负载", "查看服务器耗时、火箭数和正在燃放的演出", true, true),
            new Item("reload", "[--force]", "热重载", "更换核心或改完配置后执行；正在燃放时要加 --force", true, false))));

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final String KEY = "jinkrafireworks", TITLE = "<gradient:#ffcf5c:#ff5fa8><bold>Jinkra Firework</bold></gradient>";
    private static final int WIDTH = 165;

    private final Predicate<Player> dialogs;
    private final BiConsumer<Player, String[]> execute;

    Help(Scope scope, Predicate<Player> dialogs, BiConsumer<Player, String[]> execute) {
        this.dialogs = dialogs;
        this.execute = execute;
        // 用自定义点击而不是指令翻页：连续快速翻页不会被当成刷屏踢出
        scope.on(PlayerCustomClickEvent.class, EventPriority.NORMAL, e -> {
            if (e.getIdentifier().namespace().equals(KEY) && e.getCommonConnection() instanceof PlayerGameConnection c) {
                scope.sync(() -> click(c.getPlayer(), e.getIdentifier().value()));
            }
        });
    }

    static Stream<String> pages() {
        return IntStream.rangeClosed(1, PAGES.size()).mapToObj(String::valueOf);
    }

    void show(CommandSender sender, String page) {
        if (!(sender instanceof Player p)) {
            List<String> lines = new ArrayList<>(List.of("<gold>Jinkra Firework 帮助</gold>"));
            for (Page g : PAGES) {
                lines.add("<yellow>" + g.name);
                for (Item i : g.items) lines.add(MM.escapeTags(i.usage()) + " <gray>" + i.what + "：" + i.tip + "</gray>");
            }
            sender.sendRichMessage(String.join("<newline><reset>", lines));
            return;
        }
        if (!page.matches("[1-" + PAGES.size() + "]")) throw new IllegalArgumentException("页码应为 1 到 " + PAGES.size());
        int n = Integer.parseInt(page) - 1;
        if (dialogs.test(p)) p.showDialog(dialog(p, n));
        else p.sendRichMessage(card(p, n));
    }

    /** 点击来自客户端，内容不可信：只认自己列出的页和指令，权限在执行时再查一次。 */
    private void click(Player p, String value) {
        String[] part = value.split("/");
        if (part[0].equals("page") && part.length == 2 && part[1].matches("[1-" + PAGES.size() + "]")) {
            show(p, part[1]);
            return;
        }
        p.closeDialog();
        if (!part[0].equals("item") || part.length != 3 || !part[1].matches("\\d") || !part[2].matches("\\d")) return;
        int n = Integer.parseInt(part[1]), k = Integer.parseInt(part[2]);
        if (n >= PAGES.size() || k >= PAGES.get(n).items.size()) return;
        Item i = PAGES.get(n).items.get(k);
        if (!allowed(p, i)) return;
        if (i.run) execute.accept(p, i.command.split(" "));
        else p.sendRichMessage("<gray>" + i.what + "：</gray>" + suggest(i, "<aqua><u>" + MM.escapeTags(i.usage()) + "</u></aqua>") + " <gray>打开聊天栏，点它就会填好");
    }

    private static boolean allowed(Player p, Item i) {
        return !i.admin || p.hasPermission(Core.ADMIN);
    }

    private static String suggest(Item i, String text) {
        return "<click:suggest_command:'/jfw " + i.command + (i.args.isEmpty() ? "" : " ") + "'><hover:show_text:'点一下填进聊天栏'>" + text + "</hover></click>";
    }

    private static int turn(int n, int by) {
        return Math.floorMod(n + by, PAGES.size());
    }

    private static String dots(int n) {
        StringBuilder b = new StringBuilder();
        for (int k = 0; k < PAGES.size(); k++) b.append(k == n ? "<#ffcf5c>●</#ffcf5c>" : "<dark_gray>●</dark_gray>").append(k + 1 < PAGES.size() ? " " : "");
        return b.toString();
    }

    private static Dialog dialog(Player p, int n) {
        Page page = PAGES.get(n);
        List<ActionButton> buttons = new ArrayList<>();
        for (int k = 0; k < page.items.size(); k++) {
            Item i = page.items.get(k);
            boolean ok = allowed(p, i);
            String label = ok ? "<#ffe08a>" + i.what + "</#ffe08a>  <white>/jfw " + i.command : "<#8c8c8c>" + i.what + "  /jfw " + i.command;
            String tip = (ok ? "<white>" : "<gray>") + MM.escapeTags(i.usage()) + "<newline><reset><gray>" + MM.escapeTags(i.tip) + "<newline><reset>"
                + (!ok ? "<#ff7a7a>需要管理员权限" : i.run ? "<#5dff9b>点击执行" : "<#7ad7ff>点击后在聊天栏填写");
            buttons.add(button(label, tip, ok ? "item/" + n + "/" + k : null));
        }
        int before = turn(n, -1), after = turn(n, 1);
        buttons.add(button("<#7ad7ff>◀ " + PAGES.get(before).name, "<gray>上一页", "page/" + (before + 1)));
        buttons.add(button("<#7ad7ff>" + PAGES.get(after).name + " ▶", "<gray>下一页", "page/" + (after + 1)));
        String note = p.hasPermission(Core.ADMIN) ? "鼠标停在按钮上看用法" : "亮的可以用，暗的需要管理员权限";
        // 点按钮后先不关，等服务器换成下一页，翻页时画面和鼠标位置都不会跳
        DialogBase base = DialogBase.builder(MM.deserialize(TITLE + " <white>帮助")).canCloseWithEscape(true).pause(false).afterAction(DialogBase.DialogAfterAction.NONE)
            .body(List.of(DialogBody.plainMessage(MM.deserialize("<white><bold>" + page.name + "</bold></white>  " + dots(n) + "<newline><reset><gray>" + note), WIDTH * 2))).build();
        return Dialog.create(b -> b.empty().base(base).type(DialogType.multiAction(buttons, button("<white>关闭", null, "close"), 2)));
    }

    private static ActionButton button(String label, String tip, String action) {
        return ActionButton.create(MM.deserialize(label), tip == null ? null : MM.deserialize(tip), WIDTH, action == null ? null : DialogAction.customClick(Key.key(KEY, action), null));
    }

    private static String card(Player p, int n) {
        Page page = PAGES.get(n);
        String rule = "<st><gradient:#ffcf5c:#ff5fa8>" + " ".repeat(60) + "</gradient></st>";
        List<String> lines = new ArrayList<>();
        lines.add(rule);
        lines.add(TITLE + " <white>帮助</white>  <gray>" + page.name + "</gray>  " + dots(n));
        for (Item i : page.items) {
            boolean ok = allowed(p, i);
            String text = ok ? "<aqua>" + MM.escapeTags(i.usage()) + "</aqua> <white>" + i.what + "</white>" : "<dark_gray>" + MM.escapeTags(i.usage()) + " " + i.what + "</dark_gray>";
            String hover = MM.escapeTags(i.tip).replace("'", "\\'") + (ok ? i.run ? "<newline><#5dff9b>点击执行" : "<newline><#7ad7ff>点击填进聊天栏" : "<newline><#ff7a7a>需要管理员权限");
            text = "<hover:show_text:'" + hover + "'>" + text + "</hover>";
            if (ok) text = "<click:" + (i.run ? "run" : "suggest") + "_command:'/jfw " + i.command + (i.run || i.args.isEmpty() ? "" : " ") + "'>" + text + "</click>";
            lines.add(text);
        }
        if (!p.hasPermission(Core.ADMIN)) lines.add("<gray>亮的可以用，暗的需要管理员权限");
        lines.add(turnLink("◀ 上一页", turn(n, -1)) + "    " + turnLink("下一页 ▶", turn(n, 1)));
        lines.add(rule);
        return String.join("<newline><reset>", lines);
    }

    private static String turnLink(String text, int page) {
        String command = "/jfw help " + (page + 1);
        return "<click:run_command:'" + command + "'><hover:show_text:'" + PAGES.get(page).name + "'><#7ad7ff>" + text + " <u>" + command + "</u></#7ad7ff></hover></click>";
    }
}
