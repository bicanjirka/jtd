package td.ui.tower;

import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

/**
 * How a Mortar's pump stands in one frame: how deep it squats ({@code squat}, 1 on the tick a shell leaves, below 0 as
 * it stands past its height before it settles) and how far its rod is pushed down as it cocks ({@code cocked}, 0 just
 * fired, 1 cocked and ready). Its body is kept in a few steps of both; its barrel slides with the squat.
 *
 * <p>A Mortar's pose carries the squat of its last shot as its recoil and its reload as its reload; a Nuke loaded braces
 * it low once its shell is in.
 */
record MortarPump(float squat, float cocked) {

    /** The share of a reload at which the shell of a single load drops into the barrel, and the rod is down. */
    static final float LOADED_AT = 0.75f;
    /** Each shell of a volley takes this share of the reload, and is lifted this far into it; a single load takes two. */
    static final double VOLLEY_SHARE = 0.25;
    static final double VOLLEY_LIFT = VOLLEY_SHARE / 2;
    /** A shot's squat holds for this many ticks, then it stands, all within this many. */
    static final int HOLD_TICKS = 1;
    static final int SQUAT_TICKS = 6;
    /** How low a Nuke loaded braces it, as a share of a shot's squat. */
    private static final float BRACE = 0.5f;
    /** The body is kept at this many steps of squat past standing, and its rod at this many past the top. */
    static final int SQUAT_STEPS = 2;
    static final int ROD_STEPS = 3;
    /** How many bodies that makes. */
    static final int STEPS = (SQUAT_STEPS + 1) * (ROD_STEPS + 1);
    /** How many half turns the rising squat makes: past its height a little, then back. */
    private static final double OVERSHOOT_TURNS = 1.5;

    /** The pump {@code pose} shows: its shot's squat, or a loaded Nuke's brace, and its rod as far as the reload has come. */
    static MortarPump of(TowerPose pose) {
        boolean braced = pose.has(TowerCue.NUKE_LOADED) && pose.reload() >= LOADED_AT;
        return new MortarPump(braced ? Math.max(pose.recoil(), BRACE) : pose.recoil(),
                Math.min(1f, pose.reload() / LOADED_AT));
    }

    /**
     * How deep a Mortar squats {@code ticks} after a shell left: all the way down on the shot's tick, held a moment, then
     * up past its height and back, with one small overshoot.
     */
    static float squatAfter(double ticks) {
        if (ticks < 0 || ticks >= SQUAT_TICKS) {
            return 0f;
        }
        if (ticks < HOLD_TICKS) {
            return 1f;
        }
        double u = (ticks - HOLD_TICKS) / (SQUAT_TICKS - HOLD_TICKS);
        return (float) ((1 - u) * (1 - u) * Math.cos(OVERSHOOT_TURNS * Math.PI * u));
    }

    /** Which of the kept bodies shows it: its squat step and its rod step in one number. */
    int step() {
        int down = Math.round(Math.clamp(this.squat, 0f, 1f) * SQUAT_STEPS);
        int rod = Math.round(Math.clamp(this.cocked, 0f, 1f) * ROD_STEPS);
        return down * (ROD_STEPS + 1) + rod;
    }

    /** The squat a body kept at {@code step} shows. */
    static double squatOf(int step) {
        return step % STEPS / (ROD_STEPS + 1) / (double) SQUAT_STEPS;
    }

    /** How far down the rod of a body kept at {@code step} is. */
    static double cockedOf(int step) {
        return step % (ROD_STEPS + 1) / (double) ROD_STEPS;
    }
}
