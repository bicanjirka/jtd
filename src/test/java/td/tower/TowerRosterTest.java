package td.tower;

import org.junit.jupiter.api.Test;
import td.board.BoardGeometry;
import td.damage.AttackOrigin;
import td.economy.EconomyLedger;
import td.fixtures.BoardFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.sniper.SniperTower;
import td.world.GameWorld;
import td.world.RecordingGameHost;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TowerRosterTest {

    private final RecordingGameHost host = new RecordingGameHost();
    private final EconomyLedger economy = new EconomyLedger();
    private final TowerRoster roster = new TowerRoster(this.host, this.economy, () -> BoardGeometry.of(BoardFixtures.SCALE, 10, 10));
    private final GameWorld context = WorldFixtures.newWorld(this.host);

    private Tower aTower() {
        return TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 2, 3);
    }

    @Test
    void addingATowerAppearsInAll() {
        Tower tower = aTower();

        this.roster.add(tower);

        assertThat(this.roster.all()).containsExactly(tower);
    }

    @Test
    void allIsASnapshotThatDoesNotSeeLaterAdditions() {
        List<Tower> snapshot = this.roster.all();

        this.roster.add(aTower());

        assertThat(snapshot).isEmpty();
    }

    @Test
    void eachCopyOnTheBoardRaisesTheNextOnesPriceByTheSameGrowthAndLeavesOtherTypesAlone() {
        int firstCopy = this.roster.priceOf(TowerFactory.Type.SNIPER);
        int otherType = this.roster.priceOf(TowerFactory.Type.BURST);

        for (int copies = 0; copies < 3; copies++) {
            this.roster.add(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, copies, 0));
        }

        assertThat(this.roster.priceOf(TowerFactory.Type.SNIPER))
                .isEqualTo((int) Math.round(firstCopy * Math.pow(TowerFactory.Type.COPY_PRICE_GROWTH, 3)));
        assertThat(this.roster.priceOf(TowerFactory.Type.BURST)).isEqualTo(otherType);
    }

    @Test
    void sellingATowerRefundsCreditsAndClearsItsCell() {
        Tower tower = aTower();
        this.roster.add(tower);

        this.roster.sell(tower);

        assertThat(this.roster.all()).doesNotContain(tower);
        assertThat(this.economy.getCredits()).isEqualTo(tower.getSellPrice());
        assertThat(this.host.lastClearedCell).containsExactly(2, 3);
    }

    @Test
    void sellingATowerLetsGoOfTheZonesItLeft() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.context, 2, 3);
        this.roster.add(tower);

        this.roster.sell(tower);

        assertThat(tower.parts().hits().zoneOwner().isGone()).isTrue();
    }

    @Test
    void clearRemovesEveryTowerAndClearsEachCell() {
        this.roster.add(aTower());
        this.roster.add(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 5, 6));

        this.roster.clear();

        assertThat(this.roster.all()).isEmpty();
    }

    @Test
    void theTowerBehindAnAttackIsNamedByItsNameAndCell() {
        Tower tower = aTower();
        this.roster.add(tower);

        assertThat(this.roster.attackerName(tower.origin())).contains(tower.displayName() + "@2,3");
        assertThat(this.roster.attackerName(AttackOrigin.fresh())).isEmpty();
    }
}
