package td.fixtures;

import td.enemy.EnemyMob;
import td.world.GameWorld;

import java.util.function.IntConsumer;

/** Counts the ticks a test drives its enemies through, so the test says only how many pass. */
public final class EnemyClock {

    private final IntConsumer step;
    private int now;

    private EnemyClock(IntConsumer step) {
        this.step = step;
    }

    /** Ticks every enemy on the board of {@code world}, in the board's order. */
    public static EnemyClock over(GameWorld world) {
        return new EnemyClock(tick -> EnemyFixtures.tickEnemies(world, tick, tick));
    }

    /** Ticks {@code mob} alone. */
    public static EnemyClock of(EnemyMob mob) {
        return new EnemyClock(mob::doTick);
    }

    /** Lets {@code ticks} more ticks pass. */
    public void tick(int ticks) {
        this.tickTo(this.now + ticks);
    }

    /** Lets every tick up to and including {@code tick} pass. */
    public void tickTo(int tick) {
        for (int t = this.now + 1; t <= tick; t++) {
            this.step.accept(t);
        }
        this.now = Math.max(this.now, tick);
    }

    /** The last tick that passed. */
    public int now() {
        return this.now;
    }
}
