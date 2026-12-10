package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.PhaseTurn;
import td.ui.paint.MomentLength;
import td.ui.render.EnemyLook;

import java.util.OptionalInt;

/**
 * How far a boss is into its fight in one frame, as whatever describes a piece of the boss reads it.
 *
 * @param gameTime the tick the frame is in
 * @param into     how far into that tick it is, 0 to 1
 */
record BossFight(DefinedEnemyMob mob, EnemyLook look, int gameTime, float into) {

    private static final int BREAK_TICKS = MomentLength.LONG.ticks();

    /** Whether its last phase runs. */
    boolean isLast() {
        return this.mob.appearance().phase().marksAhead().isEmpty();
    }

    /** How far through drawing itself together for its next phase a boss is, 0 to 1; 1 for one that is not. */
    static float gathered(DefinedEnemyMob mob) {
        return Math.min(1f, mob.appearance().phase().turnShare() / PhaseTurn.BREAK_SHARE);
    }

    /** How long ago it broke into its phase, as a share of what of the turn is left then; 1 once the turn is over. */
    float broken() {
        return Math.max(0f, (this.mob.appearance().phase().turnShare() - PhaseTurn.BREAK_SHARE) / (1f - PhaseTurn.BREAK_SHARE));
    }

    /** How long ago a hit broke its shield, as a share of how long that shows; none if it is below 0. */
    float shieldBroken() {
        return this.since(Moment.SHIELD_BROKEN, BREAK_TICKS) / BREAK_TICKS;
    }

    /** The ticks since {@code moment}, or a negative number if it was not within {@code ticks}. */
    float since(Moment moment, int ticks) {
        OptionalInt since = this.mob.moments().ticksSince(moment, this.gameTime);
        return EnemyMomentFrameBuilder.within(since, ticks) ? since.getAsInt() + this.into : -1f;
    }
}
