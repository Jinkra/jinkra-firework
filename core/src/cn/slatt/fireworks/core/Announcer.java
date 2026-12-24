package cn.slatt.fireworks.core;

import cn.slatt.fireworks.loader.Scope;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** 聊天栏全局播报。 */
final class Announcer {
    private final Scope scope;
    private final Config config;
    private final Store store;
    private final Guide guide;

    Announcer(Scope scope, Config config, Store store, Guide guide) {
        this.store = store;
        this.guide = guide;
        this.scope = scope;
        this.config = config;
    }

    void countdown(int seconds) {
        say("<yellow>烟花燃放倒计时 <gold><bold>" + seconds + "</bold></gold> 秒", "");
    }

    /** 定时提醒观众调好画面。 */
    void tips(Timetable.Item next) {
        if (config.broadcast()) remind(next, true);
    }

    /** 检测所有人的画面并在聊天栏告知，不合格的再弹出面板。正在燃放时不弹，免得挡住烟花。返回人数。 */
    int remind(Timetable.Item next, boolean panel) {
        long at = next == null ? 0 : next.at;
        int ready = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            guide.notice(p, at);
            if (guide.missing(p).isEmpty()) ready++;
            else if (panel && guide.panel(p)) guide.openIfAbsent(p, name(next), at);
        }
        int all = Bukkit.getOnlinePlayers().size();
        scope.log().info("播报：" + Guide.lead(at).replaceAll("</?[a-z]+>", "") + "，画面已就绪 " + ready + "/" + all + " 人");
        return all;
    }

    /** 给一个人打开面板，看不到面板的客户端只发聊天提示。 */
    void check(Player p, Timetable.Item next) {
        long at = next == null ? 0 : next.at;
        guide.notice(p, at);
        if (guide.panel(p)) guide.open(p, name(next), at);
    }

    private String name(Timetable.Item next) {
        Store.Entry e = next == null ? null : store.show(next.show);
        return e == null ? "烟花盛宴" : e.show().name();
    }

    void started(String show) {
        say("<green>烟花燃放开始：<white><show>", show);
    }

    void finished(String show) {
        say("<aqua>烟花燃放结束：<white><show>", show);
    }

    void stopped(String show) {
        say("<red>烟花燃放已停止：<white><show>", show);
    }

    private void say(String message, String show) {
        if (!config.broadcast()) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.sendRichMessage(config.prefix() + " " + message, Placeholder.unparsed("show", show));
        }
        scope.log().info("播报：" + message.replaceAll("<show>", java.util.regex.Matcher.quoteReplacement(show)).replaceAll("</?[a-z]+>", ""));
    }
}
