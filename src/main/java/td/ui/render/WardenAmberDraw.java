package td.ui.render;

/**
 * The block of amber that closes over the Warden as she is killed, standing on its foot at ({@code x, y}).
 *
 * @param size  how wide it stands
 * @param share how high it has welled up, 0 to 1
 */
public record WardenAmberDraw(float x, float y, float size, float share, float alpha) implements WardenBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.STANDING;
    }
}
