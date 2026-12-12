package td.enemy;

/**
 * Where a squad a rule calls comes in: on lane {@code lane}, {@code from} pixels along it as it runs forward, walking on
 * with the lane or, {@code againstLane}, back from there to where the lane begins, to leak there. The lane itself never
 * turns for it.
 */
public record SquadPlace(int lane, double from, boolean againstLane) {

    /** With lane {@code lane}, from {@code from} pixels along it. */
    public static SquadPlace along(int lane, double from) {
        return new SquadPlace(lane, from, false);
    }

    /** Against lane {@code lane}, from {@code from} pixels along it back to where it begins. */
    public static SquadPlace against(int lane, double from) {
        return new SquadPlace(lane, from, true);
    }
}
