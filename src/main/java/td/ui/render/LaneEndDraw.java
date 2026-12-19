package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The end of a lane an Alarm listens at, lit while it sounds and an enemy stands there: one flat band {@code width}
 * pixels wide through {@code points}, along the lane to its exit, {@code strength} of its full light, 0 to 1.
 */
public record LaneEndDraw(List<Vec2> points, float width, float strength) implements TowerEffectDraw {

    public LaneEndDraw {
        points = List.copyOf(points);
    }
}
