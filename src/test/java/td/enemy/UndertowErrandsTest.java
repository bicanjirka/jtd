package td.enemy;

import org.junit.jupiter.api.Test;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** An enemy that water drags off its lane and leaves to walk back. */
class UndertowErrandsTest {

    private static final int AFTER = 3;
    private static final int SWEEP = 5;
    private static final double OFF = 40;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private int tick = 1;

    @Test
    void oneSweptOffIsNoNearerItsExitUntilItHasWalkedBackToWhereItWasTaken() {
        DefinedEnemyMob mob = this.walker(Rank.GRUNT);
        this.tick(mob, 30);
        Vec2 taken = mob.position();
        double toExit = mob.distanceToExit();
        Vec2 pond = new Vec2(taken.x(), taken.y() + OFF);
        mob.applyEffect(Effect.dazed(AFTER + SWEEP, DamageSink.none()));

        boolean went = UndertowErrands.take(mob, pond, AFTER, SWEEP);
        this.tick(mob, AFTER + SWEEP);
        Vec2 swept = mob.position();
        this.tick(mob, 1);
        Vec2 onItsWay = mob.position();
        double toExitOnItsWay = mob.distanceToExit();
        int ticksBack = (int) Math.ceil(OFF / mob.getSpeed()) - 1;
        this.tick(mob, ticksBack);
        Vec2 back = mob.position();
        this.tick(mob, 1);

        assertThat(went).isTrue();
        assertThat(swept.y()).isCloseTo(pond.y(), within(1e-6));
        assertThat(onItsWay.y()).isStrictlyBetween(taken.y(), pond.y());
        assertThat(toExitOnItsWay).isEqualTo(toExit);
        assertThat(back.x()).isCloseTo(taken.x(), within(1e-6));
        assertThat(back.y()).isCloseTo(taken.y(), within(1e-6));
        assertThat(mob.distanceToExit()).isLessThan(toExit);
    }

    @Test
    void theWaterMovesNoBossAndNobodyItHasAlready() {
        DefinedEnemyMob boss = this.walker(Rank.BOSS);
        DefinedEnemyMob mob = this.walker(Rank.GRUNT);
        this.tick(mob, 30);
        this.tick(boss, 30);

        assertThat(UndertowErrands.take(boss, new Vec2(0, 0), AFTER, SWEEP)).isFalse();
        assertThat(UndertowErrands.take(mob, new Vec2(0, 0), AFTER, SWEEP)).isTrue();
        assertThat(UndertowErrands.take(mob, new Vec2(0, 0), AFTER, SWEEP)).isFalse();
    }

    private DefinedEnemyMob walker(Rank rank) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("walker").withBaseSpeed(2f), rank);
    }

    private void tick(DefinedEnemyMob mob, int ticks) {
        for (int i = 0; i < ticks; i++) {
            mob.doTick(this.tick++);
        }
    }
}
