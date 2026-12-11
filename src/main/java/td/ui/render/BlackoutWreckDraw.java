package td.ui.render;

/**
 * The Blackout's mast as it folds and falls, and as it lies.
 *
 * @param side    to which side it falls, -1 or 1
 * @param fallen  how far it has fallen, 0 to 1
 * @param burst   how far its last lamp has burst, 0 to 1
 */
public record BlackoutWreckDraw(float x, float y, int side, float fallen, float burst) implements BlackoutBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return this.fallen < 1f ? DrawHeight.LOW_AIR : DrawHeight.GROUND;
    }
}
