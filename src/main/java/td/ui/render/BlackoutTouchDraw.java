package td.ui.render;

/** A signal reaching an enemy at ({@code x}, {@code y}), {@code share} of the way through showing it. */
public record BlackoutTouchDraw(int lamp, float x, float y, float cell, float share) implements BlackoutBossDraw {
}
