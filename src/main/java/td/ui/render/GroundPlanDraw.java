package td.ui.render;

import java.util.List;

/**
 * What a level's ground bears that its lanes and its sign decide: a maze's {@code walls} and the marks of its {@code signs}
 * lie in the ground's kept picture, the walls' {@code cracks} change on it by the frame.
 */
public record GroundPlanDraw(WallPlan walls, List<GroundSignDraw> signs, List<CrackDraw> cracks) {
}
