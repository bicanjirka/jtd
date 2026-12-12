package td.enemy;

import td.path.Shortcut;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.Optional;

/**
 * The wall one mob's {@link NearestWallBreakRule} brings down: chosen as it is set off, brought down on the tick after,
 * once any standstill begun for it is over.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobWallBreak implements MobMechanic {

    private Optional<Shortcut> aimed = Optional.empty();
    private Optional<Shortcut> broke = Optional.empty();

    /** The wall it brings down or brought down; empty until it is set off at one. */
    public Optional<Shortcut> aimed() {
        return this.aimed;
    }

    /** The wall it brought down; empty until it has. */
    public Optional<Shortcut> broke() {
        return this.broke;
    }

    void aim(Shortcut wall) {
        this.aimed = Optional.of(wall);
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        this.bringDown(mob, world);
    }

    @Override
    public void lies(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        this.bringDown(mob, world);
    }

    /** Brings the wall it aimed at down, unless it has or its fall would no longer shorten the lane. */
    private void bringDown(DefinedEnemyMob mob, GameWorld world) {
        if (this.aimed.isEmpty() || this.broke.isPresent()) {
            return;
        }
        Shortcut wall = this.aimed.get();
        this.broke = this.aimed;
        if (world.level().laneAt(mob.pathIndex()).distanceTo(wall).isPresent()) {
            LaneBreaks.open(world, mob, wall);
        }
    }
}
