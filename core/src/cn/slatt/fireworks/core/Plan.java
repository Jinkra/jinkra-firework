package cn.slatt.fireworks.core;

import cn.slatt.fireworks.core.Show.Burst;
import cn.slatt.fireworks.core.Show.Cue;
import cn.slatt.fireworks.core.Show.Kind;
import cn.slatt.fireworks.core.Show.Shell;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 演出编译后的结果：按时间排好序的事件，坐标仍是相对坐标。纯计算，可在任意线程运行。 */
record Plan(List<Event> events, Vec min, Vec max, long firstLaunch, long firstBurst, long end) {
    /** 子火箭提前这么多 tick 生成，确保客户端先收到实体再收到爆炸。 */
    static final int LEAD_TICKS = 2;

    enum Type { ROCKET, CLUSTER, PATTERN }

    /** from 是生成位置；ROCKET 每 tick 移动 step，经过 ticks 后爆炸。 */
    record Event(Type type, long ms, Shell shell, Vec from, Vec step, int ticks, boolean detail, int index) {
        int rockets() {
            return switch (type) {
                case ROCKET -> 1;
                case CLUSTER -> shell.count();
                case PATTERN -> 0;
            };
        }
    }

    static Plan of(Show show) {
        List<Event> events = new ArrayList<>();
        double[] box = {0, 0, 0, 0, 0, 0};
        long firstLaunch = Long.MAX_VALUE, firstBurst = Long.MAX_VALUE, end = 0;
        int index = 0;
        for (Cue cue : show.cues()) {
            Shell shell = show.shells().get(cue.shell());
            int ticks = Math.max(LEAD_TICKS, (int) Math.round(shell.flight() * 20));
            int order = 0;
            for (String point : cue.points()) {
                Vec from = show.points().get(point);
                for (int j = 0; j < cue.count(); j++, order++, index++) {
                    double spread = cue.count() == 1 ? 0 : cue.fan() * (j / (cue.count() - 1.0) - 0.5);
                    Vec rise = direction(cue.tilt() + spread, cue.pan()).times(shell.height());
                    Vec apex = from.plus(rise);
                    long launch = cue.ms() + order * cue.interval();
                    long burst = launch + ticks * 50L;
                    events.add(new Event(Type.ROCKET, launch, shell, from, rise.times(1.0 / ticks), ticks, cue.detail(), index));
                    if (shell.kind() == Kind.GIANT) {
                        events.add(new Event(Type.CLUSTER, burst - LEAD_TICKS * 50L, shell, apex, null, LEAD_TICKS, cue.detail(), index));
                    } else if (shell.kind() == Kind.PATTERN) {
                        events.add(new Event(Type.PATTERN, burst, shell, apex, null, 0, cue.detail(), index));
                    }
                    double[] reach = reach(shell);
                    grow(box, from, 1, 1);
                    grow(box, apex, reach[0], reach[1]);
                    firstLaunch = Math.min(firstLaunch, launch);
                    firstBurst = Math.min(firstBurst, burst);
                    end = Math.max(end, burst + 3000 + (shell.kind() == Kind.PATTERN ? (long) (shell.hold() * 1000) : 0));
                }
            }
        }
        if (events.isEmpty()) throw new IllegalArgumentException("演出里还没有燃放条目");
        events.sort(Comparator.comparingLong(Event::ms));
        return new Plan(List.copyOf(events), new Vec(box[0], box[1], box[2]), new Vec(box[3], box[4], box[5]),
            firstLaunch, firstBurst, end);
    }

    /** tilt 向观众右侧倾斜，pan 向远处倾斜。 */
    private static Vec direction(double tilt, double pan) {
        double t = Math.toRadians(tilt), p = Math.toRadians(pan);
        return new Vec(Math.sin(t), Math.cos(t) * Math.cos(p), Math.cos(t) * Math.sin(p));
    }

    /** 巨型烟花里第 i 发相对中心的位置。网页预览用的是同一公式。 */
    static Vec cluster(Shell shell, int i) {
        int n = shell.count();
        if (shell.ring()) {
            double a = 2 * Math.PI * i / n;
            return new Vec(Math.cos(a), Math.sin(a), 0).times(shell.radius());
        }
        double y = 1 - 2 * (i + 0.5) / n, r = Math.sqrt(1 - y * y), a = i * Math.PI * (3 - Math.sqrt(5));
        return new Vec(r * Math.cos(a), y, r * Math.sin(a)).times(shell.radius());
    }

    private static double[] reach(Shell shell) {
        if (shell.kind() == Kind.PATTERN) {
            double w = 0;
            for (Show.Dot d : shell.dots()) w = Math.max(w, Math.abs(d.x()));
            return new double[] {w * shell.size() + 1, shell.size() / 2 + 1};
        }
        double r = 0;
        for (Burst b : shell.bursts()) r = Math.max(r, b.shape().equals("BALL") || b.shape().equals("BURST") ? 4 : 7);
        if (shell.kind() == Kind.GIANT) r += shell.radius();
        return new double[] {r, r};
    }

    private static void grow(double[] box, Vec v, double h, double y) {
        box[0] = Math.min(box[0], v.x() - h);
        box[1] = Math.min(box[1], v.y() - y);
        box[2] = Math.min(box[2], v.z() - h);
        box[3] = Math.max(box[3], v.x() + h);
        box[4] = Math.max(box[4], v.y() + y);
        box[5] = Math.max(box[5], v.z() + h);
    }
}
