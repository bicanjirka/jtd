package td.tower.sniper;

import td.util.ThreadConfined;
import td.util.TickRate;

/**
 * The Sniper's rhythm: each shot builds on the last, whichever enemy it is fired at, and a stack
 * lasts {@link #STACK_SECONDS} after the last shot before it fades, one at a time.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class AimFocus {

    public static final float STACK_SECONDS = 3f;
    public static final int STACK_TICKS = Math.round(STACK_SECONDS * TickRate.TICKS_PER_SECOND);

    private int stacks;
    private int ticksSinceShot;

    /** One tick passes: each {@link #STACK_SECONDS} without a shot takes one stack away. */
    public void advance() {
        if (this.stacks == 0) {
            return;
        }
        this.ticksSinceShot++;
        if (this.ticksSinceShot >= STACK_TICKS) {
            this.stacks--;
            this.ticksSinceShot = 0;
        }
    }

    /**
     * Locks in one shot's focus and returns the stacks it is fired under; the shot after it builds on this one by
     * {@code gain} stacks, up to {@code stackCap}.
     */
    public int lock(int stackCap, int gain) {
        int firedUnder = Math.min(stackCap, this.stacks);
        this.stacks = Math.min(stackCap, this.stacks + gain);
        this.ticksSinceShot = 0;
        return firedUnder;
    }

    /** Ticks until the next stack fades, counting from the last shot. */
    public int ticksUntilFade() {
        return STACK_TICKS - this.ticksSinceShot;
    }

    /** How far the next stack to fade is through its wait, from 0 right after a shot to 1 as it fades. */
    public float fadeShare() {
        return this.ticksSinceShot / (float) STACK_TICKS;
    }

    /** The stacks the next shot is fired under, before its cap. */
    public int stacks() {
        return this.stacks;
    }
}
