package td.enemy;

import td.enemy.MobMoments.Moment;
import td.path.ArcLengthPath;
import td.stat.EnemyStat;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.Optional;

/**
 * The shadow a mob chases on each lap after its first: it sets off some way ahead as the lap begins and runs at the mob's
 * own base speed, whatever holds the mob, to the lap's end, unless it is caught before. It is no mob: nothing reaches it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class RunShadow implements MobMechanic {

    /** How many cells behind it the mob is close on its heels, which the board shows and which is heard. */
    public static final double NEAR_CELLS = 3;

    private final float aheadCells;

    private int lap;
    private Optional<Run> run = Optional.empty();
    private float left;

    RunShadow(float aheadCells) {
        this.aheadCells = aheadCells;
    }

    /**
     * A shadow on its way through a lap, in pixels into it.
     *
     * @param from   where it set off
     * @param stood  where it was as of the tick before
     * @param stands where it is
     */
    public record Run(double from, double stood, double stands) {

        private Run on(double distance) {
            return new Run(this.from, this.stands, this.stands + distance);
        }

        /** How far into the lap it is, {@code alpha} of the way from the tick before to this one. */
        public double runIn(double alpha) {
            return this.stood + (this.stands - this.stood) * alpha;
        }

        /** The share of its way it still has to run on a lap {@code lapLength} pixels long. */
        public double leftOf(double lapLength) {
            return Math.clamp((lapLength - this.stands) / (lapLength - this.from), 0.0, 1.0);
        }
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        int piece = mob.motion().piece();
        if (piece != this.lap) {
            this.lap = piece;
            double from = this.aheadCells * mob.cellSize();
            this.run = Optional.of(new Run(from, from, from));
        } else {
            this.run = this.run.map(running -> running.on(mob.stats().base().value(EnemyStat.MOVE_SPEED)))
                    .filter(running -> !this.ends(running, mob, gameTime));
        }
    }

    private boolean ends(Run running, DefinedEnemyMob mob, int gameTime) {
        double lapLength = mob.motion().course().map(course -> lapOf(course, this.lap)).orElse(0.0);
        if (running.stands() >= lapLength) {
            mob.moments().record(Moment.SHADOW_LOST, gameTime);
            return true;
        }
        if (mob.motion().walkedInPiece() >= running.stands()) {
            this.left = (float) running.leftOf(lapLength);
            mob.moments().record(Moment.SHADOW_CAUGHT, gameTime);
            return true;
        }
        return false;
    }

    private static double lapOf(ArcLengthPath course, int lap) {
        return course.pieceEnd(lap) - course.pieceStart(lap);
    }

    /** The one on the lane now, if any is. */
    public Optional<Run> run() {
        return this.run;
    }

    /** The share of its way the last one caught still had to run. */
    float leftWhenCaught() {
        return this.left;
    }
}
