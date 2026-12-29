package td.ui.render;

/**
 * A piece of amber lying at {@code x, y} in board pixels: the seep round it that sticks to whoever comes within its reach,
 * or the lump itself.
 *
 * @param lies  whether this is the seep on the ground, rather than the lump that stands in it
 * @param shed  whether it slid off a carrier who fell there, rather than being thrown there
 * @param came  how far it has come down, 0 to 1
 * @param left  how much of its time it has left, 1 to 0
 * @param gone  how far it has evaporated at its end, 0 to 1
 * @param taken how far whoever took it has pulled it in, 0 to 1
 * @param reach how far from its middle it sticks, in board pixels
 */
public record AmberDraw(float x, float y, boolean lies, boolean shed, float came, float left, float gone, float taken, float reach,
                        float seconds, int seed, float cell) implements LevelSpellDraw {

    /** The lump that stands in this seep. */
    public AmberDraw standing() {
        return new AmberDraw(this.x, this.y, false, this.shed, this.came, this.left, this.gone, this.taken, this.reach, this.seconds, this.seed, this.cell);
    }
}
