package td.ui.render;

import java.util.List;
import java.util.Optional;

/**
 * What a level's ground bears that its lanes and its sign decide: a maze's {@code walls} and the marks of its {@code signs}
 * lie in the ground's kept picture, the walls' {@code cracks} change on it by the frame. The {@code place} a finished level lies
 * in does both: its stage lies in the picture, and what stirs of it goes over that.
 */
public record GroundPlanDraw(WallPlan walls, List<GroundSignDraw> signs, List<CrackDraw> cracks, Optional<PlaceDraw> place) {

    /** What the place's still ground is cut from, for a level that has one. */
    public Optional<PlaceStage> stage() {
        return this.place.map(PlaceDraw::stage);
    }

    /** Whether the ground is one its level has opened. */
    public boolean isOpened() {
        return this.stage().map(PlaceStage::opened).orElse(false);
    }
}
