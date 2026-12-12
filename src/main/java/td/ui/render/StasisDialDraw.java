package td.ui.render;

/**
 * A dial of brass ticks laid flat on the ground round the Keeper while it stands, lit one after another as the next
 * wave of its horde nears, all of them as it comes: a flat signal, in its own light.
 *
 * @param reach  how far out the ticks lie, in board pixels
 * @param ticks  how many there are
 * @param lit    how far round they are lit, 0 to 1
 * @param burst  how far through the flash of a wave just come, 0 to 1; 1 with none
 */
public record StasisDialDraw(float x, float y, float reach, int ticks, float lit, float burst, float alpha) implements KeeperBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
