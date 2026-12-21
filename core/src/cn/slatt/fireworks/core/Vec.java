package cn.slatt.fireworks.core;

record Vec(double x, double y, double z) {
    Vec plus(Vec o) {
        return new Vec(x + o.x, y + o.y, z + o.z);
    }

    Vec times(double k) {
        return new Vec(x * k, y * k, z * k);
    }

    /** 观众视角的相对向量转成世界方向，yaw 是观众面朝舞台的方向（Minecraft 角度）。 */
    Vec rotate(double yaw) {
        double s = Math.sin(Math.toRadians(yaw)), c = Math.cos(Math.toRadians(yaw));
        return new Vec(-c * x - s * z, y, -s * x + c * z);
    }
}
