package td.enemy;

import td.enemy.MobMoments.Moment;

/**
 * Fires each time {@code moment} comes to its caster.
 *
 * @param told          when that is, as the player reads it
 * @param evenWhileHeld whether it fires while its caster is stopped or silenced too
 */
public record MomentTrigger(Moment moment, String told, boolean evenWhileHeld) implements AbilityTrigger {

    /** Each time it dodges a hit. */
    public static MomentTrigger dodges() {
        return new MomentTrigger(Moment.DODGE, "each time it dodges", false);
    }

    /** Each time it survives a critical hit. */
    public static MomentTrigger survivesCrit() {
        return new MomentTrigger(Moment.CRITICAL_HIT, "each time it survives a crit", false);
    }

    /** Half way along each piece of its course, or as it is back on the board past that. */
    public static MomentTrigger halfWay() {
        return new MomentTrigger(Moment.HALF_WAY, "each time it is half way along a stretch", true);
    }

    /** As it is back on the board, from a crossing or from wherever else it was away. */
    public static MomentTrigger comesBack() {
        return new MomentTrigger(Moment.CAME_BACK, "each time it is back on the board", true);
    }

    /** As it opens where it stops, on its next tick. */
    public static MomentTrigger opensAtStop() {
        return new MomentTrigger(Moment.STOP_OPENED, "each time it stands open", true);
    }

    /** As it comes, emptied, to where it gives way. */
    public static MomentTrigger givesWay() {
        return new MomentTrigger(Moment.GIVES_WAY, "once emptied, at the next crossing it comes to", true);
    }

    @Override
    public Occasion occasion() {
        return Occasion.EVENT;
    }
}
