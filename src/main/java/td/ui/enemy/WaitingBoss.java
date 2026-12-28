package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;

/** Tells how far the boss of the round that is out has come out of where it waited, for a place that shows it there until then. */
public final class WaitingBoss {

    /** In cells: how far it walks until it is wholly out. */
    private static final double OUT = 0.6;

    private WaitingBoss() {
    }

    /**
     * How far the one among {@code enemies} is out, {@code alpha} of a tick on: 0 while it still waits to enter, 1 once it
     * has walked clear, and where none is listed any more.
     */
    public static double steppedOut(EnemyMob[] enemies, double alpha) {
        for (EnemyMob enemy : enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (mob.appearance().fight().isABoss()) {
                return mob.hasEntered() ? Math.clamp(mob.appearance().walked(alpha) / (OUT * mob.cellSize()), 0.0, 1.0) : 0;
            }
        }
        return 1;
    }
}
