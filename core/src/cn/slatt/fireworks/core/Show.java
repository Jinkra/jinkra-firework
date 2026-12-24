package cn.slatt.fireworks.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 一场演出，坐标全部是相对坐标：x 向右（观众视角），y 向上，z 远离观众。
 * 解析时完成全部校验，之后的代码可以放心使用。
 */
record Show(String id, String name, Map<String, Shell> shells, Map<String, Vec> points, List<Cue> cues, Crowd crowd) {
    static final int MAX_CUES = 2000, MAX_SHOTS = 6000, MAX_DOTS = 500, MAX_GLYPHS = 160, MAX_GIANT = 20;
    static final long MAX_MS = 60 * 60 * 1000L;
    private static final Pattern ID = Pattern.compile("[a-z0-9_-]{1,32}");
    private static final Pattern RESERVED = Pattern.compile("con|prn|aux|nul|com\\d|lpt\\d");
    private static final Set<String> SHAPES = Set.of("BALL", "BALL_LARGE", "STAR", "CREEPER", "BURST");

    enum Kind { ROCKET, GIANT, PATTERN, INK }

    record Burst(String shape, List<Integer> colors, List<Integer> fades, boolean flicker, boolean trail) {}

    /** flight 是升空秒数，height 是升空距离。radius/count/ring 用于巨型，size/hold/dots 用于图案。
     * glyph 为 true 时图案的每个点是一发小烟花，在 write 秒内依次炸开。
     * from/to 是每个点飞入前、飞出后的位置（与 dots 同单位），enter/exit 是对应秒数。
     * spin 是绕竖轴每秒转多少度，lean 是整体前倾角度，reveal 是所有点依次出现的总秒数。
     * tail 是升空火箭的彩色尾迹颜色，null 表示没有。
     * in/out 是内置的出场和退场方式，不为 null 时不用 from/to；drop 是垂落距离（图案高度的倍数）。
     * streak 让飞行中的点拖出光丝，twinkle 让停留和垂落的点随机闪烁，boom 在成形开始时加一串烟花爆炸声。
     * 有 from、hold 为 0 且 streak 时，每个点飞到终点后留下下坠的余烬。fade 是炸开后逐渐变成的颜色，null 表示不变色。
     * petal 只用于 glyph。
     */
    record Shell(Kind kind, List<Burst> bursts, double flight, double height,
                 double radius, int count, boolean ring, double size, double hold, List<Dot> dots, boolean glyph, double write, Integer tail,
                 List<Vec> from, List<Vec> to, double enter, double exit, double spin, double lean, double reveal,
                 In in, Out out, double drop, boolean streak, boolean twinkle, boolean boom, Integer fade, Petal petal, Brush brush) {
        /** 直接在空中出现、没有爆炸的类型。 */
        boolean drawn() {
            return kind == Kind.PATTERN || kind == Kind.INK;
        }
    }

    /** 书法字。rows 每个字符是一格，空格是空白，a、b、c 表示第几段写出来；edge 是描边，格式相同。size 是总高度（格）。 */
    record Brush(List<String> rows, List<String> edge, double size, double reveal, double enter, double hold, double exit,
                 int top, int middle, int bottom, int rim) {}

    /** 烟花字和真烟花队形里每一发的花型，颜色取自各点。 */
    record Petal(String shape, boolean flicker, boolean trail, Integer fade) {}

    /** 观众互动，时间单位毫秒。eye 是观众席，free 是可以挥手放烟花的各个时段，roll 是点名开始时刻（-1 表示没有），
     * chatFrom 到 chatTo 之间在聊天里说祝福会放一发。
     */
    record Crowd(Vec eye, List<long[]> free, long roll, long chatFrom, long chatTo) {
        /** 当前在第几个自由燃放时段，不在则为 -1。 */
        int window(long now) {
            for (int i = 0; i < free.size(); i++) if (now >= free.get(i)[0] && now < free.get(i)[1]) return i;
            return -1;
        }
    }

    /** FADE 原地渐显，BURST 从中心炸开、先快后慢。 */
    enum In { FADE, BURST }

    /** FADE 原地渐隐，FALL 一边垂落一边熄灭。 */
    enum Out { FADE, FALL }

    /** 图案上的一点，坐标以图案高度为 1。 */
    /** push 是爆炸时的速度（格/tick），BURST 花型的火花会朝这个方向喷出去。delay 是相对图案开始的秒数，负数表示按顺序平均分配。 */
    record Dot(double x, double y, double z, int color, Vec push, double delay) {}

    /** 选低画质的玩家能看到多少：全部、一半、不看。文字不受影响。 */
    enum Low {
        ALL, HALF, NONE;

        boolean shows(int i) {
            // 每四发留第 1、4 发：左右交替的队形两边都还在
            return this == ALL || this == HALF && i % 4 % 3 == 0;
        }
    }

    record Cue(long ms, String shell, List<String> points, double tilt, double pan,
               int count, long interval, double fan, boolean detail, Low low) {}

    static boolean validId(String id) {
        return ID.matcher(id).matches() && !RESERVED.matcher(id).matches();
    }

    static Show parse(String id, String json) {
        if (!validId(id)) throw new IllegalArgumentException("演出 ID 只能用小写字母、数字、- 和 _，最长 32 位");
        try {
            return read(id, JsonParser.parseString(json).getAsJsonObject());
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("演出文件格式不对：" + e.getMessage(), e);
        }
    }

    private static Show read(String id, JsonObject o) {
        Map<String, Shell> shells = new HashMap<>();
        for (JsonElement e : array(o, "shells")) {
            JsonObject s = e.getAsJsonObject();
            shells.put(s.get("id").getAsString(), shell(s));
        }
        Map<String, Vec> points = new HashMap<>();
        for (JsonElement e : array(o, "points")) {
            JsonObject p = e.getAsJsonObject();
            points.put(p.get("id").getAsString(),
                new Vec(num(p, "x", 0, -200, 200), num(p, "y", 0, -64, 200), num(p, "z", 0, -200, 200)));
        }
        List<Cue> cues = new ArrayList<>();
        int shots = 0;
        for (JsonElement e : array(o, "cues")) {
            JsonObject c = e.getAsJsonObject();
            String shell = c.get("shell").getAsString();
            if (!shells.containsKey(shell)) throw new IllegalArgumentException("燃放条目引用了不存在的烟花弹：" + shell);
            List<String> at = new ArrayList<>();
            for (JsonElement p : array(c, "points")) {
                if (!points.containsKey(p.getAsString())) {
                    throw new IllegalArgumentException("燃放条目引用了不存在的发射点：" + p.getAsString());
                }
                at.add(p.getAsString());
            }
            Cue cue = new Cue((long) num(c, "t", 0, 0, MAX_MS), shell, at,
                num(c, "tilt", 0, -85, 85), num(c, "pan", 0, -85, 85),
                (int) num(c, "count", 1, 1, 50), (long) num(c, "interval", 0, 0, 10000),
                num(c, "fan", 0, 0, 170), flag(c, "detail"), low(text(c, "low")));
            shots += cue.count * at.size();
            cues.add(cue);
        }
        if (cues.size() > MAX_CUES || shots > MAX_SHOTS) {
            throw new IllegalArgumentException("演出太大：最多 " + MAX_CUES + " 个条目、" + MAX_SHOTS + " 发");
        }
        String name = o.has("name") ? o.get("name").getAsString() : id;
        return new Show(id, name, shells, points, cues, o.has("crowd") ? crowd(o.getAsJsonObject("crowd")) : null);
    }

    private static Crowd crowd(JsonObject c) {
        List<Vec> eye = path(c, "eye", 1, 200);
        List<long[]> free = new ArrayList<>();
        for (JsonElement e : array(c, "free")) free.add(span(e.getAsJsonArray()));
        long[] chat = c.has("chat") ? span(c.getAsJsonArray("chat")) : new long[] {0, -1};
        return new Crowd(eye.isEmpty() ? new Vec(0, 0, 0) : eye.get(0), free, (long) num(c, "roll", -1, -1, MAX_MS), chat[0], chat[1]);
    }

    private static long[] span(JsonArray a) {
        long from = a.get(0).getAsLong(), to = a.get(1).getAsLong();
        if (from < 0 || to < from || to > MAX_MS) throw new IllegalArgumentException("互动时段不对");
        return new long[] {from, to};
    }

    private static Petal petal(JsonObject s) {
        if (!s.has("petal")) return new Petal("BALL", false, false, null);
        JsonObject p = s.getAsJsonObject("petal");
        String shape = p.has("shape") ? text(p, "shape") : "BALL";
        if (!SHAPES.contains(shape)) throw new IllegalArgumentException("未知的爆炸形状：" + shape);
        return new Petal(shape, flag(p, "flicker"), flag(p, "trail"), text(p, "fade").isEmpty() ? null : color(text(p, "fade")));
    }

    private static Brush brush(JsonObject s) {
        List<String> rows = rows(s, "rows"), edge = rows(s, "edge");
        if (rows.isEmpty() || rows.size() != edge.size() || rows.getFirst().length() != edge.getFirst().length()) throw new IllegalArgumentException("书法字的描边和正文大小不一致");
        List<Integer> c = colors(s, "colors");
        if (c.size() != 4) throw new IllegalArgumentException("书法字要有 4 种颜色：上、中、下、描边");
        return new Brush(rows, edge, num(s, "size", 25, 1, 100), num(s, "reveal", 0.8, 0, 15), num(s, "enter", 0.5, 0, 10), num(s, "hold", 3, 0, 30),
            num(s, "exit", 1.2, 0, 10), c.get(0), c.get(1), c.get(2), c.get(3));
    }

    private static List<String> rows(JsonObject s, String key) {
        List<String> list = new ArrayList<>();
        for (JsonElement e : array(s, key)) {
            String r = e.getAsString();
            if (!r.matches("[ a-l]{1,200}") || !list.isEmpty() && r.length() != list.getFirst().length()) throw new IllegalArgumentException("书法字的格子格式不对");
            list.add(r);
        }
        if (list.size() > 100) throw new IllegalArgumentException("书法字最多 100 行");
        return List.copyOf(list);
    }

    private static Shell shell(JsonObject s) {
        Kind kind = Kind.valueOf(s.get("kind").getAsString().toUpperCase(java.util.Locale.ROOT));
        List<Burst> bursts = new ArrayList<>();
        for (JsonElement e : array(s, "bursts")) {
            JsonObject b = e.getAsJsonObject();
            String shape = b.get("shape").getAsString();
            if (!SHAPES.contains(shape)) throw new IllegalArgumentException("未知的爆炸形状：" + shape);
            List<Integer> colors = colors(b, "colors");
            if (colors.isEmpty()) throw new IllegalArgumentException("每层爆炸至少要有一种颜色");
            bursts.add(new Burst(shape, colors, colors(b, "fades"), flag(b, "flicker"), flag(b, "trail")));
        }
        if (bursts.size() > 8) throw new IllegalArgumentException("一发最多 8 层爆炸");
        if (kind != Kind.PATTERN && kind != Kind.INK && bursts.isEmpty()) throw new IllegalArgumentException("烟花弹至少要有一层爆炸");
        List<Dot> dots = new ArrayList<>();
        for (JsonElement e : array(s, "dots")) {
            JsonArray d = e.getAsJsonArray();
            double x = d.get(0).getAsDouble(), y = d.get(1).getAsDouble();
            if (!(Math.abs(x) <= 20 && Math.abs(y) <= 2)) throw new IllegalArgumentException("图案点超出范围");
            double z = d.size() > 3 ? d.get(3).getAsDouble() : 0;
            if (!(Math.abs(z) <= 20)) throw new IllegalArgumentException("图案点超出范围");
            Vec push = d.size() > 6 ? new Vec(d.get(4).getAsDouble(), d.get(5).getAsDouble(), d.get(6).getAsDouble()) : new Vec(0, 0, 0);
            // 速度包里每个方向最多 3.9，再快会被截断
            if (!(Math.abs(push.x()) <= 3.9 && Math.abs(push.y()) <= 3.9 && Math.abs(push.z()) <= 3.9)) throw new IllegalArgumentException("喷射速度每个方向最多 3.9");
            dots.add(new Dot(x, y, z, color(d.get(2).getAsString()), push, d.size() > 7 ? Math.clamp(d.get(7).getAsDouble(), 0, 10) : -1));
        }
        if (dots.size() > MAX_DOTS) throw new IllegalArgumentException("图案最多 " + MAX_DOTS + " 个点");
        boolean glyph = s.has("style") && s.get("style").getAsString().equals("firework");
        if (glyph && dots.size() > MAX_GLYPHS) throw new IllegalArgumentException("烟花字最多 " + MAX_GLYPHS + " 个点");
        return new Shell(kind, bursts, num(s, "flight", 1.5, kind == Kind.PATTERN || kind == Kind.INK ? 0 : 0.1, 6), num(s, "height", 30, 0, 150),
            num(s, "radius", 6, 0, 40), (int) num(s, "count", 12, 1, MAX_GIANT),
            s.has("form") && s.get("form").getAsString().equals("ring"),
            num(s, "size", 12, 1, 60), num(s, "hold", 3, 0, 15), dots, glyph, num(s, "write", 1, 0.3, 10),
            s.has("tail") && !s.get("tail").isJsonNull() ? color(s.get("tail").getAsString()) : null,
            path(s, "from", dots.size(), 20), path(s, "to", dots.size(), 20), num(s, "enter", 0.4, 0.1, 6), num(s, "exit", 1.5, 0.1, 6),
            num(s, "spin", 0, -360, 360), num(s, "lean", 0, -90, 90), num(s, "reveal", 0, 0, 15),
            text(s, "enter_as").equals("fade") ? In.FADE : text(s, "enter_as").equals("burst") ? In.BURST : null,
            text(s, "exit_as").equals("fade") ? Out.FADE : text(s, "exit_as").equals("fall") ? Out.FALL : null,
            num(s, "drop", 0.4, 0, 5), flag(s, "streak"), flag(s, "twinkle"), flag(s, "boom"),
            text(s, "fade").isEmpty() ? null : color(text(s, "fade")), petal(s),
            kind == Kind.INK ? brush(s) : null);
    }

    /** 空列表表示没有；否则必须和点一一对应。 */
    private static List<Vec> path(JsonObject s, String key, int size, double max) {
        List<Vec> list = new ArrayList<>();
        for (JsonElement e : array(s, key)) {
            JsonArray d = e.getAsJsonArray();
            Vec v = new Vec(d.get(0).getAsDouble(), d.get(1).getAsDouble(), d.get(2).getAsDouble());
            if (!(Math.abs(v.x()) <= max && Math.abs(v.y()) <= max && Math.abs(v.z()) <= max)) throw new IllegalArgumentException("图案点超出范围");
            list.add(v);
        }
        if (!list.isEmpty() && list.size() != size) throw new IllegalArgumentException(key + " 的点数和图案不一致");
        return list;
    }

    private static JsonArray array(JsonObject o, String key) {
        return o.has(key) ? o.getAsJsonArray(key) : new JsonArray();
    }

    private static String text(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
    }

    private static Low low(String v) {
        return switch (v) {
            case "", "all" -> Low.ALL;
            case "half" -> Low.HALF;
            case "none" -> Low.NONE;
            default -> throw new IllegalArgumentException("low 只能是 all、half 或 none");
        };
    }

    private static boolean flag(JsonObject o, String key) {
        return o.has(key) && o.get(key).getAsBoolean();
    }

    private static double num(JsonObject o, String key, double def, double min, double max) {
        double v = o.has(key) ? o.get(key).getAsDouble() : def;
        if (!(v >= min && v <= max)) {
            throw new IllegalArgumentException(key + " 应在 " + min + " 到 " + max + " 之间，实际是 " + v);
        }
        return v;
    }

    private static List<Integer> colors(JsonObject o, String key) {
        List<Integer> list = new ArrayList<>();
        for (JsonElement e : array(o, key)) list.add(color(e.getAsString()));
        if (list.size() > 16) throw new IllegalArgumentException("一层最多 16 种颜色");
        return list;
    }

    private static int color(String s) {
        if (!s.matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("颜色格式应为 #RRGGBB：" + s);
        return Integer.parseInt(s.substring(1), 16);
    }
}
