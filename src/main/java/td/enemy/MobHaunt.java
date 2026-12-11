package td.enemy;

import td.enemy.MobMoments.Moment;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;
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

    private final List<HauntedStretch> stretches;
    /** The share of its full health it must lose on a stretch, or leave it misty. */
    private final float enough;
    private final Mark[] marks;
    private final int[] markedAt;

    private long takenBefore;
    /** The tick it had been hurt enough on the stretch it is on. */
    private OptionalInt coveredAt = OptionalInt.empty();

    MobHaunt(List<HauntedStretch> stretches, float enough) {
        this.stretches = stretches;
        this.enough = enough;
        this.marks = new Mark[stretches.size()];
        Arrays.fill(this.marks, Mark.AHEAD);
        this.markedAt = new int[stretches.size()];
    }

    /** In the order it walks them. */
    public List<HauntedStretch> stretches() {
        return this.stretches;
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
