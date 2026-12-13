package td.enemy;

import java.util.List;
import java.util.Optional;

/**
 * Turns time back {@code windowTicks} for every enemy its {@code target} takes, its caster too: each goes back to the
 * health it had then and, but for the caster, to where it stood, and what was killed since stands again, unpaid. No
 * other Boss is turned back, but one a {@link StandRule} stands. Health comes back as a rewind's does, a heal; steps
 * come back whatever holds the enemy.
 *
 * @param still what the game stands still for as it turns, if it does
 */
public record TurnBackTimeAction(int windowTicks, BoardTarget target, Optional<PhaseTurn.Occasion> still)
        implements RestoringAction {

    public TurnBackTimeAction {
        if (windowTicks < 1 || windowTicks > RewindAction.LONGEST_TICKS) {
            throw new IllegalArgumentException("Time goes back between 1 and " + RewindAction.LONGEST_TICKS
                    + " ticks, was " + windowTicks);
        }
    }

    /** {@code windowTicks} back, in play unless {@link #stillFor} says otherwise; in a Beacon's daylight only its caster. */
    public static TurnBackTimeAction regular(int windowTicks) {
        return new TurnBackTimeAction(windowTicks, BoardTarget.unlessInDaylight(), Optional.empty());
    }

    /** {@code windowTicks} back, daylight or not, the game standing still for {@code occasion} as it turns. */
    public static TurnBackTimeAction ofTheHour(int windowTicks, PhaseTurn.Occasion occasion) {
        return new TurnBackTimeAction(windowTicks, BoardTarget.always(), Optional.of(occasion));
    }

    /** This turn, the game standing still for {@code occasion} as it turns. */
    public TurnBackTimeAction stillFor(PhaseTurn.Occasion occasion) {
        return new TurnBackTimeAction(this.windowTicks, this.target, Optional.of(occasion));
    }

    /** Every enemy but {@code caster} this takes back if {@code caster} casts it now. */
    public List<DefinedEnemyMob> othersTakenBack(DefinedEnemyMob caster) {
        return MobRestores.othersTakenBack(this, caster, caster.life().roster());
    }

    /** It restores, so a hex that turns restoring against its target picks it. */
    @Override
    public boolean appliesEffects() {
        return true;
    }
}
