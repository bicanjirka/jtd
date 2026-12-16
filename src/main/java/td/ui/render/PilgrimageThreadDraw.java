package td.ui.render;

/**
 * The thread of faith from a pilgrim that was killed to the lamp it lit, snapping.
 *
 * @param reach how big the spark at its end is, in board pixels
 * @param share how far through it is, 0 to 1
 */
public record PilgrimageThreadDraw(float x, float y, float reach, float toX, float toY, float share) implements PilgrimageBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.HIGH_AIR;
    }
}
