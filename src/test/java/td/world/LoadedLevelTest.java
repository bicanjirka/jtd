package td.world;

import org.junit.jupiter.api.Test;
import td.board.BoardGeometry;
import td.cell.CellGrid;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.PathColor;
import td.path.Vec2;
import td.wave.EnemySlot;
import td.wave.SpawnShape;
import td.wave.Wave;
import td.wave.WaveContent;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoadedLevelTest {

    private final GameWorld world = WorldFixtures.newWorld();

    private Wave waveOf(Rank rank, boolean unique, int clearBonus) {
        EnemySlot slot = new EnemySlot(EnemyFixtures.simpleDefinition("grub"), rank, SpawnShape.normal(), unique);
        return new Wave(this.world, new WaveContent(List.of(slot)), 1L).withClearBonus(clearBonus);
    }

    /** A level whose paths each send the given waves, one per round, in path order. */
    private static LoadedLevel levelOf(List<Wave> firstPath, List<Wave> secondPath) {
        Path path = new Path(List.of(new Vec2(0, 0)));
        return new LoadedLevel(CellGrid.of(3, 3, 32), BoardGeometry.of(32, 3, 3), List.of(
                new PathRuntime(path, firstPath, PathColor.DEFAULT),
                new PathRuntime(path, secondPath, PathColor.DEFAULT)), EnemyCatalog.builtIn());
    }

    @Test
    void aRoundSendsTheHighestRankOfEveryPathsWaveAndAUniqueEnemyIfAnyPathDoes() {
        LoadedLevel level = levelOf(
                List.of(this.waveOf(Rank.SOLDIER, false, 0), this.waveOf(Rank.BOSS, true, 0)),
                List.of(this.waveOf(Rank.ELITE, false, 0), this.waveOf(Rank.GRUNT, false, 0)));

        assertThat(level.highestRankAt(0)).isEqualTo(Rank.ELITE);
        assertThat(level.uniqueAt(0)).isFalse();
        assertThat(level.highestRankAt(1)).isEqualTo(Rank.BOSS);
        assertThat(level.uniqueAt(1)).isTrue();
    }

    @Test
    void aRoundPaysWhatEveryPathsWavePays() {
        Wave first = this.waveOf(Rank.GRUNT, false, 3);
        Wave second = this.waveOf(Rank.ELITE, false, 4);
        LoadedLevel level = levelOf(List.of(first), List.of(second));

        assertThat(level.bountyAt(0)).isEqualTo(first.bounty() + second.bounty());
        assertThat(level.clearBonusAt(0)).isEqualTo(3 + 4);
    }

    @Test
    void theNoLevelValueIsLoadableCheckedRatherThanNull() {
        LoadedLevel none = LoadedLevel.none();

        assertThat(none.isLoaded()).isFalse();
        assertThat(none.cells()).isSameAs(CellGrid.empty());
        assertThat(none.waveCount()).isZero();
        assertThat(none.pathCount()).isEqualTo(1);
        assertThat(none.pathAt(0).points()).isEmpty();
    }

    @Test
    void noTwoNoLevelValuesShareACatalog() {
        LoadedLevel one = LoadedLevel.none();
        LoadedLevel other = LoadedLevel.none();

        one.catalog().register(EnemyFixtures.simpleDefinition("added"));

        assertThat(other.catalog().contains("added")).isFalse();
    }

    @Test
    void thePathListCannotBeChangedThroughTheListTheCallerPassedIn() {
        List<PathRuntime> mutable = new ArrayList<>();
        LoadedLevel level = new LoadedLevel(CellGrid.of(3, 3, 32), BoardGeometry.of(32, 3, 3),
                mutable, EnemyCatalog.builtIn());

        mutable.add(new PathRuntime(new Path(List.of(new Vec2(0, 0))), List.of(), PathColor.DEFAULT));

        assertThat(level.pathCount()).isZero();
        assertThatThrownBy(() -> level.paths().add(null))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void replacingOnePartLeavesEveryOtherPartAlone() {
        List<PathRuntime> paths = List.of(
                new PathRuntime(new Path(List.of(new Vec2(0, 0))), List.of(), PathColor.DEFAULT));
        LoadedLevel level = new LoadedLevel(CellGrid.of(4, 4, 32), BoardGeometry.of(32, 4, 4),
                paths, EnemyCatalog.builtIn());

        LoadedLevel moved = level.withSinglePath(new Path(List.of(new Vec2(9, 9))));

        assertThat(moved.cells()).isSameAs(level.cells());
        assertThat(moved.board()).isSameAs(level.board());
        assertThat(moved.pathAt(0).points()).containsExactly(new Vec2(9, 9));
        assertThat(level.pathAt(0).points()).containsExactly(new Vec2(0, 0));
    }
}
