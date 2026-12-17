package td.ui.render;

import java.util.List;

/** The tail a spell or a curse draws behind it, in its {@code tone}: {@code points} on screen from its head back. */
public record SpellTrail(EffectLook tone, List<Point> points) {

    /** One point of the tail on screen, already lifted along the arc. */
    public record Point(float x, float y) {
    }
}
