package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The scarf that streams behind the Last Lap, and the after-images its speed leaves.
 *
 * @param scarf  the middle of it from its neck to its end
 * @param echoes where it just was, the nearest first
 */
public record LastLapTailDraw(List<Vec2> scarf, List<EnemyBodyDraw> echoes, float scale, boolean last,
                              float alpha) implements LastLapBossDraw {

    public LastLapTailDraw {
        scarf = List.copyOf(scarf);
        echoes = List.copyOf(echoes);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
