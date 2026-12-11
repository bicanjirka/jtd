package td.ui.render;

import java.util.List;

/**
 * The half of the Vigil's ring of candles that is behind it, or before it.
 *
 * @param x    the middle of the ring across
 * @param y    the middle of the ring up and down, at the candles' feet
 * @param ring how far out they float
 * @param size how tall one is whole
 * @param tall how much of that its wax stands, 0 to 1
 * @param turn the way the first stands, in radians
 */
public record VigilCandlesDraw(float x, float y, float ring, float size, float tall, float turn, List<VigilFlame> flames,
                               float seconds, float alpha, boolean behind) implements VigilBossDraw {

    public VigilCandlesDraw {
        flames = List.copyOf(flames);
    }

    @Override
    public boolean floatsBefore() {
        return !this.behind;
    }

    @Override
    public DrawHeight drawHeight() {
        return this.behind ? DrawHeight.GROUND : DrawHeight.STANDING;
    }
}
