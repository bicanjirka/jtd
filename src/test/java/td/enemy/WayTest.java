package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A mob whose course is longer than its lane. */
class WayTest {

    private static final float SPEED = 50f;
    private static final int GONE = 5;
    /** The straight path's length over the speed, and one to come over its end. */
    private static final int LAP = 20;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final DefinedEnemyMob runner = EnemyFixtures.liveMob(this.world,
            EnemyFixtures.simpleDefinition("lapper").withBaseSpeed(SPEED).withWay(Way.laps(3, GONE)));
    private final EnemyClock clock = EnemyClock.over(this.world);

    @Test
    void aLappingMobLeaksOnlyAtTheEndOfItsLastLap() {
        this.clock.tick(2 * (LAP + GONE) + LAP - 5);
        boolean gone = this.runner.isDead();

        this.clock.tick(LAP);

        assertThat(gone).isFalse();
        assertThat(this.runner.fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
    }

    @Test
    void howFarALappingMobHasGotCountsTheLapsItHasRun() {
        DefinedEnemyMob halfWay = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("other"));
        halfWay.jumpToDistance(500);

        this.clock.tick(LAP);

        assertThat(this.runner.getX()).isZero();
        assertThat(this.runner.pathShare()).isEqualTo(1f / 3);
        assertThat(this.runner.getProgression()).isLessThan(halfWay.getProgression());
        assertThat(this.runner.distanceToExit()).isEqualTo(2000);
    }

    @Test
    void whereALappingMobWentOnAnEarlierLapItHasBeen() {
        this.clock.tick(LAP + GONE + 1);

        assertThat(this.runner.getX()).isLessThan(500);
        assertThat(this.runner.walkedWithin(500, 0, 1)).isTrue();
    }

    @Test
    void aBodyBornOnALaterLapStandsWhereItsParentStood() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("child"));
        DefinedEnemyMob parent = EnemyFixtures.liveMob(this.world,
                EnemyFixtures.definitionThatSpawns("parent", "child").withWay(Way.laps(3, GONE)));
        parent.jumpToDistance(1300);

        parent.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        parent.doTick(1);

        DefinedEnemyMob child = this.world.enemies().allOnBoard().stream()
                .filter(mob -> mob.definition().id().equals("child")).findFirst().orElseThrow();
        assertThat(child.getX()).isEqualTo(parent.getX());
        assertThat(child.distanceToExit()).isEqualTo(700);
    }

    @Test
    void betweenLapsNothingReachesAMobAndItStillCounts() {
        this.clock.tick(LAP);

        this.runner.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.runner.applyEffect(Effect.priority(GONE, DamageSink.none()));
        boolean targetWhileAway = this.runner.validTarget();
        boolean markedWhileAway = this.runner.hasEffect(EffectKind.PRIORITY);
        this.clock.tick(GONE - 1);
        boolean targetJustBeforeItIsBack = this.runner.validTarget();
        this.clock.tick(1);

        assertThat(List.of(targetWhileAway, markedWhileAway, targetJustBeforeItIsBack)).containsOnly(false);
        assertThat(this.runner.validTarget()).isTrue();
        assertThat(this.runner.fate()).isEqualTo(EnemyInspection.Fate.ALIVE);
        assertThat(this.world.enemies().getEnemies()).contains(this.runner);
    }
}
