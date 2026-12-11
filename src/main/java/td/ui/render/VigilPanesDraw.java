package td.ui.render;

/**
 * The half of the Vigil's Divine Shield that is behind it, or before it: six tall panes of light, one between each two
 * of its candles.
 *
 * @param x      the middle of the panes across
 * @param y      the middle of their feet up and down
 * @param ring   how far out their corners stand
 * @param height how tall they stand
 * @param turn   the way the first one's first corner points, in radians
 * @param left   how much of them hits have left, 0 to 1
 * @param risen  how far they have risen, 0 to 1
 * @param fallen how far apart they have flown, 0 standing to 1 gone
 * @param flash  how bright a hit on them flares, 0 to 1
 * @param last   whether they are thrown off as the last phase begins, and so in its light
 */
public record VigilPanesDraw(float x, float y, float ring, float height, float turn, float left, float risen, float fallen,
                             float flash, float alpha, boolean behind, boolean last) implements VigilBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.STANDING;
    }
}
