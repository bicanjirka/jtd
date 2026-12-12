package td.ui.render;

/**
 * A wall the Minotaur goes through bursting round ({@code x, y}) as the game stands still: it bulges white along its crack,
 * bursts in a ring of dust across the corridors, and the dust thins.
 *
 * @param acrossX the way through the wall, with {@code acrossY}
 * @param share   how far through the standstill it is, 0 to 1
 */
public record MinotaurImpactDraw(float x, float y, int acrossX, int acrossY, float share) implements MinotaurBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
