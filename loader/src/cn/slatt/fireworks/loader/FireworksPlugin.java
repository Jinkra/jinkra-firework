package cn.slatt.fireworks.loader;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

/** 薄加载器：只负责加载、替换核心和转发命令。 */
public final class FireworksPlugin extends JavaPlugin {
    private static final String CORE = "cn.slatt.fireworks.core.Core";

    private record Loaded(byte[] jar, CoreModule core, Scope scope) {}

    private Loaded current;
    private final List<WeakReference<ClassLoader>> retired = new ArrayList<>();

    @Override
    public void onEnable() {
        try {
            Path jar = coreJar();
            unpack(jar);
            byte[] bytes = Files.readAllBytes(jar);
            current = start(bytes, create(bytes));
        } catch (Throwable t) {
            getLogger().log(Level.SEVERE, "核心启动失败。修好 core.jar 后执行 /jfw reload 即可，不用重启", t);
        }
    }

    /** 第一次安装，或者换了新版插件 jar 时，放出自带的核心；平时不动，保留单独更换过的 core.jar。 */
    private void unpack(Path jar) throws IOException {
        Path mark = jar.resolveSibling("core.version");
        String version = getPluginMeta().getVersion();
        if (Files.exists(jar) && Files.exists(mark) && Files.readString(mark).strip().equals(version)) return;
        Files.createDirectories(jar.getParent());
        try (InputStream in = getResource("core.jar")) {
            if (in == null) throw new IOException("插件 jar 里缺少 core.jar");
            Files.copy(in, jar, StandardCopyOption.REPLACE_EXISTING);
        }
        Files.writeString(mark, version);
    }

    @Override
    public void onDisable() {
        if (current != null) current.scope.close();
        current = null;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("jinkrafireworks.admin")) {
                sender.sendRichMessage("<red>没有权限");
                return true;
            }
            reload(sender, args.length > 1 && args[1].equalsIgnoreCase("--force"));
        } else if (current == null) {
            sender.sendRichMessage("<red>核心没有运行，请查看控制台，修好后执行 /jfw reload");
        } else {
            current.core.command(sender, args);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        return current == null ? List.of() : current.core.complete(sender, args);
    }

    private void reload(CommandSender sender, boolean force) {
        if (current != null && current.core.busy() && !force) {
            sender.sendRichMessage("<yellow>正在燃放，已拒绝重载。确实要中断演出就用 /jfw reload --force");
            return;
        }
        byte[] bytes;
        CoreModule next;
        try {
            bytes = Files.readAllBytes(coreJar());
            next = create(bytes);
        } catch (Throwable t) {
            getLogger().log(Level.SEVERE, "新核心无法加载", t);
            sender.sendRichMessage("<red>新核心无法加载，旧核心继续运行。原因见控制台");
            return;
        }
        Loaded old = current;
        current = null;
        if (old != null) old.scope.close();
        try {
            current = start(bytes, next);
            if (old != null) retired.add(new WeakReference<>(old.core.getClass().getClassLoader()));
            sender.sendRichMessage("<green>重载完成");
        } catch (Throwable t) {
            getLogger().log(Level.SEVERE, "新核心启动失败", t);
            if (old == null) {
                sender.sendRichMessage("<red>核心启动失败，原因见控制台");
                return;
            }
            try {
                current = start(old.jar, create(old.jar));
                sender.sendRichMessage("<red>新核心启动失败，已恢复旧核心。原因见控制台");
            } catch (Throwable again) {
                getLogger().log(Level.SEVERE, "旧核心恢复失败", again);
                sender.sendRichMessage("<red>新旧核心都启动失败，原因见控制台");
            }
        }
        retired.removeIf(ref -> ref.get() == null);
        getLogger().info("尚未被回收的旧核心: " + retired.size() + "（垃圾回收后应归零，持续增长说明有泄漏）");
    }

    private CoreModule create(byte[] jar) throws Exception {
        MemoryClassLoader loader = new MemoryClassLoader(jar, getClass().getClassLoader());
        CoreModule core = (CoreModule) Class.forName(CORE, true, loader).getDeclaredConstructor().newInstance();
        if (core.api() != CoreModule.API) {
            throw new IllegalStateException("核心接口版本不符，需要同时更新插件 jar 并重启");
        }
        return core;
    }

    private Loaded start(byte[] jar, CoreModule core) throws Exception {
        Scope scope = new Scope(this);
        try {
            core.start(scope);
        } catch (Throwable t) {
            scope.close();
            throw t;
        }
        return new Loaded(jar, core, scope);
    }

    private Path coreJar() {
        return getDataFolder().toPath().resolve("core.jar");
    }
}
