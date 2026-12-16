package td.effect;

import java.util.Optional;

/**
 * What a Backlash makes of one restore that would heal or shield its carrier: a strike for as much of it as the hex's
 * pool still turns, that much spent, and the rest of the restore left to land once the pool is gone.
 *
 * @param struck the units it strikes for
 * @param after  the Backlash once that is spent; empty when nothing is left of its pool, which ends it
 */
public record BacklashTurn(int struck, Optional<Effect> after) {

    /** What {@code backlash} makes of a restore of {@code units}. */
    public static BacklashTurn of(Effect backlash, int units) {
        float pool = left(backlash);
        int struck = Math.clamp((long) pool, 0, Math.max(0, units));
        float left = pool - struck;
        return new BacklashTurn(struck, left >= 1f
                ? Optional.of(backlash.withDynamics(new EffectDynamics.TurnPool(left))) : Optional.empty());
    }

    /** What {@code backlash} still turns, in damage units; none for any other effect. */
    public static float left(Effect backlash) {
        return switch (backlash.dynamics()) {
            case EffectDynamics.TurnPool pool -> pool.left();
            case EffectDynamics.OneClock _, EffectDynamics.Shares _ -> 0f;
        };
    }

    /** {@code shield} with {@code share} of what each of its sources holds taken off, as a Backlash spent on it leaves it. */
    public static Effect thinned(Effect shield, float share) {
        return shield.withDynamics(shield.shieldPool().weakened(share));
    }
}
