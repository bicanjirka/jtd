package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments.Moment;
import td.ui.paint.MomentLength;

import java.util.Collection;

/** How long the last death of a level that was won takes to read, on the tick clock. */
public final class EndingLengths {

    private EndingLengths() {
    }

    /**
     * The ticks from {@code gameTime} until the collapse of every boss among {@code listed} has read, and never fewer
     * than the beat after an ordinary last kill.
     */
    public static int readTicks(Collection<? extends EnemyMob> listed, int gameTime) {
        int longest = MomentLength.SLOW.ticks();
        for (EnemyMob enemy : listed) {
            longest = Math.max(longest, ticksLeft(enemy.accept(EnemyMobVisitor.AS_DEFINED), gameTime));
        }
        return longest;
    }

    /** The ticks {@code mob}'s collapse still has to run; none of one that falls in none, or fell as the game stood still. */
    private static int ticksLeft(DefinedEnemyMob mob, int gameTime) {
        boolean collapses = mob.wasKilled() && mob.appearance().phase().isFight() && !mob.appearance().phase().fellStill()
                && !mob.appearance().fight().goesOn();
        if (!collapses) {
            return 0;
        }
        // Killed between two ticks, it has no tick of its death yet.
        int since = mob.moments().ticksSince(Moment.DEATH, gameTime).orElse(0);
        return BossFrameBuilder.collapseTicks(EnemyBodyLooks.lookFor(mob.definition().archetype())) - since;
    }
}
