package td.enemy;

import td.path.Lane;
import td.world.GameWorld;

/**
 * Turns every lane of the level over in play, or sets them running forward again (ADR 0044: the level's lanes are what
 * the next arrival takes, and each enemy is handed its course). As they turn over, every enemy listed that is no Boss
 * turns about where it stands, the dead among them, so one that rises walks the way the rest do; one still to enter at
 * its lane's start enters by the lane as it now runs, as it does when they run forward again. A Boss walks on as it did:
 * its course is its own.
 */
final class LaneTurns {

    private LaneTurns() {
    }

    /**
     * Every lane runs the other way, from {@code gameTime} on; one within {@code graceCells} of where its lane begins goes
     * out by it and round again.
     */
    static void over(GameWorld world, float graceCells, int gameTime) {
        world.changeEveryLane(Lane::turned);
        double grace = graceCells * world.getBoard().scale();
        for (EnemyMob enemy : world.enemies().getEnemies()) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (stillToEnter(mob)) {
                mob.motion().enterBy(world.level().laneAt(mob.pathIndex()));
            } else if (mob.getRank() != Rank.BOSS && mob.motion().turnAbout(grace)) {
                mob.moments().record(MobMoments.Moment.TURNED_ABOUT, gameTime);
            }
        }
    }

    /** Every lane runs forward again, for those still to come and those still to enter; those walking keep the courses they have. */
    static void forward(GameWorld world) {
        world.changeEveryLane(Lane::forward);
        for (EnemyMob enemy : world.enemies().getEnemies()) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (stillToEnter(mob)) {
                mob.motion().enterBy(world.level().laneAt(mob.pathIndex()));
            }
        }
    }

    private static boolean stillToEnter(DefinedEnemyMob mob) {
        return mob.isInactive() && mob.motion().distance() == 0;
    }
}
