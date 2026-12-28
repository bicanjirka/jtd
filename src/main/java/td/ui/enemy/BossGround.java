package td.ui.enemy;

import td.path.ArcLengthPath;

import java.util.List;

/**
 * The ground of a frame as what a boss leaves on it is told by it.
 *
 * @param lanes where every lane of its level runs now, but those too short to have a course: some of it keeps off them
 * @param quiet how far the place the level lies in has gone quiet, 0 to 1: what lies there for good calms down with it
 */
public record BossGround(List<ArcLengthPath> lanes, float quiet) {

    private static final BossGround NONE = new BossGround(List.of(), 0f);

    public BossGround {
        lanes = List.copyOf(lanes);
    }

    /** One with no lane on it, in no place. */
    public static BossGround none() {
        return NONE;
    }
}
