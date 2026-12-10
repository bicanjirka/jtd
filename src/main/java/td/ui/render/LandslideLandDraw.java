package td.ui.render;

import java.util.List;

/** The land the Landslide raises round each of its bodies, in terraces that run together where two bodies are near. */
public record LandslideLandDraw(List<Rise> rises, float cell) implements LandslideBossDraw {

    /** Land up to {@code reach} round ({@code x, y}), {@code height} high in the middle of it, where 1 is a hill. */
    public record Rise(float x, float y, float reach, float height) {
    }
}
