package td.enemy;

import org.junit.jupiter.api.Test;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;
import td.zone.ZoneKind;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** An enemy a tower's spell takes up and carries back along its course. */
class CarryBackTest {

    private static final float SPEED = 2f;
    private static final double BACK = 60;
    private static final double STEP = 4;
    private static final int AFTER = 3;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private int tick = 1;

    private DefinedEnemyMob walker() {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("walker").withBaseSpeed(SPEED));
    }

    /** How far from its exit {@code mob} stands after each of {@code ticks} ticks, held up as a carrier would. */
    private List<Double> walk(DefinedEnemyMob mob, int ticks) {
        List<Double> toExit = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            mob.holdUp();
            mob.doTick(this.tick++);
            toExit.add(mob.distanceToExit());
        }
        return toExit;
    }

    @Test
    void aFrozenEnemyIsCarriedBackItsDistanceAtTheCarrysPaceNeverAheadOfWhereItWasTakenThenWalksOn() {
        DefinedEnemyMob mob = this.walker();
        this.walk(mob, 40);
        mob.carryBack(AFTER, BACK, STEP);
        List<Double> beforeTaken = this.walk(mob, AFTER);
        double taken = beforeTaken.getLast();
        mob.applyEffect(Effect.freeze(1000, DamageSink.none()));
        int carryTicks = (int) Math.ceil(BACK / STEP);

        List<Double> carried = this.walk(mob, carryTicks);
        boolean stillCarried = mob.isCarried();
        mob.clearEffects();
        List<Double> after = this.walk(mob, 5);

        assertThat(beforeTaken).isSortedAccordingTo((a, b) -> Double.compare(b, a));
        assertThat(carried).allSatisfy(toExit -> assertThat(toExit).isBetween(taken, taken + BACK));
        assertThat(carried.getLast()).isCloseTo(taken + BACK, within(1e-6));
        assertThat(stillCarried).isFalse();
        assertThat(after.getLast()).isLessThan(carried.getLast());
    }

    @Test
    void anEnemySetDownIsStillOneThatWasCarried() {
        DefinedEnemyMob mob = this.walker();
        this.walk(mob, 40);
        boolean before = mob.wasCarried();

        mob.carryBack(0, BACK, STEP);
        this.walk(mob, (int) Math.ceil(BACK / STEP) + 1);

        assertThat(before).isFalse();
        assertThat(mob.isCarried()).isFalse();
        assertThat(mob.wasCarried()).isTrue();
    }

    @Test
    void aCarryNeverTakesAnEnemyBackPastTheStartOfItsCourse() {
        DefinedEnemyMob mob = this.walker();
        this.walk(mob, 5);
        double whole = mob.distanceToExit() + mob.motion().distance();

        mob.carryBack(0, BACK * 10, STEP);
        List<Double> carried = this.walk(mob, 40);

        assertThat(carried).allSatisfy(toExit -> assertThat(toExit).isLessThanOrEqualTo(whole));
        assertThat(mob.isCarried()).isFalse();
    }

    @Test
    void aCarriedEnemyIsAirborneSoGroundThatBurnsKeepsOffItUntilItIsSetDown() {
        DefinedEnemyMob mob = this.walker();
        this.walk(mob, 5);
        boolean onGroundBefore = mob.standsOn(ZoneKind.BURNING_GROUND);
        mob.carryBack(0, BACK, STEP);
        this.walk(mob, 1);

        boolean onGroundCarried = mob.standsOn(ZoneKind.BURNING_GROUND);
        this.walk(mob, (int) Math.ceil(BACK / STEP) + 1);

        assertThat(onGroundBefore).isTrue();
        assertThat(onGroundCarried).isFalse();
        assertThat(mob.isCarried()).isFalse();
        assertThat(mob.standsOn(ZoneKind.BURNING_GROUND)).isTrue();
    }
}
