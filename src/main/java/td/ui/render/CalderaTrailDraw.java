package td.ui.render;

import td.path.Vec2;

import java.util.List;
import java.util.Optional;

/**
 * The lava the Caldera leaves on its path, cooling behind it.
 *
 * @param course where it walked, from its foot back, the first point its foot and each after it a bend of the lava
 * @param knees  by the way from each of those points to the next, where on it the lane turns a corner; empty where it runs on
 * @param first  the number of the bend after its foot, which stays that bend's as the boss walks on
 * @param into   how far past that bend it has walked, as a share of the way between two
 * @param width  how wide the lava is under it, in board pixels
 * @param signs  how wide a strip down its middle it leaves to the lane's own signs, in board pixels
 * @param alpha  {@code 1} in full view
 */
public record CalderaTrailDraw(List<Vec2> course, List<Optional<Vec2>> knees, int first, float into, float width, float signs, float alpha) implements CalderaBossDraw {

    public CalderaTrailDraw {
        course = List.copyOf(course);
        knees = List.copyOf(knees);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
