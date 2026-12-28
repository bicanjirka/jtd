package td.path;

/**
 * How far along its path an enemy has to walk to be about to leak: past it, an enemy is the one a tower that picks a
 * single target takes first.
 */
public final class FinishLine {

    /** The share of its own path walked, from {@code 0} at its start to {@code 1} at its exit. */
    public static final float SHARE = 0.9f;
    /**
     * How near its exit, along its own path, an enemy stands at its lane's end even before it passes the line: on a
     * long lane the last share alone would be too short to matter.
     */
    public static final float REACH_CELLS = 4f;

    private FinishLine() {
    }

    /** Whether an enemy that has walked {@code pathShare} of its path is past the line. */
    public static boolean isPassedAt(float pathShare) {
        return pathShare >= SHARE;
    }

    /**
     * Whether an enemy that has walked {@code pathShare} of its path, {@code distanceToExit} pixels short of its exit,
     * stands at its lane's end on a board of {@code cellPixels} to a cell: past the line, or within
     * {@link #REACH_CELLS} of the exit, whichever begins further out.
     */
    public static boolean isAtLanesEnd(float pathShare, double distanceToExit, double cellPixels) {
        return isPassedAt(pathShare) || distanceToExit <= REACH_CELLS * cellPixels;
    }

    /**
     * How far along a lane {@code length} pixels long its end begins, on a board of {@code cellPixels} to a cell, where
     * an enemy's share of it is counted on {@code measure} pixels: its length, or that of the longest lane to its exit.
     */
    public static double lanesEndFrom(double length, double measure, double cellPixels) {
        return Math.max(0, Math.min(measure * SHARE - (measure - length), length - REACH_CELLS * cellPixels));
    }
}
