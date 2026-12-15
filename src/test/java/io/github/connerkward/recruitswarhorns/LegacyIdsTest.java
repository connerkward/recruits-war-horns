package io.github.connerkward.recruitswarhorns;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LegacyIdsTest {
    /** Every id the horns had under civlayer: items officer_horn, boatswain_whistle and component horn_call. */
    @Test void aliasesCoverEveryMovedId() {
        assertEquals(Set.of("officer_horn", "boatswain_whistle"), LegacyIds.items().keySet());
        assertEquals(Set.of("horn_call"), LegacyIds.components().keySet());
        assertEquals("officer_horn", LegacyIds.items().get("officer_horn"));
        assertEquals("boatswain_whistle", LegacyIds.items().get("boatswain_whistle"));
        assertEquals("civlayer", LegacyIds.OLD_NAMESPACE);
    }
}
