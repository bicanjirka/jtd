package td.ui.render;

/**
 * An arm the Blackout lost, its lamp still lit.
 *
 * @param x    where it is now, in the air or lying
 * @param fall how far it has fallen, 0 to 1
 */
public record BlackoutLostArmDraw(int lamp, float x, float y, float fall, float seconds) implements BlackoutBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return this.fall < 1f ? DrawHeight.HIGH_AIR : DrawHeight.GROUND;
    }
}
