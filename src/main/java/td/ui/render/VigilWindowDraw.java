package td.ui.render;

import java.util.List;

/**
 * The window of light on the ground round the Vigil: a rose of six petals, each lit by one of its candles.
 *
 * @param radius how far out its petals reach
 * @param turn   the way its first petal points, in radians
 * @param flown  how far apart it has flown, 0 whole to 1 gone
 */
public record VigilWindowDraw(float x, float y, float radius, float turn, List<VigilFlame> petals, float flown, float alpha)
        implements VigilBossDraw {

    public VigilWindowDraw {
        petals = List.copyOf(petals);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
