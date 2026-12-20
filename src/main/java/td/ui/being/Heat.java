package td.ui.being;

import td.ui.paint.EffectLooks;
import td.ui.render.EffectLook;

import java.awt.Color;

/**
 * A burning being: darkened, with the heat's rim round it; {@code step} is how hot, a rung of the rim's ladder,
 * {@code soul} a soul's fire.
 */
public record Heat(int step, boolean soul) implements Coat {

    /** How many steps of heat a burning body is kept in. */
    public static final int STEPS = 7;
    /** The rung that burns white, the hottest a flame itself looks: past it only the rim tells. */
    public static final int WHITE = 4;
    /**
     * The soft and the crisp rim's widths round the outline, in board pixels, half of each past it: a fire's rim tells
     * how hot it is, never how large a body it burns.
     */
    static final float SOFT_RIM = 4.2f;
    static final float CRISP_RIM = 2f;
    /** The dark line that parts the crisp rim from the flame behind it. */
    static final float KEYLINE = 3.2f;

    /** The coat of a body {@code heat} hot, from 0 just touched to 1 as hot as fire gets. */
    public static Heat of(float heat, boolean soul) {
        return new Heat(Math.clamp(Math.round(heat * (STEPS - 1)), 0, STEPS - 1), soul);
    }

    /** How far toward the hottest this is, from 0 to 1. */
    public float share() {
        return this.step / (float) (STEPS - 1);
    }

    /** The colour of its rim, which every light the heat gives off shares. */
    public Color rim() {
        return EffectLooks.tone(this.soul ? EffectLook.SOUL_HEAT : EffectLook.HEAT, this.step);
    }

    /** Whether it burns past anything one fire can, which a white line in its rim tells. */
    boolean overwhelms() {
        return this.step == STEPS - 1;
    }

    @Override
    public float reach() {
        return 0f;
    }
}
