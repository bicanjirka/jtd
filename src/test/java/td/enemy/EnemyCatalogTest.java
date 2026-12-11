package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.util.GameStartupException;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnemyCatalogTest {

    @Test
    void aRegisteredDefinitionIsRetrievableByItsId() {
        EnemyCatalog catalog = new EnemyCatalog();
        EnemyDefinition definition = EnemyFixtures.simpleDefinition("c");

        catalog.register(definition);

        assertThat(catalog.contains("c")).isTrue();
        assertThat(catalog.get("c")).isEqualTo(definition);
    }

    @Test
    void registeringADuplicateIdThrows() {
        EnemyCatalog catalog = new EnemyCatalog();
        catalog.register(EnemyFixtures.simpleDefinition("c"));

        assertThatThrownBy(() -> catalog.register(EnemyFixtures.simpleDefinition("c")))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void gettingAnUnregisteredIdThrows() {
        EnemyCatalog catalog = new EnemyCatalog();

        assertThatThrownBy(() -> catalog.get("nope")).isInstanceOf(GameStartupException.class);
    }

    @Test
    void aCloneRegisteredUnderANewIdLeavesTheOriginalUntouched() {
        EnemyCatalog catalog = new EnemyCatalog();
        EnemyDefinition square = EnemyDefinition.of("s", "Square", 100, 5, 1.28f, BodyArchetype.SQUARE);
        catalog.register(square);

        RankedEnemy tankySquare = catalog.ranked("s").cloneAs("tankySquare",
                d -> d.withHealthDivisor(d.healthDivisor() / 2f));
        catalog.register(tankySquare);

        assertThat(catalog.get("s").healthDivisor()).isEqualTo(1f);
        assertThat(catalog.get("tankySquare")).isEqualTo(tankySquare.definitionFor(Rank.GRUNT));
        assertThat(tankySquare.id()).isEqualTo("tankySquare");
        assertThat(tankySquare.definitionFor(Rank.GRUNT).healthDivisor()).isEqualTo(0.5f);
    }

    @Test
    void aCloneAppliesTheAdjustmentToEveryRankTheOriginalLadderAuthored() {
        EnemyCatalog catalog = new EnemyCatalog();
        RankedEnemy square = RankedEnemy.startingAt(EnemyDefinition.of("s", "Square", 100, 5, 1.28f, BodyArchetype.SQUARE))
                .thenAt(Rank.SOLDIER, d -> d.withHealthAndPrice(200, 8))
                .build();
        catalog.register(square);

        RankedEnemy tankySquare = catalog.ranked("s").cloneAs("tankySquare",
                d -> d.withHealthAndPrice(d.baseHealth() * 2, d.price()));

        assertThat(tankySquare.definitionFor(Rank.GRUNT).baseHealth()).isEqualTo(200);
        assertThat(tankySquare.definitionFor(Rank.SOLDIER).baseHealth()).isEqualTo(400);
        assertThat(catalog.get("s", Rank.GRUNT).baseHealth()).isEqualTo(100);
        assertThat(catalog.get("s", Rank.SOLDIER).baseHealth()).isEqualTo(200);
    }

    @Test
    void theRankAwareOverloadAdjustsEachRankByItsOwnRank() {
        EnemyCatalog catalog = new EnemyCatalog();
        catalog.register(RankedEnemy.startingAt(EnemyFixtures.simpleDefinition("square"))
                .thenAt(Rank.SOLDIER, d -> d)
                .thenAt(Rank.VETERAN, d -> d)
                .build());

        RankedEnemy adjusted = catalog.ranked("square").cloneAs("adjusted",
                (rank, d) -> rank == Rank.VETERAN ? d : d.withHealthAndPrice(1000 + rank.ordinal(), d.price()));

        assertThat(adjusted.definitionFor(Rank.GRUNT).baseHealth()).isEqualTo(1000 + Rank.GRUNT.ordinal());
        assertThat(adjusted.definitionFor(Rank.SOLDIER).baseHealth()).isEqualTo(1000 + Rank.SOLDIER.ordinal());
        assertThat(adjusted.definitionFor(Rank.VETERAN).baseHealth())
                .isEqualTo(catalog.get("square", Rank.VETERAN).baseHealth());
    }

    @Test
    void aFiniteMultiHopSpawnChainRegistersSuccessfully() {
        EnemyCatalog catalog = new EnemyCatalog();
        catalog.register(EnemyFixtures.simpleDefinition("warden3"));
        catalog.register(EnemyFixtures.definitionThatSpawns("egg2", "warden3"));
        catalog.register(EnemyFixtures.definitionThatSpawns("warden2", "egg2"));
        catalog.register(EnemyFixtures.definitionThatSpawns("egg1", "warden2"));

        assertThatCode(() -> catalog.register(EnemyFixtures.definitionThatSpawns("warden1", "egg1")))
                .doesNotThrowAnyException();
    }

    @Test
    void aDefinitionThatWaitsForAPhaseItsFightNeverComesToIsRejected() {
        EnemyCatalog catalog = new EnemyCatalog();
        EnemyDefinition boss = EnemyFixtures.simpleDefinition("fighter")
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm()));

        assertThatCode(() -> catalog.register(boss.withAbilities(List.of(inPhase(1))))).doesNotThrowAnyException();
        assertThatThrownBy(() -> new EnemyCatalog().register(boss.withAbilities(List.of(inPhase(2)))))
                .isInstanceOf(GameStartupException.class);
        assertThatThrownBy(() -> new EnemyCatalog().register(boss.withTraits(List.of(new PhasedTrait(PhaseSpan.from(2), new ProcessionTrait(1f))))))
                .isInstanceOf(GameStartupException.class);
    }

    private static Ability inPhase(int phase) {
        return new Ability(AbilityTerm.GUARD, new PhaseBeganTrigger(phase), new FellCalledAction());
    }

    @Test
    void aRankThatMarchesItsOwnRankIsRejectedAndOneThatMarchesALowerIsNot() {
        Ability marchesSoldiers = new Ability(AbilityTerm.GUARD, new PeriodicTrigger(1),
                new MarchAction("walker", List.of(Rank.SOLDIER), 1, 1));

        assertThatCode(() -> new EnemyCatalog().register(RankedEnemy.startingAt(EnemyFixtures.simpleDefinition("walker"))
                .thenAt(Rank.SOLDIER, d -> d).thenAt(Rank.VETERAN, d -> d.withAbilities(List.of(marchesSoldiers))).build()))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> new EnemyCatalog().register(RankedEnemy.startingAt(EnemyFixtures.simpleDefinition("walker"))
                .thenAt(Rank.SOLDIER, d -> d.withAbilities(List.of(marchesSoldiers))).build()))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void aDefinitionThatDirectlySpawnsItselfIsRejected() {
        EnemyCatalog catalog = new EnemyCatalog();

        assertThatThrownBy(() -> catalog.register(EnemyFixtures.definitionThatSpawns("selfSpawner", "selfSpawner")))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void aDefinitionThatTransitivelySpawnsItselfIsRejected() {
        EnemyCatalog catalog = new EnemyCatalog();
        catalog.register(EnemyFixtures.definitionThatSpawns("a", "b")); // fine on its own - "b" doesn't exist yet

        assertThatThrownBy(() -> catalog.register(EnemyFixtures.definitionThatSpawns("b", "a")))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void spawnBuildsALiveMobFromTheRegisteredDefinition() {
        EnemyCatalog catalog = new EnemyCatalog();
        catalog.register(EnemyFixtures.simpleDefinition("c"));
        GameWorld gameWorld = WorldFixtures.newWorld();

        EnemyMob enemy = catalog.spawn("c", gameWorld, 0, 50, 3, Rank.GRUNT);

        assertThat(enemy).isInstanceOf(DefinedEnemyMob.class);
        assertThat(enemy.getHealth()).isEqualTo(5000);
    }

    @Test
    void aUniqueEnemySpawnsAsABossWhateverRankIsAskedFor() {
        EnemyCatalog catalog = new EnemyCatalog();
        catalog.register(RankedEnemy.unique(EnemyFixtures.simpleDefinition("warlord"), 10));

        EnemyMob spawned = catalog.spawn("warlord", WorldFixtures.newWorld(), 0, 100, 5, Rank.GRUNT);

        assertThat(spawned.getRank()).isEqualTo(Rank.BOSS);
    }

    @Test
    void aMobAskedAboveItsLaddersTopCarriesTheTopRank() {
        EnemyCatalog catalog = new EnemyCatalog();
        catalog.register(RankedEnemy.startingAt(EnemyFixtures.simpleDefinition("c"))
                .thenAt(Rank.SOLDIER, e -> e.withHealthAndPrice(300, 4)).build());

        EnemyMob spawned = catalog.spawn("c", WorldFixtures.newWorld(), 0, 300, 4, Rank.ELITE);

        assertThat(spawned.getRank()).isEqualTo(Rank.SOLDIER);
    }

    @Test
    void aUniqueEnemyThatLeaksTakesEveryLife() {
        EnemyCatalog catalog = new EnemyCatalog();
        catalog.register(RankedEnemy.unique(EnemyFixtures.simpleDefinition("warlord"), 10));

        assertThat(catalog.ranked("warlord").definitionFor(Rank.BOSS).livesOnLeak()).isEqualTo(EnemyDefinition.ALL_LIVES);
    }

    @Test
    void idsListsEveryRegisteredIdInRegistrationOrder() {
        EnemyCatalog catalog = new EnemyCatalog();
        catalog.register(EnemyFixtures.simpleDefinition("first"));
        catalog.register(EnemyFixtures.simpleDefinition("second"));
        catalog.register(EnemyFixtures.simpleDefinition("third"));

        assertThat(catalog.ids()).containsExactly("first", "second", "third");
    }

    @Test
    void builtInReturnsAFreshCatalogEachCallNotASharedSingleton() {
        EnemyCatalog first = EnemyCatalog.builtIn();
        first.register(EnemyFixtures.simpleDefinition("custom"));

        EnemyCatalog second = EnemyCatalog.builtIn();

        assertThat(second.contains("custom")).isFalse();
    }

    @Test
    void registeringAnIdShapedLikeASpacingTokenFails() {
        EnemyCatalog catalog = new EnemyCatalog();

        assertThatThrownBy(() -> catalog.register(EnemyFixtures.simpleDefinition("w30")))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("w30");
    }

    @Test
    void registeringAnIdThatReadsAsACountFails() {
        EnemyCatalog catalog = new EnemyCatalog();

        assertThatThrownBy(() -> catalog.register(EnemyFixtures.simpleDefinition("42")))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("42");
    }

    @Test
    void registeringAnIdThatCollidesWithAReservedWaveScriptTokenFails() {
        EnemyCatalog catalog = new EnemyCatalog();

        assertThatThrownBy(() -> catalog.register(EnemyFixtures.simpleDefinition("swarm")))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("swarm");
    }
}
