package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The lava the Caldera leaves on its path, cooling behind it.
 *
 * @param course where it walked, from its foot back, the first point its foot and each after it a bend of the lava
 * @param first  the number of the bend after its foot, which stays that bend's as the boss walks on
 * @param into   how far past that bend it has walked, as a share of the way between two
 * @param width  how wide the lava is under it, in board pixels
 * @param alpha  {@code 1} in full view
 */
public record CalderaTrailDraw(List<Vec2> course, int first, float into, float width, float alpha) implements CalderaBossDraw {

    public CalderaTrailDraw {
        course = List.copyOf(course);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
