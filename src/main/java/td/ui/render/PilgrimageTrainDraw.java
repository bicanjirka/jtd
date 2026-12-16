package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The train of the Pilgrimage's cloak, lying on the road it has walked, its lamps in bands from the neck to the hem.
 *
 * @param course  where it lies, from the neck back, at even steps
 * @param width   how wide it is at the neck, in board pixels
 * @param lamps   how many of its lamps burn, those nearest the neck the last to go out
 * @param lost    how long ago the last of them went out, 0 as it does to 1 once that no longer shows or none has
 * @param lit     how far the lamps have lit up from the neck back, 0 to 1
 * @param toll    how far down it a toll of the bell has run, 0 to 1; well past 1 there is none
 * @param wind    how hard the wind pulls at it, 0 to 1
 */
public record PilgrimageTrainDraw(List<Vec2> course, float width, int lamps, float lost, float lit, float toll, float wind, float seconds,
                                  float alpha) implements PilgrimageBossDraw {

    public PilgrimageTrainDraw {
        course = List.copyOf(course);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
