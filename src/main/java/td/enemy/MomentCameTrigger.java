package td.enemy;

import td.enemy.MobMoments.Moment;

/**
 * Fires once, as {@code moment} first comes to its caster, though it is held; where its ability waits out holds, once
 * the caster is free after that. Unlike a {@link MomentTrigger}, a moment missed in a hold is not lost.
 *
 * @param told when that is, as the player reads it
 */
public record MomentCameTrigger(Moment moment, String told) implements AbilityTrigger {

    /** As it comes to the place a rule of its fight has it stand. */
    public static MomentCameTrigger stands() {
        return new MomentCameTrigger(Moment.STOOD, "as it comes to its stand");
    }

    @Override
    public Occasion occasion() {
        return Occasion.ONE_EVENT;
    }

    @Override
    public boolean evenWhileHeld() {
        return true;
    }
}
