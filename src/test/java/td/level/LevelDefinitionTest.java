package td.level;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import td.board.BoardGround;
import td.board.GroundMotif;
import td.board.Landmark;
import td.board.LandmarkKind;
import td.enemy.BodyArchetype;
import td.enemy.EnemyDefinition;
import td.enemy.RankedEnemy;
import td.fixtures.LevelFixtures;
import td.path.PathColor;
import td.path.Point;
import td.spell.LevelSpellSet;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LevelDefinitionTest {

    private static PathDefinition lane() {
        return PathDefinition.of(List.of(new Point(0, 0), new Point(1, 0)));
    }

    private static LevelDefinition level(List<PathDefinition> paths) {
        return LevelDefinition.of("Test", 5, 5, paths, List.of());
    }

    @Test
    void mutatingTheListPassedInDoesNotChangeTheStoredPaths() {
        List<PathDefinition> paths = new ArrayList<>(List.of(lane()));
        LevelDefinition level = level(paths);

        paths.add(lane());

        assertThat(level.roads()).hasSize(1);
    }

    @Test
    void theStoredPathsCannotBeMutatedThroughTheirAccessor() {
        LevelDefinition level = level(List.of(lane()));

        assertThatThrownBy(() -> level.roads().add(lane()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void aLevelNeedsAtLeastOnePath() {
        assertThatThrownBy(() -> new LevelDefinition("Test", "", 5, 5, List.of(), List.of(), List.of(), List.of(), 100, 5, BoardGround.plain(), PathColor.DEFAULT, LevelSpellSet.none(), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aLandmarkIsRefusedOnEveryGroundThatDrawsNone() {
        LevelDefinition level = level(List.of(lane()));
        List<Landmark> landmarks = List.of(Landmark.at(LandmarkKind.HOUSE, 2, 2));

        assertThat(Stream.of(GroundMotif.values()).filter(motif -> !motif.drawsLandmarks())).contains(GroundMotif.NONE)
                .allSatisfy(motif -> assertThatThrownBy(() -> level.withGround(BoardGround.of(0, motif, 0).withLandmarks(landmarks)))
                        .isInstanceOf(IllegalArgumentException.class));
    }

    @Test
    void aRoundMustNameOneScriptForEveryPath() {
        assertThatThrownBy(() -> LevelDefinition.of("Test", 5, 5, List.of(lane(), lane()),
                List.of(RoundDefinition.of("walker", "walker"), RoundDefinition.of("walker"))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void roundsNamingOneScriptForEveryPathAreAccepted() {
        LevelDefinition level = LevelDefinition.of("Test", 5, 5, List.of(lane(), lane()),
                List.of(RoundDefinition.of("walker", "walker"), RoundDefinition.of("walker", "e")));

        assertThat(level.rounds()).hasSize(2);
    }

    @Test
    void aLevelHasNoCustomEnemiesUnlessItAsksForSome() {
        LevelDefinition level = level(List.of(lane()));

        assertThat(level.customEnemies()).isEmpty();
    }

    @Test
    void mutatingTheListPassedInDoesNotChangeTheStoredCustomEnemies() {
        EnemyDefinition tankySquare = EnemyDefinition.of("tankySquare", "Tanky Square", 100, 5, 1.28f,
                BodyArchetype.SQUARE);
        List<EnemyDefinition> customEnemies = new ArrayList<>(List.of(tankySquare));
        LevelDefinition level = level(List.of(lane()))
                .withCustomEnemies(customEnemies);

        customEnemies.add(tankySquare);

        assertThat(level.customEnemies()).containsExactly(tankySquare);
    }

    @Test
    void theStoredCustomEnemiesCannotBeMutatedThroughTheirAccessor() {
        EnemyDefinition tankySquare = EnemyDefinition.of("tankySquare", "Tanky Square", 100, 5, 1.28f,
                BodyArchetype.SQUARE);
        LevelDefinition level = level(List.of(lane()))
                .withCustomEnemies(List.of(tankySquare));

        assertThatThrownBy(() -> level.customEnemies().add(tankySquare))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void aLevelHasNoCustomRankedEnemiesUnlessItAsksForSome() {
        LevelDefinition level = level(List.of(lane()));

        assertThat(level.customRankedEnemies()).isEmpty();
    }

    @Test
    void withCustomRankedEnemiesIsIndependentOfWithCustomEnemies() {
        EnemyDefinition tankySquare = EnemyDefinition.of("tankySquare", "Tanky Square", 100, 5, 1.28f,
                BodyArchetype.SQUARE);
        RankedEnemy ranked = RankedEnemy.startingAt(
                EnemyDefinition.of("ranked", "Ranked", 50, 2, 1.28f, BodyArchetype.CIRCLE)).build();
        LevelDefinition level = level(List.of(lane()))
                .withCustomEnemies(List.of(tankySquare))
                .withCustomRankedEnemies(List.of(ranked));

        assertThat(level.customEnemies()).containsExactly(tankySquare);
        assertThat(level.customRankedEnemies()).containsExactly(ranked);
    }

    @Test
    void theStoredCustomRankedEnemiesCannotBeMutatedThroughTheirAccessor() {
        RankedEnemy ranked = RankedEnemy.startingAt(
                EnemyDefinition.of("ranked", "Ranked", 50, 2, 1.28f, BodyArchetype.CIRCLE)).build();
        LevelDefinition level = level(List.of(lane()))
                .withCustomRankedEnemies(List.of(ranked));

        assertThatThrownBy(() -> level.customRankedEnemies().add(ranked))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void aLevelsCardTakesItsFirstLanesColourUnlessItNamesAnother() {
        PathColor first = PathColor.of(10, 20, 30);
        PathColor second = PathColor.of(40, 50, 60);
        List<PathDefinition> paths = List.of(lane().withColor(first), lane().withColor(second));

        LevelDefinition plain = level(paths);
        LevelDefinition named = plain.withCardColor(second);

        assertThat(plain.cardColor()).isEqualTo(first);
        assertThat(named.cardColor()).isEqualTo(second);
    }

    @Test
    void aCardColourNoLaneWearsIsRejected() {
        LevelDefinition level = level(List.of(lane().withColor(PathColor.of(10, 20, 30))));

        assertThatThrownBy(() -> level.withCardColor(PathColor.of(40, 50, 60)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /** The rounds of the level in two acts, each lane's script naming its round and its lane, but for round {@code other}'s, which names {@code scripts} lanes. */
    private static List<RoundDefinition> roundsNaming(int other, int scripts) {
        return IntStream.rangeClosed(1, LevelFixtures.ROADS_OF_ACT_ROUNDS.size()).mapToObj(round -> RoundDefinition.of(
                IntStream.range(0, round == other ? scripts : LevelFixtures.ROADS_OF_ACT_ROUNDS.get(round - 1).size())
                        .mapToObj(lane -> round + "." + lane).toArray(String[]::new))).toList();
    }

    @ParameterizedTest
    @CsvSource({"1, 2", "2, 1", "4, 2", "5, 3"})
    void aRoundThatNamesAnotherCountOfScriptsThanLanesAreOpenInItIsRefusedByItsNumber(int round, int scripts) {
        LevelDefinition level = LevelFixtures.twoActLevelSending("e");

        assertThatThrownBy(() -> level.withRounds(roundsNaming(round, scripts)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageStartingWith("Round " + round + " ");
    }

    @Test
    void aLevelTakenFromALaterRoundKeepsEveryRoadAndThatRoundsScriptsAndPlaysItOnItsLanesFromTheFirst() {
        LevelDefinition level = LevelFixtures.twoActLevelSending("e").withRounds(roundsNaming(0, 0));

        LevelDefinition taken = level.fromRound(3);

        assertThat(taken.roads()).isEqualTo(level.roads());
        assertThat(taken.rounds()).isEqualTo(level.rounds().subList(2, 6));
        assertThat(taken.lanesIn(1)).isEqualTo(level.lanesIn(3));
        assertThat(taken.lanesIn(2)).isEqualTo(level.lanesIn(4));
        assertThat(taken.lanesIn(3)).isEqualTo(level.lanesIn(5));
    }
}
