package td.ui.render;

/** The night that holds over a whole board {@code width} by {@code height} a moment longer once the Vigil has fallen. */
public record VigilNightDraw(float width, float height, float alpha) implements VigilBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
