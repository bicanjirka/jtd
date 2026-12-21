package td.tower.mortar;

import org.junit.jupiter.api.Test;
import td.fixtures.BoardFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.UpgradePaths;
import td.fixtures.WorldFixtures;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.TowerTerm;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** What a Mortar's node says of how it moves each shell kind's share of the magazine. */
class ShellChanceWordsTest {

    private final GameWorld context = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);

    private static final UpgradeNode NAPALM = UpgradeNode.of("test.napalm", "Napalm", 1);
    private static final UpgradeNode TAR = UpgradeNode.of("test.tar", "Tar", 1);
    /** Two payloads, one of them only. */
    private static final UpgradeTree PAYLOADS = UpgradeTree.of(UpgradeTier.standard(), List.of(NAPALM, TAR),
            List.of(UpgradeCluster.of("Payload", NAPALM, TAR)));
    private static final MechanicCatalogue<MortarMechanic> MECHANICS = MechanicCatalogue.of(
            entry(NAPALM.id(), () -> new PayloadMechanic(ShellKind.NAPALM)),
            entry(TAR.id(), () -> new PayloadMechanic(ShellKind.TAR)));

    private ComposedTower<MortarTower> tower() {
        return TowerFixtures.mortarOn(this.context, 3, 3, PAYLOADS, MECHANICS);
    }

    @Test
    void aNodeNotYetOwnedSaysHowItWouldMoveEachKindsShareAndAnOwnedOneDoesNot() {
        ComposedTower<MortarTower> tower = this.tower();
        Map<ShellKind, Float> before = tower.kind().scene().shellChances();
        Map<ShellKind, Float> after = MagazineSpec.standard().withWeight(ShellKind.TAR, PayloadMechanic.WEIGHT).chances();

        List<TermText> offered = tower.wordsOf(TAR).sentences();
        UpgradePaths.buy(tower, this.context, TAR.displayName());
        List<TermText> owned = tower.wordsOf(TAR).sentences();

        assertThat(offered).endsWith(MortarNodeWords.chanceChange(before, after).orElseThrow());
        assertThat(owned).doesNotContain(MortarNodeWords.chanceChange(before, after).orElseThrow());
    }

    @Test
    void aClusterMembersHoverLeavesOutWhatTheMemberItWouldReplaceAdds() {
        ComposedTower<MortarTower> tower = this.tower();
        UpgradePaths.buy(tower, this.context, NAPALM.displayName());
        Map<ShellKind, Float> withTarInstead = MagazineSpec.standard().withWeight(ShellKind.TAR, PayloadMechanic.WEIGHT)
                .chances();

        List<TermText> offered = tower.wordsOf(TAR).sentences();

        assertThat(offered).endsWith(MortarNodeWords.chanceChange(tower.kind().scene().shellChances(), withTarInstead).orElseThrow());
    }

    @Test
    void aChanceChangeNamesOnlyTheKindsWhoseShownShareMoves() {
        Map<ShellKind, Float> before = Map.of(ShellKind.NORMAL, 0.9f, ShellKind.HEAVY, 0.1f);
        Map<ShellKind, Float> after = Map.of(ShellKind.NORMAL, 0.8f, ShellKind.HEAVY, 0.1f, ShellKind.FLARE, 0.1f);

        TermText change = MortarNodeWords.chanceChange(before, after).orElseThrow();

        assertThat(change).isEqualTo(TermText.of("Normal 90% → 80%, ").plus(TowerTerm.FLARE).plus(" 0% → 10%"));
        assertThat(MortarNodeWords.chanceChange(before, before)).isEmpty();
    }
}
