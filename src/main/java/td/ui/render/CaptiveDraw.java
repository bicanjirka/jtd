package td.ui.render;

/**
 * A Scorcher's captive broken loose, or its fire passing on: a creature at {@code (x, y)} facing {@code heading},
 * {@code size} times as big as it starts, none for 0, over the ground it reaches out to {@code reach}, none for 0; {@code unit}
 * is a cell and {@code alpha} (0..1) fades that ground, or a tongue of fire, in and out.
 */
public record CaptiveDraw(Creature creature, float x, float y, float heading, float reach, float size, float unit,
                          float alpha) implements LooseCaptiveDraw {

    /** A captive rests only at sizes this far apart from 1 up, so that a picture is kept of each and never of a size it passes. */
    public static final float SIZE_STEP = 0.15f;
    private static final float STEP_SLACK = 1e-3f;

    /** Which captive, each in its own fire, or the Daemon's fire alone. */
    public enum Creature {
        /** A daemon standing on its prey, in Soulfire. */
        DAEMON,
        /** A dragon flying across the board, over its {@link DragonFireDraw fire}. */
        DRAGON,
        /** A yeti in its storm, in cold breath. */
        YETI,
        /** A tongue of Soulfire leaping from a carrier that fell to its heir, along its heading. */
        SOUL_FLAME
    }

    /** The least size a captive may rest at that is no smaller than {@code size}. */
    public static float stepOver(float size) {
        return 1f + SIZE_STEP * Math.max(0, (int) Math.ceil((size - 1f) / SIZE_STEP - STEP_SLACK));
    }

    /** Whether it flies high over everything, or else low over its prey. */
    public boolean flies() {
        return this.creature == Creature.DRAGON;
    }
}
