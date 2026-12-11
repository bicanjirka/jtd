package td.enemy;

import td.util.ThreadConfined;

import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * The stretches one mob haunts ({@link HauntedWay}), and what became of each: one it crossed all but unhurt
 * ({@link MistAction}) stays misty until others rise out of the mist. Empty for a mob that haunts none.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobHaunt {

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

    private MobHaunt(List<HauntedStretch> stretches, float enough) {
        this.stretches = stretches;
        this.enough = enough;
        this.marks = new Mark[stretches.size()];
        Arrays.fill(this.marks, Mark.AHEAD);
        this.markedAt = new int[stretches.size()];
    }

    /** What a mob of {@code abilities} that walks {@code stretches} haunts: nothing, if it leaves no mist. */
    static MobHaunt of(List<HauntedStretch> stretches, List<Ability> abilities) {
        return abilities.stream().map(Ability::action).filter(MistAction.class::isInstance).map(MistAction.class::cast)
                .findFirst().map(mist -> new MobHaunt(stretches, mist.enough()))
                .orElseGet(() -> new MobHaunt(List.of(), 0f));
    }

    /** In the order it walks them. */
    public List<HauntedStretch> stretches() {
        return this.stretches;
    }

    /** What became of the stretch it walks as number {@code number}, the first being 0. */
    public Mark mark(int number) {
        return this.marks[number];
    }

    /** The tick that became of it; 0 while it is ahead. */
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

    /** Once per live tick of {@code mob}. */
    void watch(DefinedEnemyMob mob, int gameTime) {
        if (!this.stretches.isEmpty() && this.coveredAt.isEmpty() && this.takenHere(mob) >= this.needed(mob)) {
            this.coveredAt = OptionalInt.of(gameTime);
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
    boolean leave(DefinedEnemyMob mob, int gameTime) {
        int left = mob.appearance().piece() - 1;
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
