package td.ui.render;

/**
 * A Scorcher's captive broken loose, or its fire passing on: a creature at {@code (x, y)} facing {@code heading},
 * {@code size} times as big as it starts, a head above that spot, over the ground it reaches out to {@code reach}, none for 0; {@code unit} is a
 * cell and {@code alpha} (0..1) fades it in and out, or grows a yeti's body out from under its head.
 */
public record CaptiveDraw(Creature creature, float x, float y, float heading, float reach, float size, float unit,
                          float alpha) implements TowerEffectDraw {

    /** Which captive, each in its own fire, or the Daemon's fire alone. */
    public enum Creature {
        /** A daemon's head on its prey, in Soulfire. */
        DAEMON_HEAD,
        /** A dragon flying across the board, in its own fire. */
        DRAGON,
        /** A yeti's head in its storm, in cold breath. */
        YETI,
        /** A yeti's body under its head as it leaps, drawn up into the head as it lands in its storm. */
        YETI_BODY,
        /** A tongue of Soulfire leaping from a carrier that fell to its heir, along its heading. */
        SOUL_FLAME
    }

    /** Whether it flies high over everything, or else low over its prey. */
    public boolean flies() {
        return this.creature == Creature.DRAGON;
    }
}
