package td.ui.render;

/** A drop of amber the Warden shed in her frenzy, lying at ({@code x, y}), {@code size} wide. */
public record WardenDropDraw(float x, float y, float size, float alpha) implements WardenBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
