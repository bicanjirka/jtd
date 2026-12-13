package td.ui.render;

import java.util.List;

/**
 * A body moved through time by the Keeper: its outline in one flat tone, grey where time turned it back or held it, gold
 * where it wound itself forward, and fainter outlines where it came from, each fainter than the one before.
 *
 * @param echoes   where it came from, the nearest first
 * @param strength how strong the tone over the body is, 0 to 1
 * @param forward  whether it went forward through time, not back
 */
public record TurnedBodyDraw(EnemyBodyDraw body, List<EnemyBodyDraw> echoes, float strength, boolean forward) implements KeeperBossDraw {

    public TurnedBodyDraw {
        echoes = List.copyOf(echoes);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.LOW_AIR;
    }
}
