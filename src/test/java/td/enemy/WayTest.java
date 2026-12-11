package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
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
            EnemyFixtures.simpleDefinition("runner").withBaseSpeed(SPEED).withWay(Way.laps(3, GONE)));
    private int time;

    @Test
    void itLeaksOnlyAtTheEndOfItsLastLap() {
        this.tick(2 * (LAP + GONE) + LAP - 5);
        boolean gone = this.runner.isDead();

        this.tick(LAP);

        assertThat(gone).isFalse();
        assertThat(this.runner.fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
    }

    @Test
    void howFarItHasGotCountsTheLapsItHasRun() {
        DefinedEnemyMob halfWay = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("other"));
        halfWay.jumpToDistance(500);

        this.tick(LAP);

        assertThat(this.runner.getX()).isZero();
        assertThat(this.runner.pathShare()).isEqualTo(1f / 3);
        assertThat(this.runner.getProgression()).isLessThan(halfWay.getProgression());
        assertThat(this.runner.distanceToExit()).isEqualTo(2000);
    }

    @Test
    void whereItWentOnAnEarlierLapItHasBeen() {
        this.tick(LAP + GONE + 1);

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
    void betweenLapsNothingReachesItAndItStillCounts() {
        this.tick(LAP);

        this.runner.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.runner.applyEffect(Effect.priority(GONE, DamageSink.none()));

        assertThat(this.runner.validTarget()).isFalse();
        assertThat(this.runner.hasEffect(EffectKind.PRIORITY)).isFalse();
        assertThat(this.world.enemies().getEnemies()).contains(this.runner);
        assertThat(this.runner.fate()).isEqualTo(EnemyInspection.Fate.ALIVE);
        this.tick(GONE - 1);
        assertThat(this.runner.validTarget()).isFalse();
        this.tick(1);
        assertThat(this.runner.validTarget()).isTrue();
    }

    @Test
    void aStatThatFollowsItsHurtsKeepsWhatEachGaveWhenItIsHealed() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("hurt")
                .withTraits(List.of(HurtMarksTrait.points(TraitTerm.HARDENED, EnemyStat.TENACITY, 7f))));
        mob.doDamage(Damage.physical(Math.round(mob.getHealth() * 0.35f)));

        mob.restoreHealth();

        assertThat(mob.inspect().stat(EnemyStat.TENACITY)).isEqualTo(21f);
    }

    private void tick(int ticks) {
        EnemyFixtures.tickEnemies(this.world, this.time + 1, this.time + ticks);
        this.time += ticks;
    }
}
