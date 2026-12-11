package td.ui.render;

/** The stone one of two bodies that broke off the same one gives the other as it breaks, {@code share} of the way to it. */
public record LandslideLinkDraw(float fromX, float fromY, float toX, float toY, float width, float share) implements LandslideBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.LOW_AIR;
    }
}
