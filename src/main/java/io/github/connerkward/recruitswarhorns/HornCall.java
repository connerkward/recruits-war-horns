package io.github.connerkward.recruitswarhorns;

import java.util.Locale;

/** The five officer's calls. Ordinal order is the sneak-cycle order and the stored value. */
public enum HornCall {
    VOLLEY(4), LINE(3), RALLY(1), HOLD(0), CHARGE(2);

    /** Index into SoundEvents.GOAT_HORN_SOUND_VARIANTS (0 ponder, 1 sing, 2 seek, 3 feel, 4 admire): the vanilla sound this call uses. */
    public final int goatVariant;

    HornCall(int goatVariant) { this.goatVariant = goatVariant; }

    public HornCall next() { return values()[(ordinal() + 1) % values().length]; }

    public static HornCall byIndex(int i) { return values()[Math.floorMod(i, values().length)]; }

    public String key() { return name().toLowerCase(Locale.ROOT); }

    /** Vanilla goat horn instrument path to call; null = plain goat horn (call, yearn, dream). Same mapping as {@link #goatVariant}. */
    public static HornCall forGoatHorn(String instrumentPath) {
        return switch (instrumentPath) {
            case "ponder_goat_horn" -> HOLD;
            case "sing_goat_horn" -> RALLY;
            case "seek_goat_horn" -> CHARGE;
            case "feel_goat_horn" -> LINE;
            case "admire_goat_horn" -> VOLLEY;
            default -> null;
        };
    }
}
