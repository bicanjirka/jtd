package td.ui.render;

/**
 * A Scorcher's captive broken loose: a creature at {@code (x, y)} facing {@code heading}, over the ground it reaches out
 * to {@code reach}, that {@code flies} high over everything or else hovers low over its crowd; {@code unit} is a cell
 * and {@code alpha} (0..1) fades it in and out.
 */
public record CaptiveDraw(Creature creature, boolean flies, float x, float y, float heading, float reach, float unit,
                          float alpha) implements TowerEffectDraw {

    /** Which captive, each in its own fire. */
    public enum Creature {
        /** A daemon's head hovering over the crowd, in Soulfire. */
        DAEMON_HEAD,
        /** A dragon flying across the board, in its own fire. */
        DRAGON,
        /** A yeti's head hovering over the crowd, in cold breath. */
        YETI
    }
}
