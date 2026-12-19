package td.effect;

import td.util.ThreadConfined;

import java.util.Arrays;

/**
 * The holds on one enemy's shared counts: what a pool, a field or an aura gave since the last tick, one hold a kind, and
 * how far each has come toward the next stack it builds.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class CountHolds {

    /** Per kind, the hold given since the last tick: the ticks a stack takes, 0 for none. */
    private final int[] pace = new int[EffectKind.values().length];
    /** Per kind, the stacks that hold builds to. */
    private final int[] level = new int[EffectKind.values().length];
    /** Per kind, the fade step that hold leaves the count with. */
    private final int[] fade = new int[EffectKind.values().length];
    /** Per kind, whether a hold was on as the last tick built, so the count loses nothing. */
    private final boolean[] heldNow = new boolean[EffectKind.values().length];
    private final float[] progress = new float[EffectKind.values().length];
    private boolean given;
    private boolean givenBefore;

    /** Joins a hold of {@code kind} to what was given it this tick, as {@link ActiveEffects#hold} says. */
    void give(EffectKind kind, int ticksPerStack, int upTo, int fadeTicks) {
        int slot = kind.ordinal();
        int ticks = Math.max(1, ticksPerStack);
        this.pace[slot] = this.pace[slot] == 0 ? ticks : Math.min(this.pace[slot], ticks);
        this.level[slot] = Math.max(this.level[slot], Math.min(kind.maxStacks(), upTo));
        this.fade[slot] = Math.max(this.fade[slot], Math.max(1, fadeTicks));
        this.given = true;
    }

    /** Whether nothing is held now, nor was on the last tick. */
    boolean isIdle() {
        return !this.given && !this.givenBefore;
    }

    /** Whether something holds {@code kind}, as of the last tick built. */
    boolean holds(EffectKind kind) {
        return this.heldNow[kind.ordinal()];
    }

    /** The stacks the hold of {@code kind} builds to. */
    int levelOf(EffectKind kind) {
        return this.level[kind.ordinal()];
    }

    int fadeTicksOf(EffectKind kind) {
        return this.fade[kind.ordinal()];
    }

    /** A tick of {@code kind}'s hold: the stacks that arrive at its pace. With no hold, its progress is lost. */
    int built(EffectKind kind) {
        int slot = kind.ordinal();
        this.heldNow[slot] = this.pace[slot] > 0;
        if (this.pace[slot] == 0) {
            this.progress[slot] = 0f;
            return 0;
        }
        float gathered = this.progress[slot] + 1f / this.pace[slot];
        // A pace's steps summed in floats can fall a rounding error short of the whole stack they make.
        int arrived = (int) (gathered + 1e-4f);
        this.progress[slot] = gathered - arrived;
        return arrived;
    }

    /** Once every hold is built: whether there was any is kept for one more tick, on which what ended is let go. */
    void remember() {
        this.givenBefore = this.given;
    }

    /** Ends the tick's holds: each has to be given again for the next. */
    void clear() {
        if (this.given) {
            Arrays.fill(this.pace, 0);
            Arrays.fill(this.level, 0);
            Arrays.fill(this.fade, 0);
            this.given = false;
        }
    }
}
