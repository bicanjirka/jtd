package td.ui.being;

import td.ui.paint.EffectLooks;
import td.ui.render.EffectLook;

import java.awt.Color;

/**
 * A burning being: darkened, with the heat's rim round it; {@code step} is how hot (orange, yellow, white, then blue),
 * {@code soul} a soul's fire.
 */
public record Heat(int step, boolean soul) implements Coat {

    /** How many steps of heat a burning body is kept in. */
    public static final int STEPS = 4;
    /** The soft rim's width round the outline, in body radii: it reaches half of it past the outline. */
    static final float SOFT_RIM = 0.23f;

    /** The coat of a body {@code heat} hot, from 0 just touched to 1 as hot as fire gets. */
    public static Heat of(float heat, boolean soul) {
        return new Heat(Math.clamp(Math.round(heat * (STEPS - 1)), 0, STEPS - 1), soul);
    }

    /** How far toward the hottest this is, from 0 to 1. */
    public float share() {
        return this.step / (float) (STEPS - 1);
    }

    /**
     * The colour of its rim, which every light the heat gives off shares: never past its own step's colour on the ramp,
     * so a white heat stays fire and only the hottest turns blue.
     */
    public Color rim() {
        return EffectLooks.tone(this.soul ? EffectLook.SOUL_HEAT : EffectLook.HEAT,
                (int) (this.share() * (EffectLooks.TONE_STEPS - 1)));
    }

    @Override
    public float reach() {
        return SOFT_RIM;
    }
}
