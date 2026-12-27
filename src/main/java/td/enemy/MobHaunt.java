package td.enemy;

import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * The stretches one mob haunts ({@link HauntedWay}), and what became of each: one it crossed all but unhurt
 * heals it and stays misty until others rise out of the mist.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobHaunt implements MobMechanic {

    /** What became of one stretch. */
    public enum Mark {
        /** It has yet to be crossed, or is being crossed. */
        AHEAD,
        /** It was hurt there. */
        CLEAR,
        MISTY,
        /** Its mist rose as others. */
        RISEN
    }

    /**
     * Where a stretch begins or ends.
     *
     * @param across the way across the lane there, one long
     */
    public record Edge(Vec2 at, Vec2 across) {

        private static Edge of(HauntedStretch stretch, double along) {
            Vec2 from = stretch.at(Math.max(0, along - 1));
            Vec2 to = stretch.at(Math.min(stretch.length(), along + 1));
            double far = Math.max(1e-6, Math.hypot(to.x() - from.x(), to.y() - from.y()));
            return new Edge(stretch.at(along), new Vec2(-(to.y() - from.y()) / far, (to.x() - from.x()) / far));
        }
    }

    /** A stretch's lane as points {@code step} apart. */
    private record Course(double step, List<Vec2> points) {

        static Course of(HauntedStretch stretch, double step) {
            int steps = Math.max(1, (int) Math.round(stretch.length() / step));
            List<Vec2> points = new ArrayList<>(steps + 1);
            for (int i = 0; i <= steps; i++) {
                points.add(stretch.at(stretch.length() * i / steps));
            }
            return new Course(step, List.copyOf(points));
        }
    }

    private final List<HauntedStretch> stretches;
    private final List<Edge> starts;
    private final List<Edge> ends;
    /** The share of its full health it must lose on a stretch, or leave it misty. */
    private final float enough;
    private final Mark[] marks;
    private final int[] markedAt;
    /** Each stretch's as it was last asked for: what shows it asks every frame, and it never changes. */
    private final Course[] courses;

    private long takenBefore;
    /** The tick it had been hurt enough on the stretch it is on. */
    private OptionalInt coveredAt = OptionalInt.empty();

    MobHaunt(List<HauntedStretch> stretches, float enough) {
        this.stretches = List.copyOf(stretches);
        this.starts = stretches.stream().map(stretch -> Edge.of(stretch, 0)).toList();
        this.ends = stretches.stream().map(stretch -> Edge.of(stretch, stretch.length())).toList();
        this.enough = enough;
        this.marks = new Mark[stretches.size()];
        Arrays.fill(this.marks, Mark.AHEAD);
        this.markedAt = new int[stretches.size()];
        this.courses = new Course[stretches.size()];
    }

    /** In the order it walks them. */
    public List<HauntedStretch> stretches() {
        return this.stretches;
    }

    /** Where stretch {@code number} begins. */
    public Edge start(int number) {
        return this.starts.get(number);
    }

    /** Where stretch {@code number} ends. */
    public Edge end(int number) {
        return this.ends.get(number);
    }

    /** The lane along stretch {@code number}, its two ends among its points, which lie about {@code step} apart. */
    public List<Vec2> course(int number, double step) {
        if (this.courses[number] == null || this.courses[number].step() != step) {
            this.courses[number] = Course.of(this.stretches.get(number), step);
        }
        return this.courses[number].points();
    }

    /** What became of the stretch it walks as number {@code number}, the first being 0. */
    public Mark mark(int number) {
        return this.marks[number];
    }

    /** The tick that became of it, for one that is no longer ahead. */
    public int markedAt(int number) {
        return this.markedAt[number];
    }

    /** How near {@code mob} is to having been hurt enough on the stretch it is on, 0 to 1. */
    public float covered(DefinedEnemyMob mob) {
        return Math.clamp((float) (this.takenHere(mob) / this.needed(mob)), 0f, 1f);
    }

    /** The tick {@link #covered} became whole on the stretch it is on. */
    public OptionalInt coveredAt() {
        return this.coveredAt;
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        if (this.coveredAt.isEmpty() && this.takenHere(mob) >= this.needed(mob)) {
            this.coveredAt = OptionalInt.of(gameTime);
        }
        if (mob.moments().isNow(Moment.CROSSED, gameTime) && this.leave(mob, gameTime)) {
            mob.mend(1f / this.stretches.size(), "mist");
        }
    }

    @Override
    public Optional<TraitEntry> traitEntry(DefinedEnemyMob mob) {
        int count = this.stretches.size();
        return Optional.of(TraitEntry.of(TraitTerm.RESTLESS, TermText.of("walks " + count + " stretches of the level's lanes, each once and"
                + " seldom one after the next, and gets through only at the end of its own lane, which is the last of them; one that"
                + " stays in mist heals it by " + TermNumbers.percent(1f / count) + "; now on stretch "
                + Math.min(count, mob.motion().piece() + 1))));
    }

    private long takenHere(DefinedEnemyMob mob) {
        return mob.damageTaken() - this.takenBefore;
    }

    private double needed(DefinedEnemyMob mob) {
        return (double) this.enough * mob.getMaxHealth();
    }

    /**
     * {@code mob} leaves the stretch before the one it goes on to.
     *
     * @return whether it leaves it misty
     */
    private boolean leave(DefinedEnemyMob mob, int gameTime) {
        int left = mob.motion().piece() - 1;
        if (left < 0 || left >= this.marks.length) {
            return false;
        }
        boolean misty = this.takenHere(mob) < this.needed(mob);
        this.takenBefore = mob.damageTaken();
        this.coveredAt = OptionalInt.empty();
        this.become(misty ? Mark.MISTY : Mark.CLEAR, left, gameTime);
        return misty;
    }

    /** Takes the mist off every stretch that has any: those it lay on, the first crossed first. */
    List<HauntedStretch> rise(int gameTime) {
        int[] misty = IntStream.range(0, this.marks.length).filter(i -> this.marks[i] == Mark.MISTY).toArray();
        for (int number : misty) {
            this.become(Mark.RISEN, number, gameTime);
        }
        return IntStream.of(misty).mapToObj(this.stretches::get).toList();
    }

    private void become(Mark mark, int number, int gameTime) {
        this.marks[number] = mark;
        this.markedAt[number] = gameTime;
    }
}
