package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.PhaseTurn;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.EnemyLook;

import java.util.List;
import java.util.OptionalInt;

/**
 * How far a boss is into its fight in one frame, as whatever describes a piece of the boss reads it.
 *
 * @param gameTime the tick the frame is in
 * @param into     how far into that tick it is, 0 to 1
 */
record BossFight(DefinedEnemyMob mob, EnemyLook look, int gameTime, float into) {

    /** What a turn sheds: how far it flies, in cells, and when it lands and when it crumbles, as shares of the turn left. */
    private static final float SHED_CELLS = 3.2f;
    private static final float SHED_LANDS = 0.6f;
    private static final float SHED_LIES = 0.75f;
    private static final int BREAK_TICKS = MomentLength.LONG.ticks();

    /** Whether its last phase runs. */
    boolean isLast() {
        return this.mob.appearance().phase().marksAhead().isEmpty();
    }

    /** How far through the turn that broke it into the phase it shows it is; 1 for one that is not. */
    float turned() {
        return gathered(this.mob) < 1f ? 1f : this.broken();
    }

    /** How far through drawing itself together for its next phase a boss is, 0 to 1; 1 for one that is not. */
    static float gathered(DefinedEnemyMob mob) {
        return Math.min(1f, mob.appearance().phase().turnShare() / PhaseTurn.BREAK_SHARE);
    }

    /** How long ago it broke into its phase, as a share of what of the turn is left then; 1 once the turn is over. */
    float broken() {
        return Math.max(0f, (this.mob.appearance().phase().turnShare() - PhaseTurn.BREAK_SHARE) / (1f - PhaseTurn.BREAK_SHARE));
    }

    /** What flies off it round ({@code x, footY}) as it breaks into a phase, lying there until the turn is over. */
    List<BossDraw> shed(float x, float footY) {
        float broken = this.broken();
        return gathered(this.mob) < 1f || broken >= 1f ? List.of() : List.of(new BossDebrisDraw(this.look, x, footY,
                SHED_CELLS * this.mob.cellSize(), Math.min(1f, broken / SHED_LANDS), 1f - (float) Easing.inOut(SHED_LIES, 1, broken)));
    }

    /** How long ago a hit broke its shield, as a share of how long that shows; none if it is below 0. */
    float shieldBroken() {
        return this.since(Moment.SHIELD_BROKEN, BREAK_TICKS) / BREAK_TICKS;
    }

    /** How far through a fall {@code ticks} long it is, 0 to 1; a negative number once that is over. */
    float fallen(int ticks) {
        return this.since(Moment.DEATH, ticks - 1) / ticks;
    }

    /** The ticks since {@code moment}, or a negative number if it was not within {@code ticks}. */
    float since(Moment moment, int ticks) {
        OptionalInt since = this.mob.moments().ticksSince(moment, this.gameTime);
        return EnemyMomentFrameBuilder.within(since, ticks) ? since.getAsInt() + this.into : -1f;
    }
}
