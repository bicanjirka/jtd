package td.tower;

import org.junit.jupiter.api.Test;
import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.economy.SellRefund;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.StackingDebuff;
import td.enemy.EnemyMob;
import td.fixtures.AbilityFills;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeAbilityMechanic;
import td.fixtures.FakeEnemyMob;
import td.fixtures.FakeTower;
import td.fixtures.TierTrees;
import td.fixtures.TowerFixtures;
import td.fixtures.UpgradePaths;
import td.fixtures.WorldFixtures;
import td.stat.StatTerm;
import td.term.TermText;
import td.tower.ability.AbilityState;
import td.tower.ability.AbilityUnits;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitBonus;
import td.tower.proc.HitKind;
import td.tower.proc.HitScaling;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.tower.sniper.SniperTower;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeBonus;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.List;
import java.util.OptionalInt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** What every tower shares, on a tower whose kind does nothing. In the tower's package so it can read its parts. */
class ComposedTowerTest {

    /** A tree whose tier I opens for free at 150 XP. */
    private static final List<UpgradeTier> FREE_AT_150 = List.of(UpgradeTier.open(), UpgradeTier.gated(150));

    private final GameWorld context = WorldFixtures.newWorld();

    @Test
    void sellPriceIsSeventyFivePercentOfPriceRoundedHalfUp() {
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0);
        WorldFixtures.passAWave(this.context);

        assertThat(tower.getSellPrice()).isEqualTo((int) Math.round(0.75 * SniperTower.PRICE));
    }

    @Test
    void sellPriceRefundsSeventyFivePercentOfEveryUpgradeBoughtToo() {
        this.context.economy().startEconomy(1000, 5);
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0);
        UpgradeNode first = tower.offeredUpgrades().get(0);
        UpgradeNode second = tower.offeredUpgrades().get(1);

        tower.buyUpgrade(first);
        tower.buyUpgrade(second);
        WorldFixtures.passAWave(this.context);

        int paid = SniperTower.PRICE + first.price() + second.price();
        assertThat(tower.getSellPrice()).isEqualTo((int) Math.round(0.75 * paid));
    }

    @Test
    void aTowerNoWaveHasRunWithSellsBackEverythingPaidForItAndItsUpgrades() {
        this.context.economy().startEconomy(1000, 5);
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0);
        UpgradeNode first = tower.offeredUpgrades().get(0);

        tower.buyUpgrade(first);

        assertThat(tower.use().allUnused()).isTrue();
        assertThat(tower.getSellPrice()).isEqualTo(SniperTower.PRICE + first.price());
    }

    @Test
    void aNodeBoughtSinceTheLastWaveSellsBackInFullBesideTheShareOfWhatWasUsed() {
        this.context.economy().startEconomy(1000, 5);
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0);
        WorldFixtures.passAWave(this.context);
        UpgradeNode fresh = tower.offeredUpgrades().get(0);

        tower.buyUpgrade(fresh);

        assertThat(tower.use().isUnused(fresh)).isTrue();
        assertThat(tower.use().allUnused()).isFalse();
        assertThat(tower.getSellPrice()).isEqualTo((int) Math.round(0.75 * SniperTower.PRICE) + fresh.price());
    }

    @Test
    void downgradingANodeBoughtSinceTheLastWaveGivesBackAllItCost() {
        this.context.economy().startEconomy(1000, 5);
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0);
        WorldFixtures.passAWave(this.context);
        UpgradeNode fresh = tower.offeredUpgrades().get(0);
        tower.buyUpgrade(fresh);
        int before = this.context.economy().getCredits();

        tower.downgrade(fresh);

        assertThat(this.context.economy().getCredits() - before).isEqualTo(fresh.price());
        assertThat(tower.use().anyUnused()).isFalse();
    }

    @Test
    void withRefundsInFullAUsedTowerAndItsUpgradesPayBackAllTheyCostAndOnlyTheirShareOnceItIsOff() {
        this.context.economy().startEconomy(1000, 5);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(TierTrees.A1, TierTrees.LONE));
        tower.buyUpgrade(TierTrees.A1);
        tower.buyUpgrade(TierTrees.LONE);
        WorldFixtures.passAWave(this.context);
        int cost = tower.cost();
        int share = tower.getSellPrice();
        this.context.economy().setRefundsInFull(true);
        int inFull = tower.getSellPrice();
        int before = this.context.economy().getCredits();

        tower.downgrade(TierTrees.LONE);
        int back = this.context.economy().getCredits() - before;
        int left = tower.cost();
        this.context.economy().setRefundsInFull(false);

        assertThat(cost).isEqualTo(TowerFactory.Type.SNIPER.priceFor(0) + TierTrees.A1.price() + TierTrees.LONE.price());
        assertThat(inFull).isEqualTo(cost);
        assertThat(share).isEqualTo(Math.round(0.75f * cost));
        assertThat(back).isEqualTo(TierTrees.LONE.price());
        assertThat(left).isEqualTo(cost - TierTrees.LONE.price());
        assertThat(tower.getSellPrice()).isEqualTo(Math.round(0.75f * left));
    }

    @Test
    void anEmissionReachesATowerBuiltAfterItsEmitter() {
        this.context.towers().add(FakeTower.giving(this.context, 0, 0, TowerModifiers.damagePercent(0.2f)));

        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.context, 0, 0);
        this.context.towers().add(tower);

        assertThat(tower.parts().published().stats().damage()).isEqualTo((int) (SniperTower.BASE.damage() * 1.2f));
    }

    @Test
    void aFlatRangeNodeIsAmplifiedByAReceivedRangeShare() {
        UpgradeNode reach = UpgradeNode.of("test.reach", "Reach", 1).withModifiers(TowerModifiers.range(1f));
        GameWorld elsewhere = WorldFixtures.newWorld();
        ComposedTower<FakeTower> buffed = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(reach));
        ComposedTower<FakeTower> alone = FakeTower.offering(elsewhere, 0, 0, UpgradeTree.of(reach));
        this.context.towers().add(buffed);
        elsewhere.towers().add(alone);
        TowerFixtures.buffed(buffed, this.context, TowerFixtures.percent(TowerStat.RANGE, 0.2f));

        UpgradePaths.buy(buffed, this.context, reach.displayName());
        UpgradePaths.buy(alone, elsewhere, reach.displayName());

        assertThat(buffed.parts().published().stats().range()).isCloseTo(alone.parts().published().stats().range() * 1.2f, within(1e-5f));
    }

    @Test
    void twoEmittersSharesAddUp() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.context, 0, 0);
        this.context.towers().add(tower);

        TowerFixtures.buffed(tower, this.context, TowerModifiers.damagePercent(0.1f));
        TowerFixtures.buffed(tower, this.context, TowerModifiers.damagePercent(0.3f));

        assertThat(tower.parts().published().stats().damage()).isEqualTo((int) (SniperTower.BASE.damage() * (1f + 0.1f + 0.3f)));
    }

    @Test
    void sellingAnEmitterRevertsWhatItWasGiving() {
        this.context.economy().startEconomy(100, 5);
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.context, 0, 0);
        this.context.towers().add(tower);
        ComposedTower<FakeTower> emitter = FakeTower.giving(this.context, 0, 0, TowerModifiers.damagePercent(0.2f));
        this.context.towers().add(emitter);

        this.context.towers().sell(emitter);

        assertThat(tower.parts().published().stats().damage()).isEqualTo(SniperTower.BASE.damage());
    }

    @Test
    void dealDamageTracksDamageDealtWithoutKillingTheTarget() {
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.none());
        EnemyMob enemy = EnemyFixtures.plainMob(this.context, 1000, 3);

        tower.parts().hits().deal(enemy, Damage.physical(4000));

        assertThat(tower.getDamageDealt()).isEqualTo(4000);
        assertThat(tower.getKillCount()).isZero();
    }

    private static List<TowerStatLine> waveDpsRows(Tower tower) {
        return tower.inspect().stats().stream().filter(line -> line.stat() == TowerStatRow.WAVE_DPS).toList();
    }

    @Test
    void hitsAndDamageOverTimeInAWaveShowAsWhatItDealtASecondUntilTheNextWaveStarts() {
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.none());
        EnemyMob enemy = EnemyFixtures.plainMob(this.context, 1000, 3);
        int second = Math.round(TickRate.TICKS_PER_SECOND);
        this.context.waves().announce(0);

        tower.beginTick(1);
        tower.parts().hits().deal(enemy, Damage.physical(4000));
        tower.beginTick(1 + second);
        tower.parts().hits().deal(enemy, Damage.physical(4000));
        tower.beginTick(1 + 2 * second);
        tower.parts().hits().dealPeriodic(enemy, Damage.physical(4000));

        assertThat(waveDpsRows(tower)).singleElement().satisfies(row -> assertThat(row.current())
                .isCloseTo(DamageUnits.inPoints(8000) / 2f, within(0.01f)));

        this.context.waves().announce(0);

        assertThat(waveDpsRows(tower)).isEmpty();
    }

    @Test
    void dealDamageCountsAKillWhenTheHitIsLethal() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.context, 0, 0);
        EnemyMob enemy = EnemyFixtures.plainMob(this.context, 10, 3);
        int healthBefore = enemy.getHealth();

        tower.parts().hits().deal(enemy, Damage.physical(4000));

        assertThat(enemy.isDead()).isTrue();
        assertThat(tower.getKillCount()).isEqualTo(1);
        // the hit was far bigger than what was left, and only what was left counts
        assertThat(healthBefore).isLessThan(4000);
        assertThat(tower.getDamageDealt()).isEqualTo(healthBefore);
    }

    @Test
    void dealDamageIntoAnAlreadyDeadEnemyIsNotCountedAgain() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.context, 0, 0);
        EnemyMob enemy = EnemyFixtures.plainMob(this.context, 10, 3);
        int healthBefore = enemy.getHealth();
        tower.parts().hits().deal(enemy, Damage.physical(4000));

        // simulates a second tower's shot landing on the same tick, after this one already killed it
        tower.parts().hits().deal(enemy, Damage.physical(4000));

        assertThat(tower.getKillCount()).isEqualTo(1);
        assertThat(tower.getDamageDealt()).isEqualTo(healthBefore);
    }

    @Test
    void aKilledEnemyIsLeftAtZeroHealthRatherThanNegative() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.context, 0, 0);
        EnemyMob enemy = EnemyFixtures.plainMob(this.context, 10, 3);

        tower.parts().hits().deal(enemy, Damage.physical(4000));

        assertThat(enemy.getHealth()).isZero();
    }

    @Test
    void damageDealtAgainstAResistantEnemyMatchesTheHealthItActuallyLost() {
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.none());
        EnemyMob armored = EnemyFixtures.liveMob(this.context,
                EnemyFixtures.simpleDefinition("armored").withHealthAndPrice(1000, 3).withArmor(50f));
        long healthBefore = armored.getHealth();

        tower.parts().hits().deal(armored, Damage.physical(4000));

        long healthLost = healthBefore - armored.getHealth();
        assertThat(healthLost).isLessThan(4000);
        assertThat(tower.getDamageDealt()).isEqualTo(healthLost);
    }

    @Test
    void multipleHitsAccumulateDamageDealt() {
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.none());
        EnemyMob enemy = EnemyFixtures.plainMob(this.context, 1000, 3);

        tower.parts().hits().deal(enemy, Damage.physical(1000));
        tower.parts().hits().deal(enemy, Damage.physical(500));

        assertThat(tower.getDamageDealt()).isEqualTo(1500);
        assertThat(tower.getKillCount()).isZero();
    }

    @Test
    void choosingAnOfferedNodeSpendsItsPriceAndAppliesItsStatBonus() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 40)
                .withModifiers(TowerModifiers.damagePercent(0.5f).plus(TowerFixtures.percent(TowerStat.RANGE, 0.25f)));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(node));
        int base = tower.parts().published().stats().damage();

        boolean chosen = tower.buyUpgrade(node);

        assertThat(chosen).isTrue();
        assertThat(this.context.economy().getCredits()).isEqualTo(60);
        assertThat(tower.parts().published().stats().damage()).isEqualTo((int) (base * 1.5f));
        assertThat(tower.upgrades().owned()).containsExactly(node);
    }

    @Test
    void buyingANodeTwiceIsRejected() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode first = UpgradeNode.of("first", "Veteran", 10)
                .withModifiers(TowerModifiers.damagePercent(0.2f).plus(TowerFixtures.percent(TowerStat.RANGE, 0.2f)));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(first));
        tower.buyUpgrade(first);

        boolean chosenAgain = tower.buyUpgrade(first);

        assertThat(chosenAgain).isFalse();
        assertThat(this.context.economy().getCredits()).isEqualTo(90);
        assertThat(tower.upgrades().owned()).containsExactly(first);
    }

    @Test
    void buyingAClustersOtherMemberIsRejectedAndSpendsNothing() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode chosen = UpgradeNode.of("chosen", "Chosen", 10);
        UpgradeNode rival = UpgradeNode.of("rival", "Rival", 10);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0,
                UpgradeTree.of(chosen, rival).withCluster(UpgradeCluster.of("Pick", chosen, rival)));
        tower.buyUpgrade(chosen);

        boolean boughtRival = tower.buyUpgrade(rival);

        assertThat(boughtRival).isFalse();
        assertThat(this.context.economy().getCredits()).isEqualTo(90);
    }

    @Test
    void buyingANodeNotInThisTowersOwnTreeIsRejected() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode offered = UpgradeNode.of("offered", "Veteran", 10)
                .withModifiers(TowerModifiers.damagePercent(0.2f).plus(TowerFixtures.percent(TowerStat.RANGE, 0.2f)));
        UpgradeNode foreign = UpgradeNode.of("foreign", "Not mine", 10)
                .withModifiers(TowerModifiers.damagePercent(0.2f).plus(TowerFixtures.percent(TowerStat.RANGE, 0.2f)));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(offered));

        boolean chosen = tower.buyUpgrade(foreign);

        assertThat(chosen).isFalse();
        assertThat(tower.upgrades().owned()).isEmpty();
    }

    @Test
    void buyingAnUnaffordableNodeIsRejectedAndSpendsNothing() {
        this.context.economy().startEconomy(5, 5);
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 40)
                .withModifiers(TowerModifiers.damagePercent(0.2f).plus(TowerFixtures.percent(TowerStat.RANGE, 0.2f)));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(node));

        boolean chosen = tower.buyUpgrade(node);

        assertThat(chosen).isFalse();
        assertThat(this.context.economy().getCredits()).isEqualTo(5);
        assertThat(tower.upgrades().owned()).isEmpty();
    }

    @Test
    void aBoughtNodeComposesWithAReceivedBuff() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 10)
                .withModifiers(TowerModifiers.damagePercent(0.2f).plus(TowerFixtures.percent(TowerStat.RANGE, 0.2f)));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(node));
        int base = tower.parts().published().stats().damage();
        this.context.towers().add(tower);
        TowerFixtures.buffed(tower, this.context, TowerModifiers.damagePercent(0.3f));

        tower.buyUpgrade(node);

        assertThat(tower.parts().published().stats().damage()).isEqualTo((int) (base * (1f + 0.2f + 0.3f)));
    }

    @Test
    void aBoughtNodesAttackSpeedRaisesTheRate() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode node = UpgradeNode.of("overclock", "Overclock", 10)
                .withModifiers(TowerModifiers.attackSpeed(0.5f));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(node));

        tower.buyUpgrade(node);

        assertThat(tower.parts().published().stats().attackRate()).isEqualTo(1.5);
    }

    @Test
    void buyingANodeBeforeTheTowerHasItsTiersXpIsRejectedAndSpendsNothing() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 10).inTier(1)
                .withModifiers(TowerModifiers.damagePercent(0.2f).plus(TowerFixtures.percent(TowerStat.RANGE, 0.2f)));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(node).withTiers(FREE_AT_150));

        boolean chosen = tower.buyUpgrade(node);

        assertThat(chosen).isFalse();
        assertThat(this.context.economy().getCredits()).isEqualTo(100);
        assertThat(tower.upgrades().owned()).isEmpty();
    }

    @Test
    void aNodeBecomesBuyableTheMomentTheTowerEarnsItsTiersXp() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 10).inTier(1);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(node).withTiers(FREE_AT_150));
        tower.earnXp(149);
        boolean atOneShort = tower.buyUpgrade(node);
        tower.earnXp(1);

        boolean atThreshold = tower.buyUpgrade(node);

        assertThat(atOneShort).isFalse();
        assertThat(atThreshold).isTrue();
    }

    @Test
    void switchingAClusterPickRefundsWhatCameAfterTheOldMemberButNotTheMember() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode old = UpgradeNode.of("old", "Old", 20);
        UpgradeNode next = UpgradeNode.of("next", "Next", 20);
        UpgradeNode follow = UpgradeNode.of("follow", "Follow", 40).after(old);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0,
                UpgradeTree.of(old, next, follow).withCluster(UpgradeCluster.of("Pick", old, next)));
        tower.buyUpgrade(old);
        tower.buyUpgrade(follow);
        WorldFixtures.passAWave(this.context);

        boolean switched = tower.switchTo(next);

        assertThat(switched).isTrue();
        assertThat(tower.upgrades().owned()).containsExactly(next);
        assertThat(this.context.economy().getCredits()).isEqualTo(100 - 20 - 40 + Math.round(40 * SellRefund.SHARE));
    }

    @Test
    void aSwitchAndADowngradeWaitWhileAWaveIsOut() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode old = UpgradeNode.of("old", "Old", 20);
        UpgradeNode next = UpgradeNode.of("next", "Next", 20);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0,
                UpgradeTree.of(old, next).withCluster(UpgradeCluster.of("Pick", old, next)));
        tower.buyUpgrade(old);
        this.context.waves().announce(0);

        boolean switched = tower.switchTo(next);
        boolean downgraded = tower.downgrade(old);

        assertThat(switched).isFalse();
        assertThat(downgraded).isFalse();
        assertThat(tower.upgrades().owned()).containsExactly(old);
        assertThat(this.context.economy().getCredits()).isEqualTo(80);
    }

    @Test
    void aSwitchAndADowngradeAreRefusedOnceTheLevelIsOver() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode old = UpgradeNode.of("old", "Old", 20);
        UpgradeNode next = UpgradeNode.of("next", "Next", 20);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0,
                UpgradeTree.of(old, next).withCluster(UpgradeCluster.of("Pick", old, next)));
        tower.buyUpgrade(old);
        WorldFixtures.passAWave(this.context);
        this.context.economy().close();

        boolean switched = tower.switchTo(next);
        boolean downgraded = tower.downgrade(old);

        assertThat(switched).isFalse();
        assertThat(downgraded).isFalse();
        assertThat(tower.upgrades().owned()).containsExactly(old);
    }

    @Test
    void neitherAHitNorAnEffectLandsOnceTheTowerHasBeenCleanedUp() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.context, 0, 0);
        EnemyMob enemy = EnemyFixtures.plainMob(this.context, 10, 3);

        tower.doCleanup();
        tower.parts().hits().deal(enemy, Damage.physical(4000));
        tower.parts().hits().apply(enemy, sink -> Effect.dazed(20, sink));

        assertThat(enemy.isDead()).isFalse();
        assertThat(enemy.activeEffectKinds()).isEmpty();
        assertThat(tower.getDamageDealt()).isZero();
        assertThat(tower.getKillCount()).isZero();
    }

    @Test
    void aBountyBonusNodeToppedUpCreditsWithoutDoublingScoreOnAKill() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 10)
                .withModifiers(TowerModifiers.bounty(0.5f));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(node));
        tower.buyUpgrade(node);
        int creditsAfterBuying = this.context.economy().getCredits();
        int scoreBefore = this.context.economy().getScore();
        EnemyMob enemy = EnemyFixtures.plainMob(this.context, 1, 20);

        tower.parts().hits().deal(enemy, Damage.physical(4000));

        // base kill bounty (20 credits, 20 score) plus 50% bonus credits (10) - no extra score
        assertThat(this.context.economy().getCredits()).isEqualTo(creditsAfterBuying + 20 + 10);
        assertThat(this.context.economy().getScore()).isEqualTo(scoreBefore + 20);
    }

    @Test
    void dealDamageRollsACriticalHitWhenTheRandomRollIsBelowCritChance() {
        GameWorld alwaysCrits = WorldFixtures.newWorld(() -> 0.0);
        alwaysCrits.economy().startEconomy(100, 5);
        UpgradeNode node = UpgradeNode.of("precision", "Precision", 10)
                .withModifiers(TowerModifiers.critChance(0.5f));
        ComposedTower<FakeTower> tower = FakeTower.offering(alwaysCrits, 0, 0, UpgradeTree.of(node));
        tower.buyUpgrade(node);
        EnemyMob enemy = EnemyFixtures.plainMob(alwaysCrits, 100000, 3);

        tower.parts().hits().deal(enemy, Damage.physical(1000));

        assertThat(tower.getDamageDealt()).isEqualTo(Math.round(1000 * AttackProfile.DEFAULT_CRIT_MULTIPLIER));
    }

    @Test
    void dealDamageDoesNotRollACriticalHitWhenTheRandomRollIsAboveCritChance() {
        GameWorld neverCrits = WorldFixtures.newWorld(() -> 0.99);
        neverCrits.economy().startEconomy(100, 5);
        UpgradeNode node = UpgradeNode.of("precision", "Precision", 10)
                .withModifiers(TowerModifiers.critChance(0.5f));
        ComposedTower<FakeTower> tower = FakeTower.offering(neverCrits, 0, 0, UpgradeTree.of(node));
        tower.buyUpgrade(node);
        EnemyMob enemy = EnemyFixtures.plainMob(neverCrits, 100000, 3);

        tower.parts().hits().deal(enemy, Damage.physical(1000));

        assertThat(tower.getDamageDealt()).isEqualTo(1000);
    }

    @Test
    void aTowerWithNoCritChanceNeverRollsACriticalHitEvenWithAnAlwaysSucceedingRandomSource() {
        GameWorld alwaysCrits = WorldFixtures.newWorld(() -> 0.0);
        ComposedTower<FakeTower> tower = FakeTower.offering(alwaysCrits, 0, 0, UpgradeTree.none());
        EnemyMob enemy = EnemyFixtures.plainMob(alwaysCrits, 100000, 3);

        tower.parts().hits().deal(enemy, Damage.physical(1000));

        assertThat(tower.getDamageDealt()).isEqualTo(1000);
    }

    @Test
    void burningAloneDoesNotDoubleTheCritChance() {
        // roll lands strictly between the tower's 20% chance and a doubled 40%
        GameWorld world = WorldFixtures.newWorld(() -> 0.3);
        world.economy().startEconomy(100, 5);
        UpgradeNode node = UpgradeNode.of("precision", "Precision", 10)
                .withModifiers(TowerModifiers.critChance(0.2f));
        ComposedTower<FakeTower> tower = FakeTower.offering(world, 0, 0, UpgradeTree.of(node));
        tower.buyUpgrade(node);
        EnemyMob burning = EnemyFixtures.plainMob(world, 100000, 3);
        burning.applyEffect(Effect.burn(Damage.magic(1), DamageSink.none()));

        tower.parts().hits().deal(burning, Damage.physical(1000));

        assertThat(tower.getDamageDealt()).isEqualTo(1000);
    }

    @Test
    void aDamageOverTimeTickNeverCritsEvenWhenEveryRollWouldSucceed() {
        GameWorld alwaysCrits = WorldFixtures.newWorld(() -> 0.0);
        alwaysCrits.economy().startEconomy(100, 5);
        UpgradeNode node = UpgradeNode.of("precision", "Precision", 10)
                .withModifiers(TowerModifiers.critChance(1f));
        ComposedTower<FakeTower> tower = FakeTower.offering(alwaysCrits, 0, 0, UpgradeTree.of(node));
        tower.buyUpgrade(node);
        EnemyMob enemy = EnemyFixtures.plainMob(alwaysCrits, 100000, 3);

        boolean critical = tower.parts().hits().dealPeriodic(enemy, Damage.magic(1000));

        assertThat(critical).isFalse();
        assertThat(tower.getDamageDealt()).isEqualTo(1000);
    }

    @Test
    void aTiersBonusIsHeldFromTheXpThatOpensItAndSellingPaysNothingForIt() {
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 10).inTier(1);
        UpgradeTree tree = UpgradeTree.of(node).withTiers(List.of(UpgradeTier.open(),
                UpgradeTier.gated(150).withBonus(TowerModifiers.range(1f))));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, tree);
        this.context.towers().add(tower);
        float base = tower.parts().published().stats().range();
        int sellBare = tower.getSellPrice();
        tower.earnXp(149);
        float oneShort = tower.parts().published().stats().range();

        tower.earnXp(1);

        assertThat(oneShort).isEqualTo(base);
        assertThat(tower.parts().published().stats().range()).isEqualTo(base + 1f);
        assertThat(tower.getSellPrice()).isEqualTo(sellBare);
    }

    @Test
    void aBonusThatGrowsWithFocusIsInThePublishedStatsAsTheFocusStandsAndNoHitAddsItAgain() {
        this.context.economy().startEconomy(100, 5);
        UpgradeNode focused = UpgradeNode.of("focused", "Focused", 1).withHitBonus(HitBonus.per(
                new HitScaling.PerFocus(TowerTerm.STEADY_AIM, 0), HitAdjustment.critChance(0.1f)
                        .plus(HitAdjustment.range(0.5f))));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(List.of(focused)));
        tower.buyUpgrade(focused);
        TowerStats unfocused = tower.parts().published().stats();

        tower.parts().published().holdFocus(3);
        TowerStats built = tower.parts().published().stats();
        HitAdjustment onAHit = tower.parts().arming().adjustment(EnemyFixtures.plainMob(this.context, 50, 3), HitKind.DIRECT,
                tower.parts().published().stats(), 3);
        tower.parts().published().holdFocus(1);
        TowerStats faded = tower.parts().published().stats();

        assertThat(built.critChance()).isCloseTo(unfocused.critChance() + 0.3f, within(1e-6f));
        assertThat(built.range()).isCloseTo(unfocused.range() + 1.5f, within(1e-6f));
        assertThat(faded.critChance()).isCloseTo(unfocused.critChance() + 0.1f, within(1e-6f));
        assertThat(onAHit).isEqualTo(HitAdjustment.none());
    }

    @Test
    void aFreeTiersOwnNodeIsNeverBoughtOrOwnedSoNoSaveStoresIt() {
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 10).inTier(1);
        UpgradeTree tree = UpgradeTree.of(node).withTiers(List.of(UpgradeTier.open(),
                UpgradeTier.gated(150).withBonus(TowerModifiers.range(1f))));
        this.context.economy().startEconomy(100, 5);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, tree);
        this.context.towers().add(tower);
        UpgradeNode granted = tree.tierNodeOf(1).orElseThrow();
        tower.earnXp(150);
        int credits = this.context.economy().state().credits();

        boolean bought = tower.buyUpgrade(granted) || tower.buyPath(granted);

        assertThat(bought).isFalse();
        assertThat(tower.upgrades().owned()).isEmpty();
        assertThat(this.context.economy().state().credits()).isEqualTo(credits);
        assertThat(tree.isHeld(granted, tower.experience().xp(), tower.upgrades())).isTrue();
    }

    @Test
    void aFreeTiersPerkActsFromTheXpThatOpensItWithoutBeingOwned() {
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 10).inTier(1);
        UpgradeTree tree = UpgradeTree.of(node).withTiers(List.of(UpgradeTier.open(),
                UpgradeTier.gated(150).withPerk("Mark", Proc.onHit(new ProcPayload.ApplyStacks(StackingDebuff.SUNDERED, 2)))));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, tree);
        this.context.towers().add(tower);
        EnemyMob before = EnemyFixtures.plainMob(this.context, 50, 3);
        tower.parts().arming().report(before, HitKind.DIRECT, false);
        EnemyMob after = EnemyFixtures.plainMob(this.context, 50, 3);

        tower.earnXp(150);
        tower.parts().arming().report(after, HitKind.DIRECT, false);

        assertThat(before.effectStacks(EffectKind.SUNDERED)).isZero();
        assertThat(after.effectStacks(EffectKind.SUNDERED)).isEqualTo(2);
        assertThat(tower.upgrades().owned()).isEmpty();
        assertThat(tree.isGranted(tree.tierNodeOf(1).orElseThrow())).isTrue();
    }

    /** A tower whose tier I, free at 150 XP, brings a Bolt ability through its mechanic catalogue. */
    private ComposedTower<FakeTower> withBoltOnTierOne(int x) {
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 10).inTier(1);
        UpgradeTree tree = UpgradeTree.of(node).withTiers(List.of(UpgradeTier.open(),
                UpgradeTier.gated(150).withMechanics()));
        MechanicCatalogue<Mechanic> mechanics = MechanicCatalogue.of(
                entry(UpgradeTree.tierNodeId(1), () -> FakeAbilityMechanic.costing("Bolt", 2)));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, x, 0, tree, mechanics);
        this.context.towers().add(tower);
        return tower;
    }

    @Test
    void aFreeTiersMechanicActsOnlyOnceItsXpOpensTheTier() {
        ComposedTower<FakeTower> tower = this.withBoltOnTierOne(0);
        tower.earnXp(149);
        List<AbilityState> oneShort = tower.abilities();

        tower.earnXp(1);

        assertThat(oneShort).isEmpty();
        assertThat(tower.abilities()).extracting(state -> state.term().title()).containsExactly("Bolt");
        assertThat(tower.upgrades().owned()).isEmpty();
    }

    @Test
    void aFreeTiersMechanicIsRenewedWithTheOthersAndNotDropped() {
        ComposedTower<FakeTower> tower = this.withBoltOnTierOne(0);
        tower.earnXp(150);
        AbilityUnits fresh = AbilityFills.of(tower.abilities().getFirst());
        tower.kind().earn(AbilityUnits.of(0.5f));

        tower.endWave();

        assertThat(tower.abilities()).extracting(AbilityFills::of).containsExactly(fresh);
    }

    @Test
    void aLoadedGameHoldsAFreeTiersMechanicOnceFromItsXpWithoutSavingTheTiersNode() {
        ComposedTower<FakeTower> built = this.withBoltOnTierOne(0);
        built.earnXp(150);
        ComposedTower<FakeTower> loaded = this.withBoltOnTierOne(1);

        loaded.restore(built.record().tally(), built.record().use());
        loaded.beginTick(10);

        assertThat(built.upgrades().owned()).isEmpty();
        assertThat(loaded.abilities()).extracting(state -> state.term().title()).containsExactly("Bolt");
    }

    @Test
    void aFreeTiersNodeSaysWhatItsMechanicsAdd() {
        ComposedTower<FakeTower> tower = this.withBoltOnTierOne(0);

        NodeWords words = tower.wordsOf(tower.upgradeTree().tierNodeOf(1).orElseThrow());

        assertThat(words.sentences()).extracting(TermText::plain).containsExactly("gives Bolt");
    }

    /** A tower whose tier 0 brings a Bolt ability through its mechanic catalogue, with a node in tier I at 150 XP. */
    private ComposedTower<FakeTower> withBoltOnTierZero(int x) {
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 10).inTier(1);
        UpgradeTree tree = UpgradeTree.of(node).withTiers(List.of(UpgradeTier.open().withMechanics(),
                UpgradeTier.gated(150)));
        MechanicCatalogue<Mechanic> mechanics = MechanicCatalogue.of(
                entry(UpgradeTree.tierNodeId(0), () -> FakeAbilityMechanic.costing("Bolt", 2)));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, x, 0, tree, mechanics);
        this.context.towers().add(tower);
        return tower;
    }

    @Test
    void aTowerHoldsItsTierZerosMechanicFromTheMomentItIsBuiltWithoutOwningIt() {
        ComposedTower<FakeTower> tower = this.withBoltOnTierZero(0);

        List<AbilityState> held = tower.abilities();

        assertThat(held).extracting(state -> state.term().title()).containsExactly("Bolt");
        assertThat(tower.upgrades().owned()).isEmpty();
    }

    @Test
    void aLoadedTowerHoldsItsTierZerosMechanicBesideTheTiersItsXpOpened() {
        ComposedTower<FakeTower> built = this.withBoltOnTierZero(0);
        built.earnXp(150);
        ComposedTower<FakeTower> loaded = this.withBoltOnTierZero(1);

        loaded.restore(built.record().tally(), built.record().use());

        assertThat(loaded.abilities()).extracting(state -> state.term().title()).containsExactly("Bolt");
    }

    /** A tower on {@code tiers}, with one node in tier I so that tier counts. */
    private ComposedTower<FakeTower> onTiers(int x, List<UpgradeTier> tiers) {
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 10).inTier(1);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, x, 0, UpgradeTree.of(node).withTiers(tiers));
        this.context.towers().add(tower);
        return tower;
    }

    private HitAdjustment onAHit(ComposedTower<FakeTower> tower) {
        return tower.parts().arming().adjustment(EnemyFixtures.plainMob(this.context, 50, 3), HitKind.DIRECT,
                tower.parts().published().stats());
    }

    @Test
    void aTierZerosHitBonusReachesTheShotOfATowerJustBuilt() {
        HitAdjustment bonus = HitAdjustment.damage(0.5f);
        ComposedTower<FakeTower> tower = this.onTiers(0, List.of(
                UpgradeTier.open().withHitBonus(HitBonus.per(new HitScaling.Once(), bonus)), UpgradeTier.gated(150)));

        HitAdjustment adjustment = this.onAHit(tower);

        assertThat(adjustment).isEqualTo(bonus);
        assertThat(tower.upgrades().owned()).isEmpty();
    }

    @Test
    void aTiersHitBonusReachesTheShotOnlyFromTheXpThatOpensIt() {
        HitAdjustment bonus = HitAdjustment.damage(0.5f);
        ComposedTower<FakeTower> tower = this.onTiers(0, List.of(UpgradeTier.open(),
                UpgradeTier.gated(150).withHitBonus(HitBonus.per(new HitScaling.Once(), bonus))));
        tower.earnXp(149);
        HitAdjustment oneShort = this.onAHit(tower);

        tower.earnXp(1);

        assertThat(oneShort).isEqualTo(HitAdjustment.none());
        assertThat(this.onAHit(tower)).isEqualTo(bonus);
    }

    @Test
    void aLoadedTowerHoldsTheHitBonusOfTheTiersItsXpOpened() {
        HitAdjustment bonus = HitAdjustment.damage(0.5f);
        List<UpgradeTier> tiers = List.of(UpgradeTier.open(),
                UpgradeTier.gated(150).withHitBonus(HitBonus.per(new HitScaling.Once(), bonus)));
        ComposedTower<FakeTower> built = this.onTiers(0, tiers);
        built.earnXp(150);
        ComposedTower<FakeTower> loaded = this.onTiers(1, tiers);

        loaded.restore(built.record().tally(), built.record().use());

        assertThat(this.onAHit(loaded)).isEqualTo(bonus);
    }

    @Test
    void aTierZerosHitBonusThatGrowsWithFocusIsInThePublishedStatsAsTheFocusStands() {
        ComposedTower<FakeTower> tower = this.onTiers(0, List.of(UpgradeTier.open().withHitBonus(HitBonus.per(
                new HitScaling.PerFocus(TowerTerm.STEADY_AIM, 0), HitAdjustment.critChance(0.1f))),
                UpgradeTier.gated(150)));
        TowerStats unfocused = tower.parts().published().stats();

        tower.parts().published().holdFocus(3);

        assertThat(tower.parts().published().stats().critChance())
                .isCloseTo(unfocused.critChance() + 0.3f, within(1e-6f));
        assertThat(tower.parts().arming().adjustment(EnemyFixtures.plainMob(this.context, 50, 3), HitKind.DIRECT,
                tower.parts().published().stats(), 3)).isEqualTo(HitAdjustment.none());
    }

    @Test
    void theInfoPanelShowsATiersBonusApartFromTheStatsBase() {
        UpgradeNode node = UpgradeNode.of("veteran", "Veteran", 10).inTier(1);
        UpgradeTree tree = UpgradeTree.of(node).withTiers(List.of(UpgradeTier.open(),
                UpgradeTier.gated(150).withBonus(TowerModifiers.range(1f))));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, tree);
        this.context.towers().add(tower);
        tower.earnXp(150);

        TowerStatLine range = tower.inspect().stats().getFirst();

        assertThat(range.stat()).isEqualTo(TowerStat.RANGE);
        assertThat(range.base()).isEqualTo(tower.baseRange());
        assertThat(range.current()).isEqualTo(tower.baseRange() + 1f);
        assertThat(range.breakdown().added()).extracting(part -> part.source().plain())
                .containsExactly(UpgradeTier.nameOf(1));
    }

    @Test
    void inspectReportsEachStatAsAuthoredAndAsItIsNow() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.context, 0, 0);
        this.context.towers().add(tower);

        TowerFixtures.buffed(tower, this.context, TowerFixtures.percent(TowerStat.RANGE, 0.2f));

        TowerInspection inspection = tower.inspect();
        assertThat(inspection.stats().getFirst().stat()).isEqualTo(TowerStat.RANGE);
        assertThat(inspection.stats().getFirst().base()).isEqualTo(SniperTower.RANGE);
        assertThat(inspection.stats().getFirst().current()).isEqualTo(tower.parts().published().stats().range());
        assertThat(inspection.stats().getFirst().breakdown().added()).extracting(part -> part.source().mentions())
                .containsExactly(List.of(TowerTerm.LIT));
        assertThat(tower.parts().published().stats().range()).isGreaterThan(SniperTower.RANGE);
        assertThat(inspection.auras()).isEqualTo(1);
    }

    @Test
    void inspectCountsKillsAndTheDamageThatLanded() {
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.none());

        tower.parts().hits().deal(EnemyFixtures.plainMob(this.context, 1, 1), Damage.physical(1_000_000));

        assertThat(tower.inspect().feats().kills()).isEqualTo(1);
        assertThat(tower.inspect().feats().damageDealt()).isEqualTo(tower.getDamageDealt()).isPositive();
    }

    @Test
    void aNodeNotYetOwnedPreviewsTheRowItMovesOnTheLastingStats() {
        UpgradeNode range = UpgradeNode.of("test.range", "Range", 1).withModifiers(TowerModifiers.range(1f));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(List.of(range)));
        this.context.towers().add(tower);

        UpgradeBonus bonus = tower.wordsOf(range).stats().getFirst();

        assertThat(bonus.stat()).isEqualTo(TowerStat.RANGE);
        assertThat(bonus.row()).isEqualTo(TowerStat.RANGE);
        assertThat(bonus.preview()).hasValueSatisfying(preview -> {
            assertThat(preview.before()).isEqualTo(tower.parts().published().stats().range());
            assertThat(preview.after()).isGreaterThan(preview.before());
        });
    }

    @Test
    void aNodeThatSwitchesAClusterPreviewsTheRowWithoutThePickItReplaces() {
        UpgradeNode near = UpgradeNode.of("test.near", "Near", 1).withModifiers(TowerModifiers.range(1f));
        UpgradeNode far = UpgradeNode.of("test.far", "Far", 1).withModifiers(TowerModifiers.range(2f));
        UpgradeTree tree = UpgradeTree.of(List.of(near, far)).withCluster(UpgradeCluster.of("Reach", near, far));
        ComposedTower<FakeTower> switching = FakeTower.offering(this.context, 0, 0, tree);
        ComposedTower<FakeTower> farOnly = FakeTower.offering(this.context, 0, 0, tree);
        this.context.towers().add(switching);
        this.context.towers().add(farOnly);
        UpgradePaths.buy(switching, this.context, near.displayName());
        UpgradePaths.buy(farOnly, this.context, far.displayName());

        UpgradeBonus bonus = switching.wordsOf(far).stats().getFirst();

        assertThat(bonus.preview()).hasValueSatisfying(preview -> {
            assertThat(preview.before()).isEqualTo(switching.parts().published().stats().range());
            assertThat(preview.after()).isEqualTo(farOnly.parts().published().stats().range());
        });
    }

    @Test
    void aPassiveTowerReportsNoDamageNoCadenceAndNoCritChance() {
        Tower beacon = TowerFixtures.tower(TowerFactory.Type.BEACON, this.context, 0, 0);

        assertThat(beacon.inspect().stats()).extracting(TowerStatLine::stat)
                .doesNotContain(TowerStatRow.PHYSICAL_DAMAGE, TowerStatRow.MAGIC_DAMAGE, TowerStatRow.FIRE_RATE,
                        TowerStatRow.PHYSICAL_DPS, TowerStatRow.MAGIC_DPS, TowerStat.CRIT_CHANCE);
    }

    @Test
    void dealDamageReturnsWhetherTheHitWasCriticalMatchingTheDamageItLanded() {
        GameWorld alwaysCrits = WorldFixtures.newWorld(() -> 0.0);
        alwaysCrits.economy().startEconomy(100, 5);
        UpgradeNode node = UpgradeNode.of("precision", "Precision", 10)
                .withModifiers(TowerModifiers.critChance(0.5f));
        ComposedTower<FakeTower> crittingTower = FakeTower.offering(alwaysCrits, 0, 0, UpgradeTree.of(node));
        crittingTower.buyUpgrade(node);
        EnemyMob crittingTarget = EnemyFixtures.plainMob(alwaysCrits, 100000, 3);

        boolean wasCritical = crittingTower.parts().hits().deal(crittingTarget, Damage.physical(1000));

        assertThat(wasCritical).isTrue();

        GameWorld neverCrits = WorldFixtures.newWorld(() -> 0.99);
        neverCrits.economy().startEconomy(100, 5);
        ComposedTower<FakeTower> nonCrittingTower = FakeTower.offering(neverCrits, 0, 0, UpgradeTree.of(node));
        nonCrittingTower.buyUpgrade(node);
        EnemyMob nonCrittingTarget = EnemyFixtures.plainMob(neverCrits, 100000, 3);

        boolean wasNotCritical = nonCrittingTower.parts().hits().deal(nonCrittingTarget, Damage.physical(1000));

        assertThat(wasNotCritical).isFalse();
    }

    @Test
    void aBurningTargetAgainstATowerWithNoCritChanceStillNeverCrits() {
        GameWorld alwaysCrits = WorldFixtures.newWorld(() -> 0.0);
        ComposedTower<FakeTower> tower = FakeTower.offering(alwaysCrits, 0, 0, UpgradeTree.none());
        EnemyMob burning = EnemyFixtures.plainMob(alwaysCrits, 100000, 3);
        burning.applyEffect(Effect.burn(Damage.magic(1), DamageSink.none()));

        tower.parts().hits().deal(burning, Damage.physical(1000));

        assertThat(tower.getDamageDealt()).isEqualTo(1000);
    }

    @Test
    void everyHitATowerDealsCarriesItsOwnOriginAndNoOtherTowersOne() {
        ComposedTower<SniperTower> first = TowerFixtures.sniper(this.context, 1, 1);
        ComposedTower<SniperTower> second = TowerFixtures.sniper(this.context, 2, 2);
        FakeEnemyMob target = FakeEnemyMob.at(0, 0);

        first.parts().hits().deal(target, Damage.physical(1));
        first.parts().hits().dealPeriodic(target, Damage.physical(1));
        second.parts().hits().deal(target, Damage.physical(1));

        List<AttackOrigin> origins = target.attackers().stream().map(AttackProfile::origin).toList();
        assertThat(origins.get(0)).isSameAs(origins.get(1)).isNotSameAs(AttackOrigin.none());
        assertThat(origins.get(2)).isNotSameAs(origins.get(0)).isNotSameAs(AttackOrigin.none());
    }

    @Test
    void damageAbsorbedByAShieldCountsTowardDamageDealtButNotAKill() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.context, 0, 0);
        EnemyMob enemy = EnemyFixtures.plainMob(this.context, 50, 3);
        enemy.applyEffect(Effect.shield(5000f, 100, DamageSink.none()));

        tower.parts().hits().deal(enemy, Damage.physical(3000), AttackProfile.none());

        assertThat(tower.getDamageDealt()).isEqualTo(3000);
        assertThat(tower.getKillCount()).isZero();
        assertThat(enemy.getHealth()).isEqualTo(5000);
    }

    @Test
    void aStatusAnEveryNthShotProcGrantsIsInThatShotsStats() {
        Proc everySecond = Proc.everyNthShot(2, new ProcPayload.GrantStatus(
                TowerStatus.nextShots(TowerTerm.FOURTH_SHOT, 1, TowerModifiers.critChance(0.5f))));
        ComposedTower<FakeTower> tower = FakeTower.bornWith(this.context, 0, 0, List.of(everySecond));

        TowerStats first = tower.parts().arming().beginShot();
        TowerStats second = tower.parts().arming().beginShot();

        assertThat(first.critChance()).isZero();
        assertThat(second.critChance()).isEqualTo(0.5f);
        assertThat(tower.parts().published().stats().critChance()).isZero();
    }

    @Test
    void aTowerThatDealsMagicReportsItsDamageRowAsMagic() {
        UpgradeNode arcane = UpgradeNode.of("arcane", "Arcane", 10)
                .withCapability(TowerCapability.MAGIC_DAMAGE);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(arcane));
        StatTerm before = tower.inspect().stats().get(1).stat();

        UpgradePaths.buy(tower, this.context, arcane.displayName());

        assertThat(before).isEqualTo(TowerStatRow.PHYSICAL_DAMAGE);
        assertThat(tower.inspect().stats().get(1).stat()).isEqualTo(TowerStatRow.MAGIC_DAMAGE);
    }

    @Test
    void anOnHitProcThatAppliesStacksPutsThemOnTheEnemyHit() {
        ComposedTower<FakeTower> tower = FakeTower.bornWith(this.context, 0, 0, List.of(Proc.onHit(new ProcPayload.ApplyStacks(StackingDebuff.SUNDERED, 2))));
        EnemyMob target = EnemyFixtures.plainMob(this.context, 50, 3);

        tower.parts().arming().report(target, HitKind.DIRECT, false);

        assertThat(target.effectStacks(EffectKind.SUNDERED)).isEqualTo(2);
    }

    @Test
    void aTowerWithNoBonusesAdjustsNothing() {
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.none());

        HitAdjustment adjustment = tower.parts().arming().adjustment(EnemyFixtures.plainMob(this.context, 50, 3),
                HitKind.DIRECT, tower.parts().published().stats());

        assertThat(adjustment).isSameAs(HitAdjustment.none());
    }

    @Test
    void aTierThatXpOpensBetweenTwoTurnsIsStampedAsARiseAtTheSecond() {
        UpgradeNode node = UpgradeNode.of("n", "N", 5).inTier(1);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(node).withTiers(FREE_AT_150));
        tower.beginTick(10);
        tower.earnXp(150);

        TierRise before = tower.tierRise();
        tower.beginTick(11);

        assertThat(before).isEqualTo(TierRise.none());
        assertThat(tower.tierRise()).isEqualTo(new TierRise(0, 1, 11));
    }

    /** A tower whose tier I, free at 60 XP, gives range and a Mark perk, under an empty tier at 500 XP. */
    private ComposedTower<FakeTower> underAnEmptyTier() {
        UpgradeNode node = UpgradeNode.of("n", "N", 5).inTier(1);
        UpgradeTree tree = UpgradeTree.of(node).withTiers(List.of(UpgradeTier.open(),
                UpgradeTier.gated(60).withBonus(TowerModifiers.range(1f))
                        .withPerk("Mark", Proc.onHit(new ProcPayload.ApplyStacks(StackingDebuff.SUNDERED, 2))),
                UpgradeTier.gated(500)));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, tree);
        this.context.towers().add(tower);
        tower.earnXp(60);
        return tower;
    }

    @Test
    void openingATierThatGivesNothingChangesNoShot() {
        ComposedTower<FakeTower> tower = this.underAnEmptyTier();
        TowerStats before = tower.parts().arming().beginShot();
        List<Proc> armed = tower.parts().arming().procs();

        tower.earnXp(440);

        assertThat(tower.upgradeTree().tiersEarned(tower.experience().xp())).isEqualTo(2);
        assertThat(tower.parts().arming().beginShot()).isSameAs(before);
        assertThat(tower.parts().arming().procs()).isSameAs(armed);
    }

    @Test
    void openingATierThatGivesNothingRaisesItsTierRise() {
        ComposedTower<FakeTower> tower = this.underAnEmptyTier();
        tower.beginTick(10);
        tower.earnXp(440);

        tower.beginTick(11);

        assertThat(tower.tierRise()).isEqualTo(new TierRise(1, 2, 11));
    }

    @Test
    void aTowerWhoseTierIsAlreadyOpenAtItsFirstTurnHasNotRisen() {
        UpgradeNode node = UpgradeNode.of("n", "N", 5).inTier(1);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.of(node).withTiers(FREE_AT_150));
        tower.earnXp(150);

        tower.beginTick(10);

        assertThat(tower.tierRise()).isEqualTo(TierRise.none());
    }

    @Test
    void aTowerPlacedInPlayCountsItsTicksFromItsFirstTurnUntilTheWindowCloses() {
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, UpgradeTree.none());

        OptionalInt before = tower.ticksSincePlaced(10, 5);
        tower.beginTick(10);
        tower.beginTick(11);

        assertThat(before).isEmpty();
        assertThat(tower.ticksSincePlaced(13, 5)).hasValue(3);
        assertThat(tower.ticksSincePlaced(16, 5)).isEmpty();
    }

    @Test
    void aTowerASaveBroughtBackWasNotPlacedNow() {
        ComposedTower<FakeTower> built = FakeTower.offering(this.context, 0, 0, UpgradeTree.none());
        ComposedTower<FakeTower> loaded = FakeTower.offering(this.context, 1, 0, UpgradeTree.none());

        loaded.restore(built.record().tally(), built.record().use());
        loaded.beginTick(10);

        assertThat(loaded.ticksSincePlaced(11, 5)).isEmpty();
    }
}
