package td.ui.render;

import java.util.List;

/**
 * The shadow the Last Lap chases: the runner it was as it set out.
 *
 * @param echoes where it just was, the nearest first
 * @param worth  the share of its heal a catch would still give
 * @param near   how near the boss is to catching it, 0 to 1
 */
public record LastLapShadowDraw(EnemyBodyDraw body, List<EnemyBodyDraw> echoes, float worth, float near,
                                float seconds) implements LastLapBossDraw {

    public LastLapShadowDraw {
        echoes = List.copyOf(echoes);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.LOW_AIR;
    }
}
