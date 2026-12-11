package td.ui.render;

import td.path.Point;

import java.util.List;
import java.util.Optional;

/**
 * The walls of a maze as they lie on its ground, in cells. They run between the cells of lanes wherever no lane goes
 * through.
 *
 * @param walls what stands between two cells of lanes, those next to each other in one run
 * @param kerbs what stands round the cells that are on no lane
 * @param gaps  where a wall came down
 * @param dead  the cells a lane ran through as long as every wall stood, and none does now
 * @param free  the cells on no lane
 */
public record WallPlan(List<Run> walls, List<Run> kerbs, List<Gap> gaps, List<Dead> dead, List<Point> free) {

    private static final WallPlan NONE = new WallPlan(List.of(), List.of(), List.of(), List.of(), List.of());

    /** From one corner of a cell to another, down or across the board. */
    public record Run(int fromX, int fromY, int toX, int toY) {
    }

    /** Where a wall a cell long stood, round {@code (x, y)}, and which way it was thrown. */
    public record Gap(float x, float y, int throwX, int throwY) {
    }

    /** A cell nobody walks; {@code walked} is the cell beside it along its corridor that is walked, and {@code further} the other. */
    public record Dead(Point cell, Optional<Point> walked, Point further) {
    }

    /** Of ground without walls. */
    public static WallPlan none() {
        return NONE;
    }

    public boolean isNone() {
        return this.walls.isEmpty() && this.kerbs.isEmpty();
    }
}
