package td.ui.being;

import java.awt.Color;

/**
 * A crisp flat band round the being's outline and never over it, {@code widthSteps} wide: of colour {@code rgb} from the
 * outline {@code litSteps} out, and {@code shadeRgb} past that.
 */
public record Edged(int rgb, int shadeRgb, int litSteps, int widthSteps) implements Coat {

    private static final float STEPS_PER_RADIUS = 64f;

    /** A band of {@code color} about {@code lit} body radii wide, then {@code shade} out to about {@code width}. */
    public static Edged of(Color color, Color shade, float lit, float width) {
        return new Edged(color.getRGB() & 0xffffff, shade.getRGB() & 0xffffff, stepsOf(lit), stepsOf(width));
    }

    private static int stepsOf(float radii) {
        return Math.max(1, Math.round(radii * STEPS_PER_RADIUS));
    }

    /** How far past the outline its lit side runs, in body radii. */
    float lit() {
        return this.litSteps / STEPS_PER_RADIUS;
    }

    @Override
    public float reach() {
        return this.widthSteps / STEPS_PER_RADIUS;
    }
}
