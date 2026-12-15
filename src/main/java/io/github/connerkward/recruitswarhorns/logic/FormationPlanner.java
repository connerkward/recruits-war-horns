package io.github.connerkward.recruitswarhorns.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure formation geometry for the Officer's Horn (see README). Recruits' own FormationUtils places recruits in
 * list order; these plans sort by kit: shields then pikes then other melee in the front rank (centre first), shot in the
 * rear rank, horse on the flanks. Coordinates are world x/z; yaw is Minecraft yaw (0 = facing +z / south).
 */
public final class FormationPlanner {
    private FormationPlanner() {}

    /** Kit class, in front-rank priority order for FRONT. */
    public enum Role { SHIELD, PIKE, MELEE, RANGED, HORSE }

    /** One planned spot. {@code index} = position of the recruit in the input list; facing = yaw it should face. */
    public record Slot(int index, double x, double z, float facing) {}

    public static final double SPACING = 1.75;
    public static final double RANK_GAP = 2.0;
    public static final double LINE_AHEAD = 4.0;

    static boolean front(Role r) { return r == Role.SHIELD || r == Role.PIKE || r == Role.MELEE; }

    /** Offsets 0, +1, -1, +2, -2 ... so the first (best) men stand in the centre. */
    static double centreOut(int k) { return (k % 2 == 1) ? (k + 1) / 2 : -(k / 2); }

    /**
     * Two-rank line facing {@code yaw}, centred {@link #LINE_AHEAD} blocks ahead of (ox, oz). Front rank: SHIELD, PIKE, MELEE
     * (centre first); rear rank {@link #RANK_GAP} behind: RANGED; HORSE splits to both flanks of the front rank.
     * If there are no front-rank men, the ranged stand in the front rank (a line of shot).
     */
    public static List<Slot> line(List<Role> roles, double ox, double oz, float yaw) {
        double fx = -Math.sin(Math.toRadians(yaw)), fz = Math.cos(Math.toRadians(yaw));
        double lx = fz, lz = -fx; // perpendicular (to the right of the facing direction, sign irrelevant)
        double cx = ox + fx * LINE_AHEAD, cz = oz + fz * LINE_AHEAD;

        List<Integer> frontIdx = new ArrayList<>(), rearIdx = new ArrayList<>(), horseIdx = new ArrayList<>();
        for (int i = 0; i < roles.size(); i++) {
            Role r = roles.get(i);
            if (front(r)) frontIdx.add(i);
            else if (r == Role.RANGED) rearIdx.add(i);
            else horseIdx.add(i);
        }
        frontIdx.sort(Comparator.comparingInt(i -> roles.get(i).ordinal()));
        boolean shotInFront = frontIdx.isEmpty();
        if (shotInFront) { frontIdx = rearIdx; rearIdx = new ArrayList<>(); }

        List<Slot> out = new ArrayList<>();
        for (int k = 0; k < frontIdx.size(); k++) {
            double off = centreOut(k) * SPACING;
            out.add(new Slot(frontIdx.get(k), cx + lx * off, cz + lz * off, yaw));
        }
        double rx = cx - fx * RANK_GAP, rz = cz - fz * RANK_GAP;
        for (int k = 0; k < rearIdx.size(); k++) {
            double off = centreOut(k) * SPACING;
            out.add(new Slot(rearIdx.get(k), rx + lx * off, rz + lz * off, yaw));
        }
        // Flanks: beyond the widest front-rank man, alternating right/left.
        int half = (frontIdx.size() + 1) / 2;
        for (int k = 0; k < horseIdx.size(); k++) {
            int side = (k % 2 == 0) ? 1 : -1;
            double off = side * (half + 1 + k / 2) * SPACING * 1.5;
            out.add(new Slot(horseIdx.get(k), cx + lx * off, cz + lz * off, yaw));
        }
        return out;
    }

    /** Radius that fits n men at {@link #SPACING} on a circle, never under {@code min}. */
    public static double ringRadius(int n, double min) {
        return Math.max(min, n * SPACING / (2 * Math.PI));
    }

    /**
     * Ring round (cx, cz), everyone facing out. {@code twoRank}: melee on an outer ring at radius + RANK_GAP, ranged on the
     * inner ring at {@code radius} (circle the wagons); otherwise one ring, melee and ranged alternating.
     */
    public static List<Slot> ring(List<Role> roles, double cx, double cz, double radius, boolean twoRank) {
        List<Slot> out = new ArrayList<>();
        if (!twoRank) {
            // interleave melee and ranged so the shot is spread round the ring
            List<Integer> m = new ArrayList<>(), r = new ArrayList<>();
            for (int i = 0; i < roles.size(); i++) (roles.get(i) == Role.RANGED ? r : m).add(i);
            List<Integer> order = new ArrayList<>();
            int a = 0, b = 0;
            while (a < m.size() || b < r.size()) {
                if (a < m.size()) order.add(m.get(a++));
                if (b < r.size()) order.add(r.get(b++));
            }
            double rad = Math.max(radius, ringRadius(order.size(), radius));
            place(out, order, cx, cz, rad);
            return out;
        }
        List<Integer> outer = new ArrayList<>(), inner = new ArrayList<>();
        for (int i = 0; i < roles.size(); i++) (roles.get(i) == Role.RANGED ? inner : outer).add(i);
        if (outer.isEmpty()) { outer = inner; inner = new ArrayList<>(); }
        double ro = Math.max(radius + RANK_GAP, ringRadius(outer.size(), radius + RANK_GAP));
        place(out, outer, cx, cz, ro);
        double ri = Math.max(radius, Math.min(ro - RANK_GAP, ringRadius(inner.size(), radius)));
        place(out, inner, cx, cz, ri);
        return out;
    }

    private static void place(List<Slot> out, List<Integer> idx, double cx, double cz, double rad) {
        int n = idx.size();
        for (int k = 0; k < n; k++) {
            double a = 2 * Math.PI * k / n;
            double dx = Math.sin(a) * rad, dz = Math.cos(a) * rad;
            // facing out: yaw whose forward (-sin y, cos y) equals (dx, dz)/rad
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            out.add(new Slot(idx.get(k), cx + dx, cz + dz, yaw));
        }
    }
}
