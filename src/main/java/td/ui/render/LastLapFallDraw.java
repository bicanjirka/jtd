package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The Last Lap's fall: it tumbles on along its lane, lies there as its line burns down to it, and goes up with it.
 *
 * @param burning where its line burns now
 * @param share   how far the fall has run, 0 to 1
 */
public record LastLapFallDraw(EnemyBodyDraw body, List<Vec2> burning, float share) implements LastLapBossDraw {

    public LastLapFallDraw {
        burning = List.copyOf(burning);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.STANDING;
    }
}
