package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A mob that runs its lane in laps: the line it leaves, and the shadow it chases. */
class LapsTest {

    private static final float SPEED = 10f;
    private static final int GONE = 5;
    /** The straight path's length over the speed. */
    private static final int LAP = 100;
    private static final float ABSORBED = 0.2f;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final EnemyClock clock = EnemyClock.over(this.world);

    @Test
    void whereItRanUnhinderedItRunsFasterOnTheNextLapAndWhereItWasHeldNot() {
        DefinedEnemyMob runner = this.leavingALine();
        this.clock.tick(40);
        float onTheFirst = runner.getSpeed();
        this.slow(runner, 30);
        this.startLap(runner, 1);
        this.clock.tick(20);
        float whereItRan = runner.getSpeed();

        this.runTo(runner, 500);

        assertThat(onTheFirst).isEqualTo(SPEED);
        assertThat(whereItRan).isEqualTo(SPEED * 1.5f);
        assertThat(runner.getSpeed()).isEqualTo(SPEED);
    }

    @Test
    void aStretchItWasHeldOnIsNoLineOnTheLapAfterThoughOneBeforeLeftItThere() {
        DefinedEnemyMob runner = this.leavingALine();
        this.startLap(runner, 1);
        this.runTo(runner, 500);
        this.slow(runner, 10);
        double held = runner.getX();
        this.startLap(runner, 2);

        this.runTo(runner, held - 3 * SPEED);

        assertThat(runner.getSpeed()).isEqualTo(SPEED);
    }

    @Test
    void nothingTakesItsSpeedPastItsCeiling() {
        DefinedEnemyMob runner = this.leavingALine();
        this.startLap(runner, 1);

        runner.applyEffect(Effect.hastened(20, DamageSink.none()));
        runner.applyEffect(Effect.sprinting(20, DamageSink.none()));
        this.clock.tick(5);

        assertThat(runner.getSpeed()).isEqualTo(SPEED * 2f);
    }

    @Test
    void theSoonerItCatchesItsShadowTheMoreItHeals() {
        float soon = this.healedWhenItCatchesItsShadowAt(Effect.hastened(1000, DamageSink.none()));
        float later = this.healedWhenItCatchesItsShadowAt(Effect.sprinting(1000, DamageSink.none()));

        assertThat(soon).isBetween(later + 0.001f, ABSORBED);
        assertThat(later).isPositive();
    }

    @Test
    void whatHoldsItDoesNotHoldItsShadowWhichGetsAwayAtTheLapsEnd() {
        DefinedEnemyMob runner = this.chasing();
        this.startLap(runner, 1);

        this.slow(runner, LAP);
        runner.applyEffect(Effect.hastened(1000, DamageSink.none()));
        this.clock.tick(5);

        assertThat(runner.getHealthFraction()).isEqualTo(0.5f);
    }

    @Test
    void aLappingMobCatchesItsShadowOnceALap() {
        DefinedEnemyMob runner = this.chasing();
        this.startLap(runner, 1);
        runner.applyEffect(Effect.hastened(1000, DamageSink.none()));
        this.clock.tick(30);
        float caught = runner.getHealthFraction();

        this.clock.tick(15);

        assertThat(caught).isGreaterThan(0.5f);
        assertThat(runner.getHealthFraction()).isEqualTo(caught);
    }

    private float healedWhenItCatchesItsShadowAt(Effect pace) {
        DefinedEnemyMob runner = this.chasing();
        this.startLap(runner, 1);
        runner.applyEffect(pace);
        this.clock.tick(10);
        return runner.getHealthFraction() - 0.5f;
    }

    private DefinedEnemyMob leavingALine() {
        return EnemyFixtures.liveMob(this.world, this.lapper().withTraits(List.of(new TrailTrait(0.5f, 2f)))
                .withMechanics(List.of(new RunTrailRule())));
    }

    /** One at half its health. */
    private DefinedEnemyMob chasing() {
        ShadowRule shadow = new ShadowRule(1f, ABSORBED);
        DefinedEnemyMob runner = EnemyFixtures.liveMob(this.world, this.lapper().withMechanics(List.of(shadow)).withAbilities(List.of(
                new Ability(AbilityTerm.OWN_SHADOW, shadow.caught(), new MechanicAction(shadow)))));
        runner.doDamage(Damage.physical(runner.getHealth() / 2));
        return runner;
    }

    private EnemyDefinition lapper() {
        return EnemyFixtures.simpleDefinition("lapper").withBaseSpeed(SPEED).withWay(Way.laps(3, GONE));
    }

    /** {@code ticks} slowed a little. */
    private void slow(DefinedEnemyMob runner, int ticks) {
        runner.applyEffect(Effect.tarred(0.2f, ticks, DamageSink.none()));
        this.clock.tick(ticks);
    }

    /** Until it is on lap {@code lap}, the first being 0, and on the board. */
    private void startLap(DefinedEnemyMob runner, int lap) {
        for (int i = 0; i < 3 * LAP && (runner.motion().piece() < lap || !runner.validTarget()); i++) {
            this.clock.tick(1);
        }
    }

    private void runTo(DefinedEnemyMob runner, double x) {
        for (int i = 0; i < 2 * LAP && runner.getX() < x; i++) {
            this.clock.tick(1);
        }
    }
}
