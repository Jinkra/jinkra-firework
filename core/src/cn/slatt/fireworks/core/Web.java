package cn.slatt.fireworks.core;

import cn.slatt.fireworks.loader.Scope;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** 编辑器网页和接口。只监听 127.0.0.1，并要求令牌；游戏操作都转回主线程。 */
final class Web {
    private static final int MAX_BODY = 2 * 1024 * 1024;
    private final Scope scope;
    private final Store store;
    private final Core core;
    private final int port;
    private final byte[] page;
    private final String token;

    private record Reply(int status, JsonObject body) {}

    Web(Scope scope, Store store, Core core, int port) throws IOException {
        this.scope = scope;
        this.store = store;
        this.core = core;
        this.port = port;
        try (InputStream in = Web.class.getClassLoader().getResourceAsStream("editor.html")) {
            if (in == null) throw new IOException("core.jar 里缺少 editor.html");
            page = in.readAllBytes();
        }
        token = token(scope.dataDir().resolve("web-token.txt"));
        ExecutorService pool = Executors.newFixedThreadPool(4, r -> {
            Thread t = new Thread(r, "JinkraFireworks-web");
            t.setDaemon(true);
            return t;
        });
        scope.onClose(pool::shutdownNow);
        HttpServer http = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        http.setExecutor(pool);
        http.createContext("/", this::handle);
        http.start();
        scope.onClose(() -> http.stop(0));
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

    private void handle(HttpExchange x) {
        try (x) {
            String host = x.getRequestHeaders().getFirst("Host"), origin = x.getRequestHeaders().getFirst("Origin");
            // 防止别的网站借用浏览器访问本机端口（DNS 重绑定、跨站请求）
            if (host == null || !host.matches("(127\\.0\\.0\\.1|localhost)(:\\d+)?")
                || origin != null && !origin.equals("http://" + host)) {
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
            if (given == null || !MessageDigest.isEqual(given.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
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
