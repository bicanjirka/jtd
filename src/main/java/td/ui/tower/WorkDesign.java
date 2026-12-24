package td.ui.tower;

import td.ui.being.Placement;
import td.ui.paint.SceneLight;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Graphics2D;

/**
 * How a family draws one look: the {@link Work} of each {@link WorkPose}, pure and kept by {@link TowerWorks}. A
 * family whose work moves in steps names the step a pose shows; one whose cues come and go dresses its work for the
 * frame. Both are optional.
 */
@FunctionalInterface
public interface WorkDesign {

    /** The work in {@code pose}. Called once per pose; the same pose must build an equal work. */
    Work built(WorkPose pose);

    /** Which step of a motion it draws in steps {@code pose} shows: 0 at rest. */
    default int stepOf(TowerPose pose) {
        return 0;
    }

    /** What lies over {@code work}'s pictures as {@code tower} stands this frame. */
    default WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        return WorkDress.plain(work);
    }

    /** Paints what goes on between {@code tower}'s body, placed at {@code body}, and its head this frame. */
    default void underHead(Graphics2D g2, WorkPose pose, TowerSpriteDraw tower, Placement body, SceneLight light) {
    }

    /** Whether its head fades from one stance into the other; a head that moves between them by itself does not. */
    default boolean fadesBetweenStances() {
        return true;
    }
}
