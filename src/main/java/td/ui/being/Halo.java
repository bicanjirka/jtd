package td.ui.being;

import java.awt.Color;

/** A soft glow of colour {@code rgb} round the being's outline and never over it, reaching {@code reachSteps} out. */
public record Halo(int rgb, int reachSteps) implements Coat {

    private static final float STEPS_PER_RADIUS = 8f;

    /** A glow of {@code color}, reaching about {@code reach} body radii out. */
    public static Halo of(Color color, float reach) {
        return new Halo(color.getRGB() & 0xffffff, Math.max(1, Math.round(reach * STEPS_PER_RADIUS)));
    }

    @Override
    public float reach() {
        return this.reachSteps / STEPS_PER_RADIUS;
    }
}
