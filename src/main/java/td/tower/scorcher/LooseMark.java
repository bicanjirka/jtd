package td.tower.scorcher;

import td.path.Vec2;

/**
 * A captive Unchained broke loose, as the board draws it: where it was a tick ago and is now, which way it flies, how
 * far round it it reaches, in pixels, and the tick it broke loose on and for how many ticks it stays; a flight stays
 * until it leaves the board, so its {@code staysTicks} is 0.
 */
public record LooseMark(Breakout breakout, Vec2 from, Vec2 at, double heading, float reach, int startedAtTick,
                        int staysTicks) {

    /** A captive hovering at {@code at} since {@code startedAtTick}, for {@code staysTicks}. */
    public static LooseMark hovering(Breakout breakout, Vec2 at, float reach, int startedAtTick, int staysTicks) {
        return new LooseMark(breakout, at, at, 0d, reach, startedAtTick, staysTicks);
    }

    /** A captive flying along {@code heading}, from {@code from} a tick ago to {@code at} now, until it leaves the board. */
    public static LooseMark flying(Breakout breakout, Vec2 from, Vec2 at, double heading, float reach) {
        return new LooseMark(breakout, from, at, heading, reach, 0, 0);
    }
}
