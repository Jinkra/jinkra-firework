package cn.slatt.fireworks.core;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 书法字：把毛笔字的墨迹拆成小方格，用文字展示实体拼出来，按运笔方向一段段渐显，最后一起渐隐。
 * 分辨率比粒子高得多，流量却很小。只在主线程调用。
 */
final class Ink {
    /** 粗体方块和两个粗体空格都是 10 像素宽，行高也是 10 像素，正好是正方形的格子。 */
    private static final String FULL = "\u2588", EMPTY = "  ";
    private static final float CELL = 10 * 0.025f;
    private static final int EDGE_OPACITY = 150;

    /** 一段笔画。start 是开始渐显的 tick。 */
    private record Part(Component text, Transformation pose, int start, int opacity) {}

    private final Stage.Run run;
    private final Show.Brush look;
    private final Location center;
    private final List<Part> parts = new ArrayList<>();
    private final TextDisplay[] entities;
    private final int enter, exit, leave;

    Ink(Stage.Run run, Plan.Event event) {
        this.run = run;
        this.look = event.shell().brush();
        this.center = run.world(event.from());
        this.enter = Math.max(1, ticks(look.enter()));
        this.exit = Math.max(1, ticks(look.exit()));
        this.leave = ticks(look.reveal() + look.enter() + look.hold());
        double yaw = run.show.yaw;
        Vector3f x = joml(new Vec(1, 0, 0).rotate(yaw)), z = joml(new Vec(0, 0, -1).rotate(yaw)), y = new Vector3f(z).cross(x);
        Quaternionf turn = new Quaternionf().setFromNormalized(new Matrix3f(x, y, z));
        float cell = (float) look.size() / look.rows().size(), scale = cell / CELL;
        int bands = bands(look.rows());
        for (int b = 0; b < bands; b++) {
            int start = (int) Math.round(look.reveal() * 20 * b / bands);
            // 描边在后面，往下错开半格，正好填住两行之间的缝
            for (boolean edge : new boolean[] {true, false}) {
                List<String> rows = edge ? look.edge() : look.rows();
                Box box = box(rows, (char) ('a' + b));
                if (box == null) continue;
                Component text = text(rows, (char) ('a' + b), edge, box);
                double side = (box.left + box.right + 1 - rows.getFirst().length()) / 2.0 * cell, up = (rows.size() - 1 - box.bottom) * cell;
                Vector3f at = new Vector3f(y).mul((float) up - (float) look.size() / 2 - (edge ? cell * 0.4f : 0))
                    .add(new Vector3f(x).mul((float) side)).add(new Vector3f(z).mul(edge ? -0.15f : 0));
                parts.add(new Part(text, new Transformation(at, turn, new Vector3f(scale, scale, 1), new Quaternionf()), start, edge ? EDGE_OPACITY : 255));
            }
        }
        this.entities = new TextDisplay[parts.size()];
    }

    static int bands(List<String> rows) {
        return rows.stream().flatMapToInt(String::chars).max().orElse('a') - 'a' + 1;
    }

    private static int ticks(double seconds) {
        return (int) Math.round(seconds * 20);
    }

    /** t 是出现后的 tick 数。返回 true 表示放完了。 */
    boolean tick(int t) {
        if (t >= leave + exit) {
            close();
            return true;
        }
        for (int i = 0; i < entities.length; i++) {
            Part p = parts.get(i);
            if (t < p.start) continue;
            boolean fresh = entities[i] == null;
            if (!fresh && t > p.start + enter + 1 && t < leave) continue;
            double k = Math.clamp(t < leave ? (double) (t - p.start) / enter : 1 - (double) (t - leave) / exit, 0, 1);
            // 透明度 0 到 3 会被客户端当成不透明，所以从 4 起
            byte opacity = (byte) (int) (4 + (p.opacity - 4) * k);
            if (fresh) entities[i] = spawn(p, opacity);
            else entities[i].setTextOpacity(opacity);
        }
        return false;
    }

    void close() {
        for (TextDisplay e : entities) if (e != null) e.remove();
    }

    private TextDisplay spawn(Part p, byte opacity) {
        return run.show.world.spawn(center, TextDisplay.class, t -> {
            t.addScoreboardTag(Stage.TAG);
            t.setPersistent(false);
            t.text(p.text);
            t.setLineWidth(100_000);
            t.setAlignment(TextDisplay.TextAlignment.LEFT);
            t.setBillboard(Display.Billboard.FIXED);
            t.setBrightness(new Display.Brightness(15, 15));
            t.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            t.setViewRange(8);
            t.setTextOpacity(opacity);
            t.setTransformation(p.pose);
            run.showOnly(t);
        });
    }

    /** 一段笔画占的格子范围，含两端。 */
    private record Box(int left, int right, int top, int bottom) {}

    private static Box box(List<String> rows, char band) {
        int left = Integer.MAX_VALUE, right = -1, top = -1, bottom = -1;
        for (int r = 0; r < rows.size(); r++) {
            int first = rows.get(r).indexOf(band);
            if (first < 0) continue;
            left = Math.min(left, first);
            right = Math.max(right, rows.get(r).lastIndexOf(band));
            if (top < 0) top = r;
            bottom = r;
        }
        return right < 0 ? null : new Box(left, right, top, bottom);
    }

    /** 只写这一段占的范围：客户端每帧都要逐字处理，连空格也算，所以四周和行尾的空白一律不要。 */
    private Component text(List<String> rows, char band, boolean edge, Box box) {
        TextComponent.Builder out = Component.text().decorate(TextDecoration.BOLD);
        for (int r = box.top; r <= box.bottom; r++) {
            StringBuilder b = new StringBuilder();
            for (int c = box.left, last = rows.get(r).lastIndexOf(band); c <= last; c++) b.append(rows.get(r).charAt(c) == band ? FULL : EMPTY);
            if (r < box.bottom) b.append('\n');
            double k = (double) r / Math.max(1, rows.size() - 1);
            out.append(Component.text(b.toString(), TextColor.color(edge ? look.rim() : k < 0.5 ? mix(look.top(), look.middle(), k * 2) : mix(look.middle(), look.bottom(), k * 2 - 1))));
        }
        return out.build();
    }

    private static int mix(int a, int b, double k) {
        int c = 0;
        for (int s = 0; s <= 16; s += 8) c |= (int) ((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * k) << s;
        return c;
    }

    private static Vector3f joml(Vec v) {
        return new Vector3f((float) v.x(), (float) v.y(), (float) v.z());
    }
}
