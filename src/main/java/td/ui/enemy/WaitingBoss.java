package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments.Moment;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;

import java.util.Optional;

/** Tells how far the boss of the round that is out has come out of where it waited, for a place that shows it there until then. */
public final class WaitingBoss {

    /** In cells: how far it walks until it is wholly out. */
    private static final double OUT = 0.6;
    /** How long its shape in there takes to fade: by the clock, since it may be held where it comes out and would be seen twice. */
    private static final int FADES_TICKS = MomentLength.QUICK.ticks();

    private WaitingBoss() {
    }

    /**
     * How far the one among {@code enemies} is out, {@code alpha} of a tick on: 0 while it still waits to enter, 1 once it
     * has walked clear, and where none is listed any more.
     */
    public static double steppedOut(EnemyMob[] enemies, double alpha) {
        Optional<DefinedEnemyMob> boss = bossAmong(enemies);
        return boss.isPresent() ? steppedOut(boss.get(), alpha) : 1;
    }

    /** How far its shape has faded from where it waited, {@code alpha} of a tick after {@code gameTime}: all of it soon after it enters. */
    public static double faded(EnemyMob[] enemies, int gameTime, double alpha) {
        Optional<DefinedEnemyMob> boss = bossAmong(enemies);
        if (boss.isEmpty() || boss.get().appearance().phase().reached() > 0) {
            return 1;
        }
        if (!boss.get().hasEntered()) {
            return 0;
        }
        // Its first phase begins as it enters.
        int since = boss.get().moments().ticksSince(Moment.PHASE_BEGAN, gameTime).orElse(0);
        return Math.max(Easing.inOut((since + alpha) / FADES_TICKS), steppedOut(boss.get(), alpha));
    }

    private static double steppedOut(DefinedEnemyMob boss, double alpha) {
        return boss.hasEntered() ? Math.clamp(boss.appearance().walked(alpha) / (OUT * boss.cellSize()), 0.0, 1.0) : 0;
    }

    private static Optional<DefinedEnemyMob> bossAmong(EnemyMob[] enemies) {
        for (EnemyMob enemy : enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (mob.appearance().fight().isABoss()) {
                return Optional.of(mob);
            }
        }
        return Optional.empty();
    }
}
