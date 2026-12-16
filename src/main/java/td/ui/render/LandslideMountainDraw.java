package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The mountain a Landslide was, standing once more over ({@code x, y}) as its last body falls.
 *
 * @param from  where stones of it come from: the cairns of the bodies that fell before
 * @param built how much of it stands, 0 to 1
 * @param burst how far it has flown apart since, 0 to 1
 */
public record LandslideMountainDraw(List<Vec2> from, float x, float y, float built, float burst) implements LandslideBossDraw {

    public LandslideMountainDraw {
        from = List.copyOf(from);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.LOW_AIR;
    }
}
