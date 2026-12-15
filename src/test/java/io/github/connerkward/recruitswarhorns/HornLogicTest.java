package io.github.connerkward.recruitswarhorns;

import io.github.connerkward.recruitswarhorns.logic.FormationPlanner;
import io.github.connerkward.recruitswarhorns.logic.FormationPlanner.Role;
import io.github.connerkward.recruitswarhorns.logic.FormationPlanner.Slot;
import io.github.connerkward.recruitswarhorns.logic.Hearing;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HornLogicTest {

    // ---- calls ----
    @Test void callCycleWrapsAndGoatHornMapping() {
        assertEquals(HornCall.LINE, HornCall.VOLLEY.next());
        assertEquals(HornCall.VOLLEY, HornCall.CHARGE.next());
        assertEquals(HornCall.HOLD, HornCall.byIndex(-2));
        assertEquals(HornCall.HOLD, HornCall.forGoatHorn("ponder_goat_horn"));
        assertEquals(HornCall.VOLLEY, HornCall.forGoatHorn("admire_goat_horn"));
        assertNull(HornCall.forGoatHorn("dream_goat_horn"));
    }

    // ---- hearing ----
    @Test void occlusionShortensOrderRange() {
        assertTrue(Hearing.hearsOrder(60, 64, 0));
        assertFalse(Hearing.hearsOrder(60, 64, 1));   // 64 - 8 = 56
        assertTrue(Hearing.hearsOrder(16, 64, 6));    // 64 - 48 = 16
        assertTrue(Hearing.hearsOrder(16, 64, 40));   // capped at 6 occluders
        assertFalse(Hearing.hearsOrder(17, 64, 40));
    }

    @Test void compassMatchesMinecraftAxes() {
        assertEquals("N", Hearing.compass(0, -10));
        assertEquals("S", Hearing.compass(0, 10));
        assertEquals("E", Hearing.compass(10, 0));
        assertEquals("W", Hearing.compass(-10, 0));
        assertEquals("NE", Hearing.compass(10, -10));
        assertEquals("SW", Hearing.compass(-10, 10));
        assertEquals("~90 blocks", Hearing.roughDistance(87.3));
        assertEquals("~12 blocks", Hearing.roughDistance(12.4));
    }

    @Test void alliesAndCone() {
        assertTrue(Hearing.allied(null, null));
        assertTrue(Hearing.allied("red", null));
        assertTrue(Hearing.allied("red", "red"));
        assertFalse(Hearing.allied("red", "blue"));
        // yaw 0 faces +z
        assertTrue(Hearing.inCone(0f, 0, 10, 50));
        assertFalse(Hearing.inCone(0f, 0, -10, 50));
        assertTrue(Hearing.inCone(-90f, 10, 0, 50)); // yaw -90 faces +x
    }

    // ---- formations ----
    private static double fwd(Slot s, float yaw, double ox, double oz) {
        return (s.x() - ox) * -Math.sin(Math.toRadians(yaw)) + (s.z() - oz) * Math.cos(Math.toRadians(yaw));
    }

    @Test void lineSortsShieldsAndPikesInFrontShotBehind() {
        List<Role> roles = List.of(Role.RANGED, Role.MELEE, Role.SHIELD, Role.RANGED, Role.PIKE, Role.HORSE);
        float yaw = 37f;
        List<Slot> slots = FormationPlanner.line(roles, 100, -50, yaw);
        assertEquals(roles.size(), slots.size());
        Set<Integer> seen = new HashSet<>();
        for (Slot s : slots) assertTrue(seen.add(s.index()), "each recruit gets one slot");
        for (Slot s : slots) {
            double f = fwd(s, yaw, 100, -50);
            Role r = roles.get(s.index());
            if (r == Role.RANGED) assertEquals(FormationPlanner.LINE_AHEAD - FormationPlanner.RANK_GAP, f, 1e-6, "shot in rear rank");
            else assertEquals(FormationPlanner.LINE_AHEAD, f, 1e-6, r + " in front rank");
            assertEquals(yaw, s.facing(), 1e-6);
        }
        // The shield (best front man) takes the centre slot.
        Slot shield = slots.stream().filter(s -> roles.get(s.index()) == Role.SHIELD).findFirst().orElseThrow();
        double cx = 100 - Math.sin(Math.toRadians(yaw)) * FormationPlanner.LINE_AHEAD;
        double cz = -50 + Math.cos(Math.toRadians(yaw)) * FormationPlanner.LINE_AHEAD;
        assertEquals(cx, shield.x(), 1e-6);
        assertEquals(cz, shield.z(), 1e-6);
    }

    @Test void lineOfOnlyShotStandsInFront() {
        List<Slot> slots = FormationPlanner.line(List.of(Role.RANGED, Role.RANGED), 0, 0, 0f);
        for (Slot s : slots) assertEquals(FormationPlanner.LINE_AHEAD, fwd(s, 0f, 0, 0), 1e-6);
    }

    @Test void lineSlotsAreSpaced() {
        List<Slot> slots = FormationPlanner.line(List.of(Role.MELEE, Role.MELEE, Role.MELEE, Role.MELEE), 0, 0, 90f);
        for (int i = 0; i < slots.size(); i++) for (int j = i + 1; j < slots.size(); j++) {
            double d = Math.hypot(slots.get(i).x() - slots.get(j).x(), slots.get(i).z() - slots.get(j).z());
            assertTrue(d >= FormationPlanner.SPACING - 1e-6, "slots " + i + "," + j + " too close: " + d);
        }
    }

    @Test void wagonRingPutsMeleeOutsideFacingOut() {
        List<Role> roles = List.of(Role.SHIELD, Role.RANGED, Role.MELEE, Role.RANGED, Role.PIKE);
        List<Slot> slots = FormationPlanner.ring(roles, 10, 10, 5, true);
        assertEquals(5, slots.size());
        for (Slot s : slots) {
            double r = Math.hypot(s.x() - 10, s.z() - 10);
            if (roles.get(s.index()) == Role.RANGED) assertEquals(5, r, 1e-6);
            else assertTrue(r >= 7 - 1e-6, "melee outside: " + r);
            // facing out: forward vector points away from centre
            double fx = -Math.sin(Math.toRadians(s.facing())), fz = Math.cos(Math.toRadians(s.facing()));
            assertTrue(fx * (s.x() - 10) + fz * (s.z() - 10) > 0);
        }
    }

    @Test void rallyRingGrowsWithCount() {
        assertEquals(3.0, FormationPlanner.ringRadius(4, 3), 1e-9);
        assertTrue(FormationPlanner.ringRadius(30, 3) > 8);
        List<Slot> s = FormationPlanner.ring(java.util.Collections.nCopies(30, Role.MELEE), 0, 0, 3, false);
        double r = Math.hypot(s.get(0).x(), s.get(0).z());
        assertEquals(FormationPlanner.ringRadius(30, 3), r, 1e-6);
    }

    // ---- goat horn sounds ----
    @Test void everyCallHasADistinctVanillaGoatVariantMatchingTheGoatHornMapping() {
        Set<Integer> seen = new HashSet<>();
        for (HornCall c : HornCall.values()) {
            assertTrue(c.goatVariant >= 0 && c.goatVariant < 8, "vanilla has 8 goat horn variants");
            assertTrue(seen.add(c.goatVariant));
        }
        // ponder 0, sing 1, seek 2, feel 3, admire 4: the instrument that calls a horn is the note it sounds
        String[] names = {"ponder", "sing", "seek", "feel", "admire"};
        for (HornCall c : HornCall.values()) assertSame(c, HornCall.forGoatHorn(names[c.goatVariant] + "_goat_horn"));
    }

    @Test void soundVolumeReachesTheStatedRange() {
        assertEquals(8.0f, HornKind.OFFICER.volume(), 1e-6);   // 128 blocks / 16
        assertEquals(6.0f, HornKind.WHISTLE.volume(), 1e-6);
    }
}
