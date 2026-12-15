package io.github.connerkward.recruitswarhorns;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registry ids these horns had in civ-layer (namespace {@code civlayer}), registered as aliases so worlds saved with
 * the old ids load with the new ones. Plain strings only, so it can be unit tested. Sounds are not aliased: they were
 * never saved anywhere.
 */
public final class LegacyIds {
    private LegacyIds() {}

    public static final String OLD_NAMESPACE = "civlayer";

    /** Old path -> new path for items. */
    public static Map<String, String> items() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("officer_horn", "officer_horn");
        m.put("boatswain_whistle", "boatswain_whistle");
        return m;
    }

    /** Old path -> new path for data component types (the stored call on a horn stack). */
    public static Map<String, String> components() {
        return Map.of("horn_call", "horn_call");
    }
}
