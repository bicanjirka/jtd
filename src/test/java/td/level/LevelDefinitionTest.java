package td.level;

import org.junit.jupiter.api.Test;
import td.board.BoardGround;
import td.enemy.BodyArchetype;
import td.enemy.EnemyDefinition;
import td.enemy.RankedEnemy;
import td.path.PathColor;
import td.path.Point;
import td.spell.LevelSpellSet;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;

import java.util.ArrayList;
import java.util.List;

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

        assertThat(level.paths()).hasSize(1);
    }

    @Test
    void theStoredPathsCannotBeMutatedThroughTheirAccessor() {
        LevelDefinition level = level(List.of(lane()));

        assertThatThrownBy(() -> level.paths().add(lane()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void aLevelNeedsAtLeastOnePath() {
        assertThatThrownBy(() -> new LevelDefinition("Test", "", 5, 5, List.of(), List.of(), List.of(), List.of(), 100, 5, BoardGround.plain(), PathColor.DEFAULT, LevelSpellSet.none()))
                .isInstanceOf(IllegalArgumentException.class);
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
}
