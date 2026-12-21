package cn.slatt.fireworks.loader;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;

/** 从内存里的 jar 加载类，磁盘上的 core.jar 不会被 Windows 锁住，可以随时覆盖。 */
final class MemoryClassLoader extends ClassLoader {
    private final Map<String, byte[]> files = new HashMap<>();

    MemoryClassLoader(byte[] jar, ClassLoader parent) throws IOException {
        super("JinkraFireworks-core", parent);
        try (JarInputStream in = new JarInputStream(new ByteArrayInputStream(jar))) {
            for (JarEntry e; (e = in.getNextJarEntry()) != null; ) {
                if (!e.isDirectory()) files.put(e.getName(), in.readAllBytes());
            }
        }
        if (files.isEmpty()) throw new IOException("core.jar 是空的或已损坏");
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        byte[] b = files.get(name.replace('.', '/') + ".class");
        if (b == null) throw new ClassNotFoundException(name);
        return defineClass(name, b, 0, b.length);
    }

    @Override
    public InputStream getResourceAsStream(String name) {
        byte[] b = files.get(name);
        return b != null ? new ByteArrayInputStream(b) : super.getResourceAsStream(name);
    }
}
