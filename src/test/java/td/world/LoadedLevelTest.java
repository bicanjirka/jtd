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
import td.wave.PayShares;
import td.wave.SpawnShape;
import td.wave.Wave;
import td.wave.WaveContent;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoadedLevelTest {

    private final GameWorld world = WorldFixtures.newWorld();

    private Wave waveOf(Rank rank, int clearBonus) {
        EnemySlot slot = new EnemySlot(EnemyFixtures.simpleDefinition("grub"), rank, SpawnShape.normal());
        return new Wave(this.world, new WaveContent(List.of(slot)), 1L).withClearBonus(clearBonus);
    }

    /** A level whose paths each send the given waves, one per round, in path order. */
    private static LoadedLevel levelOf(List<Wave> firstPath, List<Wave> secondPath) {
        Path path = new Path(List.of(new Vec2(0, 0)));
        return new LoadedLevel(CellGrid.of(3, 3, 32), BoardGeometry.of(32, 3, 3), List.of(
                new PathRuntime(path, PathColor.DEFAULT),
                new PathRuntime(path, PathColor.DEFAULT)), EnemyCatalog.builtIn())
                .withWaves(IntStream.range(0, firstPath.size())
                        .mapToObj(round -> List.of(firstPath.get(round), secondPath.get(round))).toList());
    }

    @Test
    void aRoundSendsTheHighestRankOfEveryPathsWave() {
        LoadedLevel level = levelOf(
                List.of(this.waveOf(Rank.SOLDIER, 0), this.waveOf(Rank.BOSS, 0)),
                List.of(this.waveOf(Rank.ELITE, 0), this.waveOf(Rank.GRUNT, 0)));

        assertThat(level.highestRankAt(0)).isEqualTo(Rank.ELITE);
        assertThat(level.highestRankAt(1)).isEqualTo(Rank.BOSS);
    }

    @Test
    void aRoundPaysWhatEveryPathsWavePays() {
        Wave first = this.waveOf(Rank.GRUNT, 3);
        Wave second = this.waveOf(Rank.ELITE, 4);
        LoadedLevel level = levelOf(List.of(first), List.of(second));

        assertThat(level.bountyAt(0)).isEqualTo(first.bounty() + second.bounty());
        assertThat(level.clearBonusAt(0)).isEqualTo(3 + 4);
    }

    @Test
    void aRoundSetToPayLessIsStillWorthThePricesOfItsEnemies() {
        Wave wave = this.waveOf(Rank.GRUNT, 0);
        LoadedLevel level = levelOf(List.of(wave.sharing(PayShares.of(1, 2 * wave.worth()))),
                List.of(wave.sharing(PayShares.of(1, 2 * wave.worth()).after(wave.worth()))));

        assertThat(level.bountyAt(0)).isEqualTo(1);
        assertThat(level.worthAt(0)).isEqualTo(2 * wave.worth());
    }

    @Test
    void theNoLevelValueIsLoadableCheckedRatherThanNull() {
        LoadedLevel none = LoadedLevel.none();

        assertThat(none.isLoaded()).isFalse();
        assertThat(none.cells()).isSameAs(CellGrid.empty());
        assertThat(none.waveCount()).isZero();
        assertThat(none.pathCount()).isEqualTo(1);
        assertThat(none.laneAt(0).path().points()).isEmpty();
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

        mutable.add(new PathRuntime(new Path(List.of(new Vec2(0, 0))), PathColor.DEFAULT));

        assertThat(level.pathCount()).isZero();
        assertThatThrownBy(() -> level.paths().add(null))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void replacingOnePartLeavesEveryOtherPartAlone() {
        List<PathRuntime> paths = List.of(
                new PathRuntime(new Path(List.of(new Vec2(0, 0))), PathColor.DEFAULT));
        LoadedLevel level = new LoadedLevel(CellGrid.of(4, 4, 32), BoardGeometry.of(32, 4, 4),
                paths, EnemyCatalog.builtIn());

        LoadedLevel moved = level.withSinglePath(new Path(List.of(new Vec2(9, 9))));

        assertThat(moved.cells()).isSameAs(level.cells());
        assertThat(moved.board()).isSameAs(level.board());
        assertThat(moved.laneAt(0).path().points()).containsExactly(new Vec2(9, 9));
        assertThat(level.laneAt(0).path().points()).containsExactly(new Vec2(0, 0));
    }
}
