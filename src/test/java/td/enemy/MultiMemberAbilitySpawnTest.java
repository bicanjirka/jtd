package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Uses its own small catalog: it tests the mechanism, not a built-in enemy. */
class MultiMemberAbilitySpawnTest {

    @Test
    void laterMembersStartInactiveAndBecomeValidTargetsOnlyAfterTheirOwnDelay() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("spawnling"));
        DefinedEnemyMob spawner = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("spawner")
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        new SpawnEnemiesAction("spawnling", new AbilitySpawnShape(3, 2.0), false)))));

        spawner.doTick(1); // fires the Once-at-1 trigger, spawning all 3 members immediately

        EnemyMob[] enemies = world.enemies().getEnemies();
        assertThat(enemies).hasSize(4); // the spawner plus its 3-member brood
        DefinedEnemyMob first = (DefinedEnemyMob) enemies[1];
        DefinedEnemyMob second = (DefinedEnemyMob) enemies[2];
        DefinedEnemyMob third = (DefinedEnemyMob) enemies[3];

        assertThat(first.isInactive()).isFalse();
        assertThat(second.isInactive()).isTrue();
        assertThat(third.isInactive()).isTrue();

        for (int t = 2; t <= 200 && (second.isInactive() || third.isInactive()); t++) {
            second.doTick(t);
            third.doTick(t);
        }

        assertThat(second.isInactive()).isFalse();
        assertThat(second.validTarget()).isTrue();
        assertThat(third.isInactive()).isFalse();
        assertThat(third.validTarget()).isTrue();
    }

    @Test
    void aCallSentAheadLandsFurtherAlongItsCastersPath() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("spawnling"));
        float aheadCells = 3f;
        DefinedEnemyMob caster = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("spawner")
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        new SpawnEnemiesAction("spawnling", 1, false).ahead(aheadCells)))));

        caster.doTick(1);

        EnemyMob called = world.enemies().getEnemies()[1];
        assertThat(called.getX() - caster.getX()).isEqualTo(aheadCells * world.getBoard().scale(), within(1e-6));
    }

    @Test
    void aSummonTakesItsCastersRankCappedAtItsOwnTop() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.getEnemyCatalog().register(RankedEnemy.startingAt(EnemyFixtures.simpleDefinition("spawnling"),
                RankGrowth.stepped(200, 300, 400, 500).paying(1, 1, 1, 1)).build().cappedAt(Rank.VETERAN));
        EnemyDefinition caster = EnemyFixtures.simpleDefinition("spawner")
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        new SpawnEnemiesAction("spawnling", AbilitySpawnShape.normal(), false))));
        DefinedEnemyMob soldier = EnemyFixtures.liveMob(world, caster, Rank.SOLDIER);
        DefinedEnemyMob champion = EnemyFixtures.liveMob(world, caster, Rank.CHAMPION);

        soldier.doTick(1);
        champion.doTick(1);

        List<EnemyMob> spawned = List.of(world.enemies().getEnemies()).subList(2, 4);
        assertThat(spawned).extracting(EnemyMob::getRank).containsExactly(Rank.SOLDIER, Rank.VETERAN);
        assertThat(spawned).extracting(EnemyMob::getMaxHealthPoints).containsExactly(200, 300);
    }

    @Test
    void aSpawnSizedByItsCasterHasItsShareOfTheCastersFullHealthWhateverDividesItsOwn() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        float share = 0.25f;
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("spawnling").withHealthDivisor(5f));
        DefinedEnemyMob caster = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("spawner")
                .withHealthAndPrice(8000, 1).withHealthDivisor(2f)
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        new SpawnEnemiesAction("spawnling", AbilitySpawnShape.normal().withCastersHealth(share).unpaid(), false)))));
        caster.doDamage(Damage.physical(100));

        caster.doTick(1);

        assertThat(world.enemies().getEnemies()[1].getMaxHealthPoints()).isEqualTo(Math.round(caster.getMaxHealthPoints() * share));
    }

    @Test
    void aCalledMobKnowsItsCallerAndAWavesOwnHasNone() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("spawnling"));
        DefinedEnemyMob caster = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("spawner")
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        new SpawnEnemiesAction("spawnling", 1, false)))));

        caster.doTick(1);

        DefinedEnemyMob called = (DefinedEnemyMob) world.enemies().getEnemies()[1];
        assertThat(called.caller()).hasValue(caster.id());
        assertThat(caster.caller()).isEmpty();
    }

    @Test
    void anUnpaidSpawnPaysNoBountyWhateverItsDefinitionPays() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("spawnling"));
        DefinedEnemyMob spawner = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("spawner")
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        new SpawnEnemiesAction("spawnling", AbilitySpawnShape.normal().unpaid(), false)))));

        spawner.doTick(1);

        DefinedEnemyMob spawned = (DefinedEnemyMob) world.enemies().getEnemies()[1];
        assertThat(world.getEnemyCatalog().get("spawnling").price()).isPositive();
        assertThat(spawned.getBounty()).isZero();
    }
}
