package cn.slatt.fireworks.loader;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/** 一次核心加载的生命周期：任务、监听器和其他资源都登记在这里，关闭时按相反顺序清理。 */
public final class Scope {
    private final Plugin plugin;
    private final Deque<AutoCloseable> closers = new ArrayDeque<>();
    private final Listener listener = new Listener() {};
    private volatile boolean closed;

    Scope(Plugin plugin) {
        this.plugin = plugin;
    }

    public Plugin plugin() {
        return plugin;
    }

    public Path dataDir() {
        return plugin.getDataFolder().toPath();
    }

    public Logger log() {
        return plugin.getLogger();
    }

    public boolean closed() {
        return closed;
    }

    public synchronized void onClose(AutoCloseable closer) {
        closers.push(closer);
    }

    /** 每 tick 在主线程执行。单次出错只记日志，不会中断后续 tick。 */
    public void everyTick(Runnable body) {
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, guarded(body), 1L, 1L);
        onClose(task::cancel);
    }

    /** 回到主线程执行；核心已关闭时丢弃。 */
    public void sync(Runnable body) {
        if (closed || !plugin.isEnabled()) return;
        Bukkit.getScheduler().runTask(plugin, guarded(body));
    }

    /**
     * 用 lambda 注册监听器。不用 @EventHandler：Paper 会按 Method 永久缓存执行器，
     * 那样旧核心的 ClassLoader 就无法回收。
     */
    public <E extends Event> void on(Class<E> type, EventPriority priority, Consumer<E> handler) {
        Bukkit.getPluginManager().registerEvent(type, listener, priority, (l, event) -> {
            if (!closed && type.isInstance(event)) handler.accept(type.cast(event));
        }, plugin, false);
    }

    private Runnable guarded(Runnable body) {
        return () -> {
            if (closed) return;
            try {
                body.run();
            } catch (Exception e) {
                log().log(Level.SEVERE, "核心任务出错", e);
            }
        };
    }

    void close() {
        if (closed) return;
        while (true) {
            AutoCloseable closer;
            synchronized (this) {
                closer = closers.poll();
            }
            if (closer == null) break;
            try {
                closer.close();
            } catch (Exception e) {
                log().log(Level.WARNING, "清理旧核心时出错", e);
            }
        }
        closed = true;
        HandlerList.unregisterAll(listener);
    }
}
