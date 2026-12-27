package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobAppearance;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPhase;
import td.enemy.MobWounds;
import td.enemy.PhaseTurn;
import td.path.ArcLengthPath;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.EnemyLook;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * How far a boss is into its fight in one frame, as whatever describes a piece of the boss reads it.
 *
 * @param gameTime the tick the frame is in
 * @param into     how far into that tick it is, 0 to 1
 * @param lanes    where every lane of its level runs now, its own among them, but those too short to have a course
 */
record BossFight(DefinedEnemyMob mob, EnemyLook look, int gameTime, float into, List<ArcLengthPath> lanes) {

    /** As the window of a question of what happened: however long ago. */
    static final int ANY_TIME = Integer.MAX_VALUE;
    /** What a turn sheds: how far it flies, in cells, and when it lands and when it crumbles, as shares of the turn left. */
    private static final float SHED_CELLS = 3.2f;
    private static final float SHED_LANDS = 0.6f;
    private static final float SHED_LIES = 0.75f;
    private static final int BREAK_TICKS = MomentLength.LONG.ticks();
    /** How long a phase that begins in play takes to break out. */
    private static final int IN_PLAY_TICKS = MomentLength.SLOW.ticks();
    /** A burst's shards land in this share of it, and lie till its end. */
    private static final float BURST_LANDS = 0.4f;
    /** Its light turns into the new phase's over this share of its breaking out, just after the break is seen. */
    private static final float LIGHT_TURNS_FROM = 0.04f;
    private static final float LIGHT_TURNS_TO = 0.35f;

    /** Whether its last phase runs. */
    boolean isLast() {
        return this.mob.appearance().phase().isLast();
    }

    /** How far through its fight's phases it is, 0 in the first to 1 in the last. */
    float stage() {
        MobPhase phase = this.mob.appearance().phase();
        return phase.count() < 2 ? 1f : Math.min(1f, (float) phase.shown() / (phase.count() - 1));
    }

    /** How far through its fight's phases the phase before this one was; this one's for its first. */
    float stageBefore() {
        MobPhase phase = this.mob.appearance().phase();
        return phase.count() < 2 ? 1f : Math.max(0f, (float) (phase.shown() - 1) / (phase.count() - 1));
    }

    /** How far its light has turned from the phase before's into this one's, 0 to 1: it turns as the boss breaks out. */
    float lightChanged() {
        if (this.mob.appearance().phase().shown() == 0 || gathered(this.mob) < 1f) {
            return 1f;
        }
        return (float) Easing.inOut(LIGHT_TURNS_FROM, LIGHT_TURNS_TO, this.broken());
    }

    /** Whether the hit that broke its shield last broke it into its phase too, whose turn says so. */
    boolean turnsAtBrokenShield() {
        MobPhase phase = this.mob.appearance().phase();
        float broken = this.since(Moment.SHIELD_BROKEN, BREAK_TICKS);
        return phase.shown() + (gathered(this.mob) < 1f ? 1 : 0) > 0 && broken >= 0f
                && Math.abs(broken - this.since(Moment.PHASE_BEGAN, BREAK_TICKS + 1)) <= 1f;
    }

    /** How far through the turn that broke it into the phase it shows it is; 1 for one that is not. */
    float turned() {
        return gathered(this.mob) < 1f ? 1f : this.broken();
    }

    /** How dark its phase makes the board, 0 to 1, coming on from the phase before as it breaks into this one. */
    float night() {
        MobPhase phase = this.mob.appearance().phase();
        float before = phase.moodBefore().darkness().share();
        return before + (phase.mood().darkness().share() - before) * (float) Easing.inOut(this.turned());
    }

    /** How far through drawing itself together for its next phase a boss is, 0 to 1; 1 for one that is not. */
    static float gathered(DefinedEnemyMob mob) {
        return Math.min(1f, SplitBodies.turnShare(mob) / PhaseTurn.BREAK_SHARE);
    }

    /** How long ago it broke into its phase, as a share of what of the turn is left then; 1 once the turn is over. */
    float broken() {
        if (!this.mob.isDead() && this.mob.appearance().phase().brokeInPlay()) {
            float since = this.since(Moment.PHASE_BEGAN, IN_PLAY_TICKS);
            return since < 0f ? 1f : Math.min(1f, since / IN_PLAY_TICKS);
        }
        return Math.max(0f, (SplitBodies.turnShare(this.mob) - PhaseTurn.BREAK_SHARE) / (1f - PhaseTurn.BREAK_SHARE));
    }

    /** Where it stood as it broke into its phase, if it goes on from there meanwhile; ({@code x, footY}) if not. */
    Vec2 brokeAt(float x, float footY) {
        float since = this.mob.isDead() || !this.mob.appearance().phase().brokeInPlay() ? -1f
                : this.since(Moment.PHASE_BEGAN, IN_PLAY_TICKS);
        if (since < 0f) {
            return new Vec2(x, footY);
        }
        MobAppearance seen = this.mob.appearance();
        return seen.stoodBack(seen.walked(1.0) - seen.walkedBefore((int) since));
    }

    /** What flies off it round ({@code x, footY}) as it breaks into a phase, lying there until the turn is over. */
    List<BossDraw> shed(float x, float footY) {
        BossDebrisDraw pieces = this.pieces(x, footY);
        return pieces == null ? List.of() : List.of(pieces);
    }

    /** What {@link #shed} lists, or null outside a turn. */
    BossDebrisDraw pieces(float x, float footY) {
        float broken = this.broken();
        Vec2 at = this.brokeAt(x, footY);
        return gathered(this.mob) < 1f || broken >= 1f ? null : new BossDebrisDraw(this.look, (float) at.x(), (float) at.y(),
                SHED_CELLS * this.mob.cellSize(), Math.min(1f, broken / SHED_LANDS), 1f - (float) Easing.inOut(SHED_LIES, 1, broken), 0f);
    }

    /**
     * Shards of {@code look} bursting {@code cells} wide round ({@code x, y}), {@code share} of the way through the burst;
     * null outside it.
     */
    BossDebrisDraw burst(EnemyLook look, double x, double y, float cells, float share) {
        if (share < 0f || share >= 1f) {
            return null;
        }
        return new BossDebrisDraw(look, (float) x, (float) y, cells * this.mob.cellSize(), Math.min(1f, share / BURST_LANDS),
                1f - share * share, 0f);
    }

    /** How long ago a hit broke its shield, as a share of how long that shows; none if it is below 0. */
    float shieldBroken() {
        return this.since(Moment.SHIELD_BROKEN, BREAK_TICKS) / BREAK_TICKS;
    }

    /** How far through a fall {@code ticks} long it is, 0 to 1; a negative number once that is over. */
    float fallen(int ticks) {
        return this.since(Moment.DEATH, ticks - 1) / ticks;
    }

    /** How bright {@code moment} still flashes, 1 as it happens to 0 once it is {@code ticks} ago. */
    float flash(Moment moment, int ticks) {
        float since = this.since(moment, ticks);
        return since < 0f ? 0f : Math.max(0f, 1f - since / ticks);
    }

    /** The ticks since {@code moment}, or a negative number if it was not within {@code ticks}. */
    float since(Moment moment, int ticks) {
        return this.since(this.mob, moment, ticks);
    }

    /** The same for {@code other}, one of those round the boss, at this frame's time. */
    float since(DefinedEnemyMob other, Moment moment, int ticks) {
        OptionalInt since = other.moments().ticksSince(moment, this.gameTime);
        return EnemyMomentFrameBuilder.within(since, ticks) ? since.getAsInt() + this.into : -1f;
    }

    /** How many tenths of its health {@code mob} has ever lost, for a body that wears the marks. */
    static int tenthsLost(DefinedEnemyMob mob) {
        Optional<MobWounds> wounds = mob.appearance().mechanic(MobWounds.class);
        return wounds.isPresent() ? wounds.get().tenthsLost() : 0;
    }
}
