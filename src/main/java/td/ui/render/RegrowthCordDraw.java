package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The cord that ties a tail to the Regrowth it feeds.
 *
 * @param course from the tail to the boss, along the lane
 * @param pulse  how far along it what heals the boss has come, 0 to 1; outside that none runs
 * @param left   how much of it holds, from the boss's end
 * @param held   whether something keeps the tail from feeding it
 */
public record RegrowthCordDraw(List<Vec2> course, float pulse, float left, boolean held, float seconds, float alpha)
        implements RegrowthBossDraw {

    public RegrowthCordDraw {
        course = List.copyOf(course);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
