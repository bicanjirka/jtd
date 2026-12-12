package td.enemy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class CalledMobsTest {

    private static final int INTERVAL = 4;
    private static final int HEALTH = 1000;

    private GameWorld world;
    private EnemyClock clock;

    @BeforeEach
    void registerAMobThatHealsTheOneThatCalledIt() {
        this.world = WorldFixtures.newWorldOnStraightPath();
        this.clock = EnemyClock.over(this.world);
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("called").withHealthAndPrice(HEALTH, 5)
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new PeriodicTrigger(INTERVAL),
                        new ApplyEffectAction(HealTemplate.ofHealth(0.1f, INTERVAL), new CallerTarget())))));
    }

    @Test
    void aMobHealsTheOneThatCalledItAndNoOther() {
        DefinedEnemyMob caller = this.caller();
        DefinedEnemyMob other = this.caller();

        this.clock.tick(1);
        this.called(other).applyEffect(Effect.silenced(1000, DamageSink.none()));
        this.clock.tick(INTERVAL);

        assertThat(caller.hasEffect(EffectKind.HEAL)).isTrue();
        assertThat(other.hasEffect(EffectKind.HEAL)).isFalse();
    }

    @Test
    void theHealsOfAllItCalledAddUp() {
        DefinedEnemyMob one = this.caller();
        DefinedEnemyMob two = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caller").withHealthAndPrice(HEALTH, 5)
                .withAbilities(List.of(call(), call())));

        this.clock.tick(1 + INTERVAL);

        assertThat(two.stats().value(EnemyStat.REGENERATION))
                .isCloseTo(2 * one.stats().value(EnemyStat.REGENERATION), within(1e-3f));
    }

    @Test
    void theHealOfACalledMobEndsWithinItsTimeOfItsDeath() {
        DefinedEnemyMob caller = this.caller();
        this.clock.tick(1 + INTERVAL);

        this.called(caller).doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.clock.tick(INTERVAL);

        assertThat(caller.hasEffect(EffectKind.HEAL)).isFalse();
    }

    @Test
    void everyMobItCalledFallsWithItAndPaysNothingWhileOthersStand() {
        DefinedEnemyMob caller = this.caller();
        DefinedEnemyMob other = this.caller();
        this.clock.tick(1);
        DefinedEnemyMob fallen = this.called(caller);
        int before = this.world.economy().getCredits();

        caller.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.clock.tick(1);

        assertThat(fallen.wasKilled()).isTrue();
        assertThat(this.world.economy().getCredits() - before).isEqualTo(caller.getBounty());
        assertThat(this.called(other).isDead()).isFalse();
    }

    @Test
    void aBodyThatFallsWithItsCallerLeavesNothingBehind() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("splitting")
                .withAbilities(List.of(new Ability(AbilityTerm.SPLIT, new OnDeathTrigger(), new SpawnEnemiesAction("called", 2, false)))));
        DefinedEnemyMob caller = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caller").withHealthAndPrice(HEALTH, 5)
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                                new SpawnEnemiesAction("splitting", AbilitySpawnShape.normal().unpaid(), false)),
                        new Ability(AbilityTerm.GUARD, new OnDeathTrigger(), new FellCalledAction()))));
        this.clock.tick(1);

        caller.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.clock.tick(2);

        assertThat(this.world.enemies().getEnemies()).allMatch(mob -> mob.accept(body -> body).isDead());
    }

    @Test
    void whatABodyCalledUnpaidBringsPaysAndScoresNothing() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("splitting")
                .withAbilities(List.of(new Ability(AbilityTerm.SPLIT, new OnDeathTrigger(), new SpawnEnemiesAction("called", 2, false)))));
        DefinedEnemyMob caller = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caller").withHealthAndPrice(HEALTH, 5)
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        new SpawnEnemiesAction("splitting", AbilitySpawnShape.normal().unpaid(), false)))));
        this.clock.tick(1);
        DefinedEnemyMob splitting = this.called(caller);

        splitting.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.clock.tick(2);

        assertThat(this.calledBy(splitting)).hasSize(2).allMatch(body -> body.getBounty() == 0 && body.score() == 0);
    }

    @Test
    void aMobThatLeaksTakesNoneOfThoseItCalledWithIt() {
        DefinedEnemyMob caller = this.caller();
        this.clock.tick(1);
        DefinedEnemyMob called = this.called(caller);

        caller.jumpToDistance(1e6);
        this.clock.tick(2);

        assertThat(caller.fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
        assertThat(called.isDead()).isFalse();
    }

    @Test
    void everyMobItBringsCountsAsCalledHoweverItBringsIt() {
        DefinedEnemyMob mixed = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("mixed").withHealthAndPrice(HEALTH, 5)
                .withAbilities(List.of(call(), new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        new SquadAction("called", Rank.SOLDIER, 2, 0.5f, 0)))));
        this.clock.tick(1);

        this.called(mixed).doDamage(Damage.physical(Integer.MAX_VALUE / 2));

        assertThat(mixed.life().called()).isEqualTo(new CalledTally(3, 2, 1));
    }

    @Test
    void aCalledMobThatHatchesIsStillTheSameCalledMob() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("egg")
                .withAbilities(List.of(new Ability(AbilityTerm.HATCH, new OnceTrigger(2), new SpawnEnemiesAction("called", 1, true)))));
        DefinedEnemyMob caller = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("layer")
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnceTrigger(1), new SpawnEnemiesAction("egg", 1, false)))));
        this.clock.tick(4);
        CalledTally hatched = caller.life().called();

        this.called(caller).doDamage(Damage.physical(Integer.MAX_VALUE / 2));

        assertThat(this.called(caller).definition().id()).isEqualTo("called");
        assertThat(hatched).isEqualTo(new CalledTally(1, 1, 0));
        assertThat(caller.life().called()).isEqualTo(new CalledTally(1, 0, 1));
    }

    private DefinedEnemyMob caller() {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caller").withHealthAndPrice(HEALTH, 5)
                .withAbilities(List.of(call(), new Ability(AbilityTerm.GUARD, new OnDeathTrigger(), new FellCalledAction()))));
    }

    private static Ability call() {
        return new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                new SpawnEnemiesAction("called", AbilitySpawnShape.normal().unpaid(), false));
    }

    private DefinedEnemyMob called(DefinedEnemyMob caller) {
        return this.calledBy(caller).stream().findFirst().orElseThrow(() -> new AssertionError("it called nothing"));
    }

    private List<DefinedEnemyMob> calledBy(DefinedEnemyMob caller) {
        List<DefinedEnemyMob> called = new ArrayList<>();
        for (EnemyMob mob : this.world.enemies().getEnemies()) {
            DefinedEnemyMob body = mob.accept(each -> each);
            if (body.caller().equals(OptionalLong.of(caller.id()))) {
                called.add(body);
            }
        }
        return called;
    }
}
