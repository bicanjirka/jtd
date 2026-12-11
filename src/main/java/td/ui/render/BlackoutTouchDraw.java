package td.ui.render;

/** A signal reaching an enemy at ({@code x}, {@code y}), {@code share} of the way through showing it. */
public record BlackoutTouchDraw(int lamp, float x, float y, float share) implements BlackoutBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.HIGH_AIR;
    }
}
