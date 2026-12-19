package td.tower;

import org.junit.jupiter.api.Test;
import td.fixtures.FakeAbilityMechanic;
import td.fixtures.FakeTower;
import td.fixtures.WorldFixtures;
import td.tower.ability.AbilityState;
import td.tower.ability.AbilityUnits;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static td.tower.upgrade.MechanicCatalogue.entry;

class TowerAbilitiesTest {

    private static final UpgradeNode BOLT = UpgradeNode.of("test.bolt", "Bolt", 0);
    private static final UpgradeNode STORM = UpgradeNode.of("test.storm", "Storm", 0);
    private static final UpgradeNode GALE = UpgradeNode.of("test.gale", "Gale", 0);

    private final GameWorld world = WorldFixtures.newWorld();

    /** A tower owning Bolt (2 Sparks), then Storm (3 Sparks), bought in that order. */
    private ComposedTower<FakeTower> withBoltThenStorm() {
        MechanicCatalogue<Mechanic> mechanics = MechanicCatalogue.of(
                entry(BOLT.id(), () -> FakeAbilityMechanic.costing("Bolt", 2)),
                entry(STORM.id(), () -> FakeAbilityMechanic.costing("Storm", 3)));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.world, 0, 0, UpgradeTree.of(BOLT, STORM), mechanics);
        this.world.economy().startEconomy(1000, 5);
        tower.buyUpgrade(BOLT);
        tower.buyUpgrade(STORM);
        return tower;
    }

    /** A tower owning Bolt (2 Sparks), then Gale (5 Sparks), whose bar is kept from wave to wave. */
    private ComposedTower<FakeTower> withBoltThenKeptGale() {
        MechanicCatalogue<Mechanic> mechanics = MechanicCatalogue.of(
                entry(BOLT.id(), () -> FakeAbilityMechanic.costing("Bolt", 2)),
                entry(GALE.id(), () -> FakeAbilityMechanic.keptCosting("Gale", 5)));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.world, 0, 0, UpgradeTree.of(BOLT, GALE), mechanics);
        this.world.economy().startEconomy(1000, 5);
        tower.buyUpgrade(BOLT);
        tower.buyUpgrade(GALE);
        return tower;
    }

    private static List<AbilityUnits> fills(Tower tower) {
        return tower.abilities().stream().map(state -> state.bar().fill()).toList();
    }

    private static String titleOf(Mechanic mechanic) {
        return mechanic.ability().orElseThrow().ability().term().title();
    }

    @Test
    void whatTheTowerEarnsGoesIntoEveryAbilitysBarAtOnce() {
        ComposedTower<FakeTower> tower = this.withBoltThenStorm();

        tower.kind().earn(AbilityUnits.of(0.5f));

        assertThat(fills(tower)).containsExactly(AbilityUnits.of(1.5f), AbilityUnits.of(1.5f));
    }

    @Test
    void abilitiesFullOnOneTryCastInTheOrderTheyWereBoughtAndEachPaysItsOwnCost() {
        ComposedTower<FakeTower> tower = this.withBoltThenStorm();
        tower.kind().earn(AbilityUnits.whole(2));
        List<String> cast = new ArrayList<>();

        tower.parts().abilityBars().castReady(tower.kind().ownedMechanics().all(), mechanic -> cast.add(titleOf(mechanic)));

        assertThat(cast).containsExactly("Bolt", "Storm");
        assertThat(fills(tower)).containsExactly(AbilityUnits.whole(1), AbilityUnits.none());
    }

    @Test
    void anAbilityWithNoTargetWaitsFullAndOneWithoutItsCostIsNotTried() {
        ComposedTower<FakeTower> tower = this.withBoltThenStorm();
        tower.kind().earn(AbilityUnits.whole(1));
        List<String> tried = new ArrayList<>();

        tower.parts().abilityBars().castReady(tower.kind().ownedMechanics().all(), mechanic -> !tried.add(titleOf(mechanic)));

        assertThat(tried).containsExactly("Bolt");
        assertThat(fills(tower)).containsExactly(AbilityUnits.whole(2), AbilityUnits.whole(2));
    }

    @Test
    void everyWaveStartsEachAbilityBarAtOneUnit() {
        ComposedTower<FakeTower> tower = this.withBoltThenStorm();
        tower.kind().earn(AbilityUnits.of(1.75f));

        tower.readyForWave();

        assertThat(fills(tower)).containsExactly(AbilityUnits.whole(1), AbilityUnits.whole(1));
    }

    @Test
    void theAbilitiesAreListedInTheOrderTheyWereBought() {
        ComposedTower<FakeTower> tower = this.withBoltThenStorm();

        List<String> titles = tower.abilities().stream().map(AbilityState::ability)
                .map(ability -> ability.term().title()).toList();

        assertThat(titles).containsExactly("Bolt", "Storm");
    }

    @Test
    void aKeptBarStartsEmptyAndCarriesWhatItHoldsIntoTheNextWave() {
        ComposedTower<FakeTower> tower = this.withBoltThenKeptGale();
        List<AbilityUnits> bought = fills(tower);
        tower.kind().earn(AbilityUnits.of(2.75f));

        tower.readyForWave();

        assertThat(bought).containsExactly(AbilityUnits.whole(1), AbilityUnits.none());
        assertThat(fills(tower)).containsExactly(AbilityUnits.whole(1), AbilityUnits.of(2.75f));
    }

    @Test
    void aTowersRecordKeepsItsKeptChargeAndATowerRestoredFromItHoldsItAgain() {
        ComposedTower<FakeTower> saved = this.withBoltThenKeptGale();
        saved.kind().earn(AbilityUnits.of(3.0625f));
        TowerRecord record = saved.record();
        ComposedTower<FakeTower> loaded = this.withBoltThenKeptGale();

        loaded.restore(record.tally(), record.use());

        assertThat(record.tally().charges()).containsExactly(AbilityUnits.of(3.0625f));
        assertThat(fills(loaded).getLast()).isEqualTo(AbilityUnits.of(3.0625f));
    }

    @Test
    void aTowerWithNoKeptBarRecordsNoCharge() {
        ComposedTower<FakeTower> tower = this.withBoltThenStorm();
        tower.kind().earn(AbilityUnits.of(1.5f));

        assertThat(tower.record().tally().charges()).isEmpty();
    }
}
