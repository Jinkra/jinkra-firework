package cn.slatt.fireworks.core;

import cn.slatt.fireworks.loader.Scope;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** 聊天栏全局播报。 */
final class Announcer {
    private final Scope scope;
    private final Config config;

    Announcer(Scope scope, Config config) {
        this.scope = scope;
        this.config = config;
    }

    void countdown(int seconds) {
        say("<yellow>烟花燃放倒计时 <gold><bold>" + seconds + "</bold></gold> 秒", "");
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
