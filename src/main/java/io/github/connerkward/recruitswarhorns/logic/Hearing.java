package io.github.connerkward.recruitswarhorns.logic;

/** Pure hearing rules (see README). No Minecraft types, unit-tested. */
public final class Hearing {
    private Hearing() {}

    /** Blocks of order range lost per solid block between the horn and the listener. */
    public static final double OCCLUSION_COST = 8.0;
    /** At most this many occluding blocks are counted (a hill is "far", not "never"). */
    public static final int MAX_OCCLUDERS = 6;

    /** True if a recruit at {@code distance} with {@code occluders} solid blocks on the line hears an order of {@code range}. */
    public static boolean hearsOrder(double distance, double range, int occluders) {
        return distance <= effectiveRange(range, occluders);
    }

    public static double effectiveRange(double range, int occluders) {
        int n = Math.max(0, Math.min(MAX_OCCLUDERS, occluders));
        return Math.max(0, range - OCCLUSION_COST * n);
    }

    private static final String[] POINTS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

    /**
     * Compass point of a horn at offset (dx, dz) from the listener. Minecraft: +z is south, +x is east.
     * atan2(-dx, dz) is 0 for due south, matching Minecraft yaw.
     */
    public static String compass(double dx, double dz) {
        double deg = Math.toDegrees(Math.atan2(-dx, dz));
        int i = (int) Math.floorMod(Math.round(deg / 45.0), 8);
        return POINTS[i];
    }

    /** "~90 blocks", rounded to 10 above 30 so the line doesn't flicker as players walk. */
    public static String roughDistance(double d) {
        long r = d >= 30 ? Math.round(d / 10.0) * 10 : Math.round(d);
        return "~" + r + " blocks";
    }

    /** Allies rule: other players are allies unless both are on scoreboard teams and the teams differ. Null = no team. */
    public static boolean allied(String teamA, String teamB) {
        if (teamA == null || teamB == null) return true;
        return teamA.equals(teamB);
    }

    /** True if a horizontal offset lies within a cone of {@code halfAngleDeg} around yaw (Minecraft yaw, degrees). */
    public static boolean inCone(float yawDeg, double dx, double dz, double halfAngleDeg) {
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1e-6) return true;
        double fx = -Math.sin(Math.toRadians(yawDeg)), fz = Math.cos(Math.toRadians(yawDeg));
        double cos = (fx * dx + fz * dz) / len;
        return cos >= Math.cos(Math.toRadians(halfAngleDeg));
    }
}
