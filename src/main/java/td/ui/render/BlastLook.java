package td.ui.render;

/**
 * How a shell's detonation is drawn: a Normal's small burst, a Heavy's brief fireball as its pick marks it (bare,
 * throwing shrapnel, or with a concussion's pressure wave), each payload's own burst, a nuke's mushroom cloud, the
 * cracks that glow where a shell landed until the ground there bursts again, and that burst.
 */
public enum BlastLook {
    NORMAL,
    HEAVY,
    SHRAPNEL,
    CONCUSSION,
    NAPALM,
    TAR,
    CRYO,
    NUKE,
    TREMOR,
    AFTERSHOCK;

    /** The share of a tremor's drawing at which the ground bursts; after it the tremor dies down under the burst. */
    public static final double TREMOR_BURSTS = 5 / 6.0;
}
