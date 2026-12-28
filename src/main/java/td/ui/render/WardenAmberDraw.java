package td.ui.render;

/**
 * The block of amber that closes over the Warden as she is killed, standing on its foot at ({@code x, y}).
 *
 * @param size    how wide it stands
 * @param heading where she fell headed, in radians, and lies in it
 * @param share   how far it has closed over her, 0 to 1
 * @param quiet   how far its glow has calmed down since, 0 to 1
 */
public record WardenAmberDraw(float x, float y, float size, double heading, float share, float quiet) implements WardenBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.STANDING;
    }
}
