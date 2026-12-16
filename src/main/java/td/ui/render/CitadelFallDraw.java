package td.ui.render;

/**
 * The Citadel's fall: its stones come down in a heap round ({@code x, y}) and a flag goes up over them.
 *
 * @param reach   how far the heap spreads, in board pixels
 * @param share   how far through it is, 0 to 1
 * @param seconds the wall clock, by which the flag waves
 */
public record CitadelFallDraw(float x, float y, float reach, float share, float seconds) implements CitadelBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.STANDING;
    }
}
