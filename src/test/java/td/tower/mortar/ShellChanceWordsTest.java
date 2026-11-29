package td.tower.mortar;

import org.junit.jupiter.api.Test;
import td.fixtures.BoardFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.UpgradePaths;
import td.fixtures.WorldFixtures;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.TowerTerm;
import td.tower.upgrade.UpgradeNode;
import td.world.GameWorld;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** What a Mortar's node says of how it moves each shell kind's share of the magazine. */
class ShellChanceWordsTest {

    private final GameWorld context = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);

    private ComposedTower<MortarTower> towerAt(int cellX, int cellY) {
        return TowerFixtures.mortar(this.context, cellX, cellY);
    }

    private ComposedTower<MortarTower> towerWith(String... nodes) {
        ComposedTower<MortarTower> tower = this.towerAt(3, 3);
        UpgradePaths.buy(tower, this.context, nodes);
        return tower;
    }

    @Test
    void aNodeNotYetOwnedSaysHowItWouldMoveEachKindsShareAndAnOwnedOneDoesNot() {
        ComposedTower<MortarTower> tower = this.towerAt(3, 3);
        UpgradeNode tar = UpgradePaths.named(tower, "Tar Shell");
        Map<ShellKind, Float> before = tower.kind().shellChances();
        Map<ShellKind, Float> after = MagazineSpec.standard().withWeight(ShellKind.TAR, PayloadMechanic.WEIGHT).chances();

        List<TermText> offered = tower.wordsOf(tar).sentences();
        UpgradePaths.buy(tower, this.context, "Tar Shell");
        List<TermText> owned = tower.wordsOf(tar).sentences();

        assertThat(offered).endsWith(MortarTower.chanceChange(before, after).orElseThrow());
        assertThat(owned).doesNotContain(MortarTower.chanceChange(before, after).orElseThrow());
    }

    @Test
    void aClusterMembersHoverLeavesOutWhatTheMemberItWouldReplaceAdds() {
        ComposedTower<MortarTower> tower = this.towerWith("Napalm");
        Map<ShellKind, Float> withTarInstead = MagazineSpec.standard().withWeight(ShellKind.TAR, PayloadMechanic.WEIGHT)
                .chances();

        List<TermText> offered = tower.wordsOf(UpgradePaths.named(tower, "Tar Shell")).sentences();

        assertThat(offered).endsWith(MortarTower.chanceChange(tower.kind().shellChances(), withTarInstead).orElseThrow());
    }

    @Test
    void aChanceChangeNamesOnlyTheKindsWhoseShownShareMoves() {
        Map<ShellKind, Float> before = Map.of(ShellKind.NORMAL, 0.9f, ShellKind.HEAVY, 0.1f);
        Map<ShellKind, Float> after = Map.of(ShellKind.NORMAL, 0.8f, ShellKind.HEAVY, 0.1f, ShellKind.FLARE, 0.1f);

        TermText change = MortarTower.chanceChange(before, after).orElseThrow();

        assertThat(change).isEqualTo(TermText.of("Normal 90% → 80%, ").plus(TowerTerm.FLARE).plus(" 0% → 10%"));
        assertThat(MortarTower.chanceChange(before, before)).isEmpty();
    }
}
