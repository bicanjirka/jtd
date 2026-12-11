package td.ui.render;

import java.util.List;

/** A light running along the lanes: the stretches of them that are lit now. */
public record BlackoutPulseDraw(int lamp, List<Glint> glints) implements BlackoutBossDraw {

    /**
     * A stretch {@code dx}, {@code dy} long from ({@code x}, {@code y}), {@code strength} lit, 0 to 1; one that
     * {@code glows} lights the ground beside it too.
     */
    public record Glint(float x, float y, float dx, float dy, float strength, boolean glows) {
    }

    public BlackoutPulseDraw {
        glints = List.copyOf(glints);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
