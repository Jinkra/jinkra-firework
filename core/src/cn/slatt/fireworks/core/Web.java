package cn.slatt.fireworks.core;

import cn.slatt.fireworks.loader.Scope;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.regex.Pattern;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** 编辑器网页和接口。默认只监听 127.0.0.1，要求令牌；可另开 HTTPS 对外入口，要求账号密码。游戏操作都转回主线程。 */
final class Web {
    private static final int MAX_BODY = 2 * 1024 * 1024;
    private final Scope scope;
    private final Store store;
    private final Core core;
    private final int port;
    private final byte[] page;
    private final String token;
    private String publicAddress;
    private Login login;

    private record Reply(int status, JsonObject body) {}

    Web(Scope scope, Store store, Core core, Config config) throws IOException {
        this.scope = scope;
        this.store = store;
        this.core = core;
        port = config.port();
        try (InputStream in = Web.class.getClassLoader().getResourceAsStream("editor.html")) {
            if (in == null) throw new IOException("core.jar 里缺少 editor.html");
            page = in.readAllBytes();
        }
        token = token(scope.dataDir().resolve("web-token.txt"));
        boolean open = config.publicPort() > 0 && !config.publicAddress().isEmpty();
        // 断掉迟迟不发完请求的连接，否则外网几个空连接就能占满线程；JDK 只在首次使用时读取
        if (open && System.getProperty("sun.net.httpserver.maxReqTime") == null)
            System.setProperty("sun.net.httpserver.maxReqTime", "30");
        start(HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0), "web",
            "http", "(127\\.0\\.0\\.1|localhost)(:\\d+)?");
        if (open) try {
            login = new Login(scope.dataDir(), config.webUser(), scope.log());
            HttpsServer https = HttpsServer.create();
            https.setHttpsConfigurator(new HttpsConfigurator(tls(scope.dataDir().resolve("web-cert.p12"))));
            https.bind(new InetSocketAddress(config.publicPort()), 0);
            start(https, "web-public", "https", "(?i)" + Pattern.quote(config.publicAddress()));
            publicAddress = config.publicAddress();
        } catch (IOException | GeneralSecurityException | IllegalArgumentException e) {
            scope.log().log(Level.WARNING, "网页对外入口没有启动，本机入口不受影响", e);
        }
    }

    private void start(HttpServer http, String name, String scheme, String hosts) {
        ExecutorService pool = Executors.newFixedThreadPool(4, r -> {
            Thread t = new Thread(r, "JinkraFireworks-" + name);
            t.setDaemon(true);
            return t;
        });
        scope.onClose(pool::shutdownNow);
        http.setExecutor(pool);
        http.createContext("/", x -> handle(x, scheme, hosts));
        http.start();
        scope.onClose(() -> http.stop(0));
    }

    /** 自签名证书，首次开启时用 Java 自带的 keytool 生成。口令只为满足格式，保密靠文件本身。 */
    private SSLContext tls(Path file) throws IOException, GeneralSecurityException {
        char[] pass = "jinkra-fireworks".toCharArray();
        if (!Files.exists(file)) {
            Process p = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "keytool").toString(),
                "-genkeypair", "-alias", "web", "-keyalg", "EC", "-groupname", "secp256r1", "-validity", "3650",
                "-dname", "CN=JinkraFireworks", "-storetype", "PKCS12", "-keystore", file.toString(),
                "-storepass", new String(pass)).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            try {
                if (!p.waitFor(20, TimeUnit.SECONDS) || p.exitValue() != 0) throw new IOException("keytool 生成证书失败");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("生成证书被中断", e);
            } finally {
                p.destroy();
            }
        }
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(file)) {
            store.load(in, pass);
        }
        KeyManagerFactory keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        keys.init(store, pass);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(keys.getKeyManagers(), null, null);
        scope.log().info("网页对外入口的证书 SHA-256 指纹：" + HexFormat.ofDelimiter(":").withUpperCase()
            .formatHex(MessageDigest.getInstance("SHA-256").digest(store.getCertificate("web").getEncoded())));
        return context;
    }

    /** 没有开启对外入口时返回 null。 */
    String publicUrl() {
        return publicAddress == null ? null : "https://" + publicAddress + "/";
    }

    String url() {
        return "http://127.0.0.1:" + port + "/#token=" + token;
    }

    private static String token(Path file) throws IOException {
        if (Files.exists(file)) {
            String t = Files.readString(file).strip();
            if (t.length() >= 32) return t;
        }
        byte[] b = new byte[24];
        new SecureRandom().nextBytes(b);
        String t = HexFormat.of().formatHex(b);
        Files.writeString(file, t);
        return t;
    }

    private void handle(HttpExchange x, String scheme, String hosts) {
        try (x) {
            String host = x.getRequestHeaders().getFirst("Host"), origin = x.getRequestHeaders().getFirst("Origin");
            // 防止别的网站借用浏览器访问本机端口（DNS 重绑定、跨站请求）
            if (host == null || !host.matches(hosts)
                || origin != null && !origin.equals(scheme + "://" + host)) {
                send(x, 403, "text/plain", "forbidden".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String path = x.getRequestURI().getPath();
            if (path.equals("/")) {
                x.getResponseHeaders().set("Content-Security-Policy",
                    "default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; connect-src 'self'; frame-ancestors 'none'");
                send(x, 200, "text/html; charset=utf-8", page);
                return;
            }
            String given = x.getRequestHeaders().getFirst("X-Token");
            boolean open = scheme.equals("https");
            if (open && path.equals("/api/login") && x.getRequestMethod().equals("POST")) {
                reply(x, login(x));
                return;
            }
            if (open && !login.valid(given)) {
                reply(x, error(401, "请先登录"));
                return;
            }
            if (!open && (given == null || !MessageDigest.isEqual(given.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8)))) {
                reply(x, error(401, "令牌不对，请在游戏里执行 /jfw web 重新获取链接"));
                return;
            }
            Reply r;
            try {
                r = route(x.getRequestMethod(), path, x);
            } catch (Store.Conflict e) {
                r = error(409, "服务器上的版本已被修改");
            } catch (IllegalArgumentException | IllegalStateException e) {
                r = error(400, e.getMessage());
            } catch (IOException e) {
                throw e;
            } catch (Exception e) {
                scope.log().log(Level.WARNING, "网页请求出错", e);
                r = error(500, "请求无法处理，详情见服务器控制台");
            }
            reply(x, r);
        } catch (Exception e) {
            if (!scope.closed()) scope.log().log(Level.WARNING, "网页请求出错", e);
        }
    }

    private Reply login(HttpExchange x) throws IOException, GeneralSecurityException {
        try {
            byte[] b = x.getRequestBody().readNBytes(4096);
            JsonObject in = JsonParser.parseString(new String(b, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject o = new JsonObject();
            o.addProperty("token", login.login(x.getRemoteAddress().getAddress().getHostAddress(),
                field(in, "user").getAsString(), field(in, "password").getAsString()));
            return ok(o);
        } catch (IllegalArgumentException e) {
            return error(403, e.getMessage());
        } catch (RuntimeException e) {
            return error(400, "请求格式不对");
        }
    }

    private Reply route(String method, String path, HttpExchange x) throws Exception {
        String[] p = path.split("/");
        String what = p.length > 2 && p[1].equals("api") ? p[2] : "", id = p.length > 3 ? p[3] : null;
        switch (method + " " + what) {
            case "GET state" -> {
                return ok(sync(core::state));
            }
            case "GET shows" -> {
                Store.Entry e = id == null ? null : store.show(id);
                if (e == null) return error(404, "没有这场演出");
                JsonObject o = new JsonObject();
                o.addProperty("rev", e.rev());
                o.add("show", JsonParser.parseString(e.json()));
                return ok(o);
            }
            case "PUT shows" -> {
                JsonObject in = body(x);
                String rev = in.has("rev") && !in.get("rev").isJsonNull() ? in.get("rev").getAsString() : null;
                Store.Entry e = store.saveShow(String.valueOf(id), field(in, "show").toString(), rev);
                JsonObject o = new JsonObject();
                o.addProperty("rev", e.rev());
                return ok(o);
            }
            case "DELETE shows" -> {
                return store.deleteShow(String.valueOf(id)) ? ok(new JsonObject()) : error(404, "没有这场演出");
            }
            case "POST play" -> {
                JsonObject in = body(x);
                String show = field(in, "show").getAsString();
                long from = in.has("from") ? Math.max(0, in.get("from").getAsLong()) : 0;
                String viewer = in.has("viewer") && !in.get("viewer").isJsonNull() ? in.get("viewer").getAsString() : null;
                CompletableFuture<Void> started = sync(() -> {
                    UUID uuid = null;
                    if (viewer != null) {
                        Player player = Bukkit.getPlayerExact(viewer);
                        if (player == null) throw new IllegalArgumentException("玩家不在线：" + viewer);
                        uuid = player.getUniqueId();
                    }
                    return core.play(show, from, uuid);
                });
                await(started, 25);
                return ok(new JsonObject());
            }
            case "POST stop" -> {
                JsonObject o = new JsonObject();
                o.addProperty("stopped", sync(() -> core.timetable().cancelCountdowns() + core.stage().stop(null)));
                return ok(o);
            }
            case "POST tips" -> {
                JsonObject o = new JsonObject();
                o.addProperty("players", sync(() -> core.remind()));
                return ok(o);
            }
            case "POST countdown" -> {
                String show = field(body(x), "show").getAsString();
                return ok(sync(() -> core.timetable().countdown(show, 10).json()));
            }
            case "POST schedule" -> {
                JsonObject in = body(x);
                long at = Timetable.parse(field(in, "time").getAsString());
                String show = field(in, "show").getAsString();
                boolean burst = !in.has("alignBurst") || in.get("alignBurst").getAsBoolean();
                return ok(sync(() -> core.timetable().add(show, at, burst).json()));
            }
            case "DELETE schedule" -> {
                if (id == null || !id.matches("\\d{1,9}")) return error(400, "编号不对");
                int n = Integer.parseInt(id);
                return sync(() -> core.timetable().remove(n)) ? ok(new JsonObject()) : error(404, "没有这个定时");
            }
            default -> {
                return error(404, "没有这个接口");
            }
        }
    }

    private static JsonObject body(HttpExchange x) throws IOException {
        byte[] b = x.getRequestBody().readNBytes(MAX_BODY + 1);
        if (b.length > MAX_BODY) throw new IllegalArgumentException("内容太大");
        try {
            return JsonParser.parseString(new String(b, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("请求格式不对");
        }
    }

    private static JsonElement field(JsonObject o, String key) {
        if (!o.has(key)) throw new IllegalArgumentException("缺少字段：" + key);
        return o.get(key);
    }

    private <T> T sync(Callable<T> job) throws Exception {
        CompletableFuture<T> f = new CompletableFuture<>();
        scope.sync(() -> {
            try {
                f.complete(job.call());
            } catch (Throwable t) {
                f.completeExceptionally(t);
            }
        });
        return await(f, 5);
    }

    private static <T> T await(CompletableFuture<T> f, int seconds) throws Exception {
        try {
            return f.get(seconds, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            throw new IllegalStateException("服务器没有及时响应");
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception c ? c : e;
        }
    }

    private static Reply ok(JsonObject o) {
        return new Reply(200, o);
    }

    private static Reply error(int status, String message) {
        JsonObject o = new JsonObject();
        o.addProperty("error", String.valueOf(message));
        return new Reply(status, o);
    }

    private static void reply(HttpExchange x, Reply r) throws IOException {
        send(x, r.status, "application/json; charset=utf-8", r.body.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange x, int status, String type, byte[] body) throws IOException {
        x.getResponseHeaders().set("Content-Type", type);
        x.getResponseHeaders().set("Cache-Control", "no-store");
        x.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        x.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        x.getResponseBody().write(body);
    }
}
