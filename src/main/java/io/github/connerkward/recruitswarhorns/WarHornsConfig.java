package io.github.connerkward.recruitswarhorns;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code config/tradewind_war_horns-common.toml}. */
public final class WarHornsConfig {
    private WarHornsConfig() {}

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue GOAT_HORN_CALLS;
    public static final ModConfigSpec.BooleanValue COMPASS_HINT;
    public static final ModConfigSpec.IntValue ORDER_RANGE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        GOAT_HORN_CALLS = b.comment("Vanilla goat horns issue calls too: Ponder=Hold, Sing=Rally, Seek=Charge, Feel=Line, Admire=Volley.")
                .define("goatHornCalls", true);
        COMPASS_HINT = b.comment("Other players in earshot, beyond 24 blocks, get an action-bar line with the horn's compass direction.")
                .define("compassHint", true);
        ORDER_RANGE = b.comment("Blocks an officer's call carries to your recruits (before walls take their share: 8 blocks per solid block, at most 6).")
                .defineInRange("orderRange", 64, 8, 256);
        SPEC = b.build();
    }

    /** Safe before the config loads (returns the default). */
    public static int orderRange() {
        try { return ORDER_RANGE.get(); } catch (IllegalStateException e) { return 64; }
    }
}
