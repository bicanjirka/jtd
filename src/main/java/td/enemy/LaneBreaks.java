package td.enemy;

import td.path.Breach;
import td.path.Lane;
import td.path.Shortcut;
import td.path.Vec2;
import td.world.GameWorld;

/**
 * Brings a wall of a lane down in play. The level's lane takes the shortcut from then on, and so does every mob on the
 * lane that has not come to the wall, one still waiting to enter included; the rest walk out the way they are on.
 */
public final class LaneBreaks {

    private static final EnemyMobVisitor<DefinedEnemyMob> AS_DEFINED = mob -> mob;

    private LaneBreaks() {
    }

    /** {@code mob} brings down the wall that bars {@code shortcut} on its lane, from where it stands. */
    public static void open(GameWorld world, DefinedEnemyMob mob, Shortcut shortcut) {
        float cell = world.getBoard().scale();
        Vec2 at = new Vec2(mob.getX() / cell, mob.getY() / cell);
        Breach breach = new Breach(shortcut.wall(), mob.definition().id(), at, mob.appearance().headingRadians());
        Lane lane = world.level().laneAt(mob.pathIndex()).opened(breach);
        world.changeLane(mob.pathIndex(), lane);
        for (EnemyMob enemy : world.enemies().getEnemies()) {
            DefinedEnemyMob other = enemy.accept(AS_DEFINED);
            if (other.pathIndex() == mob.pathIndex() && !other.isDead()) {
                other.motion().wallFell(breach, lane);
            }
        }
    }
}
