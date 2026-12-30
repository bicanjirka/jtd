package td.sound.listen;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPhase;
import td.util.TickRate;

import java.util.OptionalInt;

/**
 * What the round and the towers have to tell waits until a boss's fall has been heard out: for as long as the game stands
 * still for it, or for a while where it fell in play.
 *
 * @param from the tick of the fall that is heard, the first of them; later than any tick where none is
 */
record FallWait(int from) {

    /**
     * Until the last beat of a fall in play is over: what comes after it lies under the signals. In ticks, since a fast
     * game runs at normal speed while it {@link #isOn} (ADR 0064).
     */
    private static final int TICKS = Math.round(TickRate.TICKS_PER_SECOND * 3);
    private static final FallWait NONE = new FallWait(Integer.MAX_VALUE);

    /** Whether the fall of a boss among {@code enemies} is still being heard out at {@code time}. */
    static boolean isOn(EnemyMob[] enemies, int time) {
        return !at(enemies, time).equals(NONE);
    }

    static FallWait at(EnemyMob[] enemies, int time) {
        FallWait first = NONE;
        for (EnemyMob enemy : enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            OptionalInt since = mob.moments().ticksSince(Moment.DEATH, time);
            if (since.isPresent() && BossSoundings.endsAFight(mob) && isHeard(mob.appearance().phase(), since.getAsInt())) {
                first = new FallWait(Math.min(first.from, time - since.getAsInt()));
            }
        }
        return first;
    }

    private static boolean isHeard(MobPhase phase, int since) {
        return phase.fellStill() ? phase.turnShare() < 1f : since < TICKS;
    }

    /** Whether what came at {@code tick} has to wait: not what came before the fall, which is told already. */
    boolean holds(long tick) {
        return tick >= this.from;
    }
}
