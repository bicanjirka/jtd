package td.ui.render;

/**
 * A Nuke's light over the board: it went off at {@code x, y}, and {@code strength} rises from 0 to 1 and falls back
 * over the brightening. It is white-hot at the blast and falls off across the board; what stands near the blast takes
 * a rim lit toward it and a shadow thrown away from it.
 */
public record BoardLightDraw(float x, float y, float strength) {
}
