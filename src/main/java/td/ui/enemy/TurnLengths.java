package td.ui.enemy;

import td.enemy.PhaseTurn;
import td.ui.paint.MomentLength;
import td.ui.paint.RiftFall;

/** How long the game stands still as a boss's fight turns, on the wall clock. */
public final class TurnLengths {

    /** Each as long as the music that leads over to such a phase, which sets in on the beat after it began. */
    private static final double DRAWN_OUT_PHASE = 3.8;
    private static final double LONG_PHASE = 6.6;

    private TurnLengths() {
    }

    /** How long it stands still for {@code occasion}. */
    public static double seconds(PhaseTurn.Occasion occasion) {
        return switch (occasion) {
            case WALL_BROKEN -> MomentLength.SLOW.seconds();
            case TIME_REWOUND -> 1.25 * MomentLength.SLOW.seconds();
            case LAST_THROW -> 1.5 * MomentLength.SLOW.seconds();
            case PHASE_BEGAN -> 2 * MomentLength.SLOW.seconds();
            case DRAWN_OUT_PHASE_BEGAN -> DRAWN_OUT_PHASE;
            case LONG_PHASE_BEGAN -> LONG_PHASE;
            case BOSS_TAKEN -> RiftFall.LASTS;
            case TIME_TURNED -> 3.75 * MomentLength.SLOW.seconds();
            case FIGHT_ENDED -> 3 * MomentLength.SLOW.seconds();
            case GLASS_TURNED -> 4 * MomentLength.SLOW.seconds();
        };
    }

    /** How much of that is left once the boss breaks. */
    static float secondsOnceBroken(PhaseTurn.Occasion occasion) {
        return (float) seconds(occasion) * (1f - PhaseTurn.BREAK_SHARE);
    }
}
