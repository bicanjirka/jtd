package td.enemy;

import td.enemy.MobMoments.Moment;
import td.path.ArcLengthPath;
import td.stat.EnemyStat;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;

/**
 * The shadow a mob chases on each lap after its first: it sets off some way ahead as the lap begins and runs at the mob's
 * own base speed, whatever holds the mob, to the lap's end, unless it is caught before. It is no mob: nothing reaches it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class RunShadow {

    private final Optional<ShadowCaughtTrigger> rule;

    private int lap;
    private boolean runs;
    /** How far into the lap it is, as of the tick before, and where it set off, in pixels. */
    private double stands;
    private double stood;
    private double from;
    private float left;

    private RunShadow(Optional<ShadowCaughtTrigger> rule) {
        this.rule = rule;
    }

    /** The one a mob of {@code abilities} chases, if one of them answers its catch. */
    static RunShadow of(List<Ability> abilities) {
        return new RunShadow(abilities.stream().map(Ability::trigger).filter(ShadowCaughtTrigger.class::isInstance)
                .map(ShadowCaughtTrigger.class::cast).findFirst());
    }

    /** Once per live tick of {@code mob}, before its abilities. */
    void follow(DefinedEnemyMob mob, int gameTime) {
        if (this.rule.isEmpty() || mob.isDead()) {
            return;
        }
        MobAppearance seen = mob.appearance();
        if (seen.piece() != this.lap) {
            this.lap = seen.piece();
            this.runs = true;
            this.from = this.rule.get().aheadCells() * mob.cellSize();
            this.stands = this.from;
            this.stood = this.from;
        } else if (this.runs) {
            this.stood = this.stands;
            this.stands += mob.stats().base().value(EnemyStat.MOVE_SPEED);
            this.settle(mob, seen.course().map(course -> lapOf(course, this.lap)).orElse(0.0), gameTime);
        }
    }

    private void settle(DefinedEnemyMob mob, double lapLength, int gameTime) {
        if (this.stands >= lapLength) {
            this.runs = false;
            mob.moments().record(Moment.SHADOW_LOST, gameTime);
        } else if (mob.appearance().walkedInPiece() >= this.stands) {
            this.runs = false;
            this.left = (float) this.leftOf(lapLength);
            mob.moments().record(Moment.SHADOW_CAUGHT, gameTime);
        }
    }

    private static double lapOf(ArcLengthPath course, int lap) {
        return course.pieceEnd(lap) - course.pieceStart(lap);
    }

    /** Whether it is on the lane now. */
    public boolean isRunning() {
        return this.runs;
    }

    /** How far into the lap it is, or was last, {@code alpha} of the way from the tick before to this one. */
    public double runIn(double alpha) {
        return this.stood + (this.stands - this.stood) * alpha;
    }

    /** The share of its way it still has to run on a lap {@code lapLength} pixels long. */
    public double leftOf(double lapLength) {
        return Math.clamp((lapLength - this.stands) / (lapLength - this.from), 0.0, 1.0);
    }

    /** The share of its way it still had to run as it was last caught. */
    float leftWhenCaught() {
        return this.left;
    }
}
