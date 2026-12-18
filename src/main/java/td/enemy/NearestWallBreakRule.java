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
 * Throws down the wall of its enemy's lane nearest where that stands, in a straight line, of those whose fall would still
 * shorten the lane; of two as near, the one further along. Set off, it holds the game still for the throw, and the wall
 * falls on the next tick its enemy has, alive or lying dead. A dead enemy throws from where it fell; with no such wall it
 * throws nothing and holds nothing.
 */
public record NearestWallBreakRule() implements CastMechanic, MobMechanic {

    /** Each mob remembers the wall it brought down. */
    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobWallBreak();
    }

    @Override
    public boolean cast(MobAbilityContext cast) {
        DefinedEnemyMob mob = cast.caster();
        GameWorld world = cast.world();
        Optional<Shortcut> nearest = wallOf(mob, world.level());
        if (nearest.isEmpty()) {
            return false;
        }
        mob.mechanics().find(MobWallBreak.class).ifPresent(remembers -> remembers.aim(nearest.get()));
        mob.life().phase().holdsStill(world.phaseTurn(), PhaseTurn.Occasion.LAST_THROW, cast.gameTime());
        return true;
    }

    /** The wall {@code mob} would bring down now, its lane being {@code level}'s; empty where none would shorten it. */
    public static Optional<Shortcut> wallOf(DefinedEnemyMob mob, LoadedLevel level) {
        return nearest(level.laneAt(mob.pathIndex()), new Vec2(mob.getX(), mob.getY()));
    }

    /** The wall of {@code lane} it would bring down from {@code at}, in board pixels; empty where none would shorten it. */
    private static Optional<Shortcut> nearest(Lane lane, Vec2 at) {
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
    public TermText says(AbilityText.Words words) {
        return TermText.of("brings down the wall nearest it whose fall would still shorten the way");
    }
}
