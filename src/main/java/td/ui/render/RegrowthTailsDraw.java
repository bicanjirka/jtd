package td.ui.render;

/**
 * The tails the Regrowth trails, one more for each wound.
 *
 * @param heading where it faces, in radians
 * @param own     how much of its own tail is grown back, 0 to 1
 * @param grown   how many more it has grown, the last of them as far as the fraction says
 * @param reach   how long a grown one is, in board pixels
 * @param held    whether the cold holds them still
 * @param lash    how hard they lash, 0 as it walks to 1 at a break
 * @param gone    how far they have withered, 0 to 1
 */
public record RegrowthTailsDraw(float x, float y, double heading, float own, float grown, float reach, boolean held,
                                float lash, float gone, float seconds, float alpha) implements RegrowthBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
