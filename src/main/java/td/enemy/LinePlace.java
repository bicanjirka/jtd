package td.enemy;

import java.util.List;

/**
 * Where a mob of a wave belongs in the line its script sends, and whom it keeps that place behind.
 *
 * @param behind  how far behind the start of its wave's line its place is, in pixels along the lane
 * @param follows the members of the slot sent before its own; empty for one that walks at its own pace
 */
public record LinePlace(double behind, List<DefinedEnemyMob> follows) {

    private static final LinePlace NONE = new LinePlace(0, List.of());

    public LinePlace {
        follows = List.copyOf(follows);
    }

    /** Of a mob no wave's line holds. */
    public static LinePlace none() {
        return NONE;
    }

    /** {@code behind} pixels down the line, walking at its own pace. */
    public static LinePlace at(double behind) {
        return new LinePlace(behind, List.of());
    }

    /** This place, kept behind {@code group}, the slot sent before. */
    public LinePlace following(List<DefinedEnemyMob> group) {
        return new LinePlace(this.behind, group);
    }
}
