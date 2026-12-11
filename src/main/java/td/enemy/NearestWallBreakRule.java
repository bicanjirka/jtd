package td.enemy;

import td.path.Lane;
import td.path.Shortcut;
import td.path.Vec2;
import td.term.TermText;
import td.world.GameWorld;
import td.world.LoadedLevel;

import java.util.Comparator;
import java.util.Optional;

/**
 * Brings down, as it is set off, the wall of its enemy's lane nearest where that stands, in a straight line, of those
 * whose fall would still shorten the lane; of two as near, the one further along. A dead enemy brings it down from where
 * it fell.
 */
public record NearestWallBreakRule() implements CastMechanic, MobMechanic {

    /** It remembers nothing of its own. */
    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return this;
    }

    @Override
    public boolean cast(MobAbilityContext cast) {
        DefinedEnemyMob mob = cast.caster();
        GameWorld world = cast.world();
        Optional<Shortcut> nearest = nearest(world.level().laneAt(mob.pathIndex()), new Vec2(mob.getX(), mob.getY()));
        nearest.ifPresent(wall -> LaneBreaks.open(world, mob, wall));
        return nearest.isPresent();
    }

    /** The wall of {@code lane} it would bring down from {@code at}, in board pixels; empty where none would shorten it. */
    public static Optional<Shortcut> nearest(Lane lane, Vec2 at) {
        return lane.standing().stream().min(Comparator.comparingDouble((Shortcut wall) -> distance(at, wall.middle()))
                .thenComparing(Comparator.comparingDouble(Shortcut::from).reversed()));
    }

    private static double distance(Vec2 a, Vec2 b) {
        return Math.hypot(a.x() - b.x(), a.y() - b.y());
    }

    @Override
    public CastFamily family() {
        return CastFamily.SHOVE;
    }

    @Override
    public boolean appliesEffects() {
        return false;
    }

    @Override
    public TermText says() {
        return TermText.of("brings down the wall nearest it whose fall would still shorten the way");
    }
}
