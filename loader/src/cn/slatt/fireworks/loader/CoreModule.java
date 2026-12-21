package cn.slatt.fireworks.loader;

import java.util.List;
import org.bukkit.command.CommandSender;

/** 加载器与核心之间唯一的接口。改动它需要重启服务器，并把 API 加一。 */
public interface CoreModule {
    int API = 1;

    int api();

    /** 主线程调用。需要清理的东西全部登记到 scope。 */
    void start(Scope scope) throws Exception;

    /** 是否正在燃放（此时默认拒绝重载）。 */
    boolean busy();

    void command(CommandSender sender, String[] args);

    List<String> complete(CommandSender sender, String[] args);
}
