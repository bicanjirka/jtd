package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPhase;

import java.util.OptionalInt;

/**
 * The moments of a boss's fight that play on the ticks and are too big to miss: breaking out into a phase the game does not
 * stand still for, and a fall it does not stand still for (ADR 0064).
 */
public final class SlowBossMoments {

    private SlowBossMoments() {
    }

    /** Whether any of {@code enemies} shows such a moment at {@code gameTime}. */
    public static boolean isOn(EnemyMob[] enemies, int gameTime) {
        for (EnemyMob enemy : enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (mob.isDead() ? isFalling(mob, gameTime) : isBreakingOut(mob, gameTime)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isFalling(DefinedEnemyMob mob, int gameTime) {
        return EndingLengths.collapses(mob) && EndingLengths.sinceDeath(mob, gameTime) < EndingLengths.collapseTicks(mob);
    }

    private static boolean isBreakingOut(DefinedEnemyMob mob, int gameTime) {
        MobPhase phase = mob.appearance().phase();
        if (!phase.brokeInPlay()) {
            return false;
        }
        OptionalInt since = mob.moments().ticksSince(Moment.PHASE_BEGAN, gameTime);
        return since.isPresent() && since.getAsInt() < BossFight.IN_PLAY_TICKS;
    }
}
