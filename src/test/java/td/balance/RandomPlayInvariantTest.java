package td.balance;

import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import td.enemy.Ability;
import td.enemy.ApplyEffectAction;
import td.enemy.BirthAction;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.FellCalledAction;
import td.enemy.FreezeNearAction;
import td.enemy.LeaveZoneAction;
import td.enemy.MechanicAction;
import td.enemy.Rank;
import td.enemy.RestoringAction;
import td.enemy.ShoveAlliesAction;
import td.enemy.SpawnEnemiesAction;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.wave.RoundDefinition;
import td.wave.WaveScript;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Random legal play, sells and upgrades included, on one built-in level per test: whatever a player does, every round
 * clears, no round starts with negative credits, and every enemy that walks in ends exactly once, killed or leaked.
 * The time budget is wider than a test's usual one, since the first level also pays for a cold JVM.
 */
@Timeout(30)
class RandomPlayInvariantTest {

    private static final int SEEDS = 3;

    private static List<PlayRecord> randomPlays(LevelDefinition level) {
        BoardSurvey survey = BoardSurvey.of(level);
        return LongStream.range(1, 1 + SEEDS).parallel().boxed()
                .map(seed -> LevelPlay.play(survey, RandomLegalPlayer.spec(), seed, LevelPlay.Pacing.standard()))
                .toList();
    }

    private static Stream<Named<LevelDefinition>> builtInLevels() {
        return new BuiltInLevelCatalog().levels().stream().map(level -> Named.of(level.name(), level));
    }

    @ParameterizedTest
    @MethodSource("builtInLevels")
    void randomPlayKeepsTheRules(LevelDefinition level) {
        // A hatch swaps one mob for another without ending a walk, so only an end that never came is allowed.
        boolean everyEnemyEnds = !someEnemyHatches(level);

        for (PlayRecord play : randomPlays(level)) {
            long seed = play.play().seed();
            assertThat(play.result().roundsCleared()).as("rounds cleared with seed %d", seed).isEqualTo(play.result().roundCount());
            for (PlayRecord.Round round : play.rounds()) {
                long ended = play.ends().stream().filter(end -> end.round() == round.number())
                        .mapToLong(end -> end.foe().maxHealth()).sum();
                assertThat(round.economy().creditsAtStart()).as("credits at round %d with seed %d", round.number(), seed)
                        .isNotNegative();
                if (everyEnemyEnds) {
                    assertThat(ended).as("health that ended in round %d with seed %d", round.number(), seed)
                            .isEqualTo(round.pressure().healthIn());
                } else {
                    assertThat(ended).as("health that ended in round %d with seed %d", round.number(), seed)
                            .isLessThanOrEqualTo(round.pressure().healthIn());
                }
            }
        }
    }

    /** Whether an enemy the level sends, or one spawned along the way, replaces itself with another. */
    private static boolean someEnemyHatches(LevelDefinition level) {
        EnemyCatalog catalog = EnemyCatalog.builtIn();
        level.customEnemies().forEach(catalog::register);
        level.customRankedEnemies().forEach(catalog::register);
        Deque<EnemyDefinition> open = new ArrayDeque<>();
        for (RoundDefinition round : level.rounds()) {
            for (String script : round.lanes()) {
                open.addAll(WaveScript.parse(script, catalog).enemySet());
            }
        }
        Set<String> seen = new HashSet<>();
        while (!open.isEmpty()) {
            for (Ability ability : open.pop().abilities()) {
                switch (ability.action()) {
                    case SpawnEnemiesAction spawn when spawn.consumesSelf() -> {
                        return true;
                    }
                    case BirthAction birth -> openAll(List.of(birth.definitionId()), catalog, seen, open);
                    case MechanicAction cast -> openAll(cast.mechanic().brings(), catalog, seen, open);
                    case ApplyEffectAction ignored -> {
                    }
                    case LeaveZoneAction ignored -> {
                    }
                    case ShoveAlliesAction ignored -> {
                    }
                    case FreezeNearAction ignored -> {
                    }
                    case RestoringAction ignored -> {
                    }
                    case FellCalledAction ignored -> {
                    }
                }
            }
        }
        return false;
    }

    private static void openAll(Collection<String> ids, EnemyCatalog catalog, Set<String> seen, Deque<EnemyDefinition> open) {
        ids.stream().filter(seen::add)
                .forEach(id -> Arrays.stream(Rank.values()).forEach(rank -> open.add(catalog.get(id, rank))));
    }
}
