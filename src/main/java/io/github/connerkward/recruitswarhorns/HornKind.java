package io.github.connerkward.recruitswarhorns;

/** The two horn items. Sound pitch differs (the whistle is the same vanilla note, higher). */
public enum HornKind {
    OFFICER(128, 80, 1.0f),
    WHISTLE(96, 60, 1.5f);

    /** Blocks the sound is heard (volume = range / 16, as vanilla goat horns use volume 16 for 256 blocks). */
    public final int soundRange;
    public final int cooldownTicks;
    public final float pitch;

    HornKind(int soundRange, int cooldownTicks, float pitch) {
        this.soundRange = soundRange;
        this.cooldownTicks = cooldownTicks;
        this.pitch = pitch;
    }

    public float volume() { return soundRange / 16.0f; }

    public static final int CHANNEL_TICKS = 40;
    public static final int CANCEL_COOLDOWN = 20;
}
