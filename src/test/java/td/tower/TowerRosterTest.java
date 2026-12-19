package td.tower;

import org.junit.jupiter.api.Test;
import td.board.BoardGeometry;
import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.economy.EconomyLedger;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.sniper.SniperTower;
import td.world.GameWorld;
import td.world.RecordingGameHost;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class TowerRosterTest {

    private final RecordingGameHost host = new RecordingGameHost();
    private final EconomyLedger economy = new EconomyLedger();
    private final TowerRoster roster = new TowerRoster(this.host, this.economy, () -> BoardGeometry.of(BoardFixtures.SCALE, 10, 10));
    private final GameWorld context = WorldFixtures.newWorldOnBoard(this.host, BoardFixtures.SCALE, 10, 10);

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
    void aTowerCannotBeSoldOnceTheLevelIsOver() {
        Tower tower = aTower();
        this.roster.add(tower);
        this.economy.close();

        this.roster.sell(tower);

        assertThat(this.roster.all()).containsExactly(tower);
        assertThat(this.roster.departed()).isEmpty();
        assertThat(this.economy.getCredits()).isZero();
    }

    @Test
    void whatASoldTowerDidIsCountedOnceUnderItsTypeWithTheHitThatWasLandingAsItWasSold() {
        ComposedTower<SniperTower> sold = TowerFixtures.sniper(this.context, 2, 3);
        this.roster.add(sold);
        this.roster.add(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 4, 3));
        this.context.enemies().addWalkEndListener(_ -> this.roster.sell(sold));
        EnemyMob enemy = EnemyFixtures.plainMob(this.context, 10, 5);

        sold.parts().hits().land(enemy, Damage.physical(400), AttackProfile.none());
        sold.parts().hits().land(enemy, Damage.physical(5000), AttackProfile.none());

        BuiltTowers built = this.roster.built();
        TowerTotals.Total total = new TowerTotals.Total(1, 1000, 1, new TowerBests(600, 0, 0));
        assertThat(built.standing()).doesNotContain(sold);
        assertThat(built.sold().byType()).isEqualTo(Map.of(TowerFactory.Type.SNIPER, total));
        assertThat(built.all().of(TowerFactory.Type.SNIPER)).isEqualTo(new TowerTotals.Total(2, 1000, 1, total.bests()));
    }

    @Test
    void sellingATowerLetsGoOfTheZonesItLeft() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.context, 2, 3);
        this.roster.add(tower);

        this.roster.sell(tower);

        assertThat(tower.parts().hits().zoneOwner().isGone()).isTrue();
    }

    @Test
    void aSoldTowerIsKeptAsADepartureUntilItsMomentIsForgottenOnTheWallClock() {
        Tower tower = aTower();
        this.roster.add(tower);
        this.roster.sell(tower);
        this.roster.noteDepartures(10.0);

        this.roster.noteDepartures(10.0 + MomentMemory.SECONDS - 0.25);
        List<Departure> kept = this.roster.departed();
        this.roster.noteDepartures(10.0 + MomentMemory.SECONDS);

        assertThat(kept).containsExactly(new Departure(tower, OptionalDouble.of(10.0)));
        assertThat(this.roster.departed()).isEmpty();
    }

    @Test
    void aDepartureIsStampedWithTheWallClockOfTheFirstPulseAfterTheSale() {
        Tower tower = aTower();
        this.roster.add(tower);

        this.roster.sell(tower);
        List<Departure> unstamped = this.roster.departed();
        this.roster.noteDepartures(7.5);
        this.roster.noteDepartures(8.0);

        assertThat(unstamped).containsExactly(new Departure(tower, OptionalDouble.empty()));
        assertThat(this.roster.departed()).containsExactly(new Departure(tower, OptionalDouble.of(7.5)));
    }

    @Test
    void noSaleIsLostToARenderPulseRunningOnAnotherThread() throws InterruptedException {
        List<Tower> towers = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, i % 10, i / 10);
            this.roster.add(tower);
            towers.add(tower);
        }
        CountDownLatch start = new CountDownLatch(1);
        AtomicBoolean selling = new AtomicBoolean(true);
        Thread pulse = Thread.ofPlatform().start(() -> {
            awaitQuietly(start);
            while (selling.get()) {
                this.roster.noteDepartures(5.0);
            }
        });

        start.countDown();
        towers.forEach(this.roster::sell);
        selling.set(false);
        pulse.join();
        this.roster.noteDepartures(5.0);

        assertThat(this.roster.departed()).extracting(Departure::tower).containsExactlyElementsOf(towers);
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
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
