package td.tower;

import org.junit.jupiter.api.Test;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.Rank;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.FakeTower;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.stat.DisruptionAura;
import td.stat.StatModifiers;
import td.tower.beacon.BeaconMechanic;
import td.tower.beacon.BeaconTower;
import td.tower.beacon.BreakthroughMechanic;
import td.tower.beacon.DaylightMechanic;
import td.tower.beacon.GlareMechanic;
import td.tower.beacon.HeadStartMechanic;
import td.tower.beacon.KinshipMechanic;
import td.tower.beacon.LanternMechanic;
import td.tower.beacon.LastLightMechanic;
import td.tower.beacon.MentorMechanic;
import td.tower.beacon.PrismMechanic;
import td.tower.beacon.RevealedEnemy;
import td.tower.beacon.RingleaderMechanic;
import td.tower.beacon.SearchlightMechanic;
import td.tower.beacon.SpotlightPick;
import td.tower.beacon.WatchmanMechanic;
import td.tower.sniper.SniperTower;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

class BeaconTowerTest {

    private final GameWorld context = WorldFixtures.newWorld();

    private static final UpgradeNode LANTERN = UpgradeNode.of("test.lantern", "Lantern", 1);
    private static final UpgradeNode SEARCHLIGHT = UpgradeNode.of("test.searchlight", "Searchlight", 1);
    private static final UpgradeNode LAST_LIGHT = UpgradeNode.of("test.last_light", "Last Light", 1);
    private static final UpgradeNode RINGLEADER = UpgradeNode.of("test.ringleader", "Ringleader", 1);
    private static final UpgradeNode BREAKTHROUGH = UpgradeNode.of("test.breakthrough", "Breakthrough", 1);
    private static final UpgradeNode DAYLIGHT = UpgradeNode.of("test.daylight", "Daylight", 1);
    private static final UpgradeNode GLARE = UpgradeNode.of("test.glare", "Glare", 1);
    private static final UpgradeNode PRISM = UpgradeNode.of("test.prism", "Prism", 1);
    private static final UpgradeNode WATCHMAN = UpgradeNode.of("test.watchman", "Watchman", 1);
    /** A range a test gives a Sniper, so which reaches furthest is the test's own. */
    private static final UpgradeNode LONG_BARREL = UpgradeNode.of("test.long_barrel", "Long Barrel", 1)
            .withModifiers(TowerModifiers.range(2f));
    private static final UpgradeNode LONGEST_BARREL = UpgradeNode.of("test.longest_barrel", "Longest Barrel", 1)
            .withModifiers(TowerModifiers.range(6f));
    /** Tiers II and III open mechanics of their own, as a Beacon's do. */
    private static final List<UpgradeTier> TIERS = List.of(UpgradeTier.open(), UpgradeTier.gated(60),
            UpgradeTier.gated(120).withMechanics(), UpgradeTier.gated(200).withMechanics(), UpgradeTier.gated(500));
    private static final MechanicCatalogue<BeaconMechanic> MECHANICS = MechanicCatalogue.of(
            entry(LANTERN.id(), LanternMechanic::new),
            entry(UpgradeTree.tierNodeId(3), HeadStartMechanic::new),
            entry(SEARCHLIGHT.id(), SearchlightMechanic::new),
            entry(LAST_LIGHT.id(), LastLightMechanic::new),
            entry(RINGLEADER.id(), RingleaderMechanic::new),
            entry(BREAKTHROUGH.id(), BreakthroughMechanic::new),
            entry(DAYLIGHT.id(), DaylightMechanic::new),
            entry(GLARE.id(), GlareMechanic::new),
            entry(PRISM.id(), PrismMechanic::new),
            entry(WATCHMAN.id(), WatchmanMechanic::new));

    /** A Beacon with its Lantern and {@code nodes}, at the corner and among the towers. */
    private ComposedTower<BeaconTower> beaconWith(UpgradeNode... nodes) {
        return this.beaconAt(0, 0, nodes);
    }

    private ComposedTower<BeaconTower> beaconAt(int x, int y, UpgradeNode... nodes) {
        return beaconOn(this.context, x, y, nodes);
    }

    /** A Beacon with its Lantern and {@code nodes} at cell {@code x}, {@code y} of {@code world}, among its towers. */
    private static ComposedTower<BeaconTower> beaconOn(GameWorld world, int x, int y, UpgradeNode... nodes) {
        List<UpgradeNode> owned = Stream.concat(Stream.of(LANTERN), Stream.of(nodes)).toList();
        ComposedTower<BeaconTower> beacon = TowerFixtures.beaconOwning(world, x, y, UpgradeTree.of(TIERS, owned,
                List.of()), MECHANICS);
        world.towers().add(beacon);
        return beacon;
    }

    private <T extends Tower> T place(T tower) {
        this.context.towers().add(tower);
        return tower;
    }

    private float outside() {
        return 3 * BeaconTower.RANGE * this.context.getBoard().scale();
    }

    private void enemies(EnemyMob... enemies) {
        this.context.enemies().setEnemies(enemies);
    }

    @Test
    void aTowerInTheLightTakesLessJamThanOneOutsideIt() {
        this.beaconWith();
        ComposedTower<SniperTower> lit = this.place(TowerFixtures.sniper(this.context, 0, 0));
        ComposedTower<SniperTower> dark = this.place(TowerFixtures.sniper(this.context, (int) this.outside(), 0));
        DisruptionAura jammer = new DisruptionAura(0.625f, 0.4f, 0.2f);
        this.context.disruptions().add(lit.getX(), lit.getY(), jammer, 32f);
        this.context.disruptions().add(dark.getX(), dark.getY(), jammer, 32f);

        lit.beginTick(1);
        dark.beginTick(1);

        assertThat(dark.parts().published().stats().attackRate()).isLessThan(1.0);
        assertThat(lit.parts().published().stats().attackRate()).isGreaterThan(dark.parts().published().stats().attackRate());
    }

    @Test
    void twoLightsOverATowerStack() {
        ComposedTower<BeaconTower> first = this.beaconWith();
        ComposedTower<SniperTower> lit = this.place(TowerFixtures.sniper(this.context, 0, 0));
        float underOne = lit.parts().published().stats().value(TowerStat.DISRUPTION_TAKEN);

        this.beaconAt(0, 0);

        assertThat(underOne).isEqualTo(first.kind().light().get(TowerStat.DISRUPTION_TAKEN).multiply());
        assertThat(lit.parts().published().stats().value(TowerStat.DISRUPTION_TAKEN)).isCloseTo(underOne * underOne, within(1e-6f));
    }

    @Test
    void aBeaconNeverLightsAnotherBeacon() {
        ComposedTower<BeaconTower> first = this.beaconWith();
        ComposedTower<BeaconTower> second = this.beaconAt(0, 0);

        assertThat(first.buffFor(second)).isEqualTo(StatModifiers.none());
    }

    @Test
    void aBeaconWithNoNodeBoughtIsLitByItsOwnLight() {
        UpgradeTree tree = UpgradeTree.of(List.of(UpgradeTier.open().withMechanics()), List.of(), List.of());
        MechanicCatalogue<BeaconMechanic> lantern = MechanicCatalogue.of(entry(UpgradeTree.tierNodeId(0),
                LanternMechanic::new));

        ComposedTower<BeaconTower> beacon = this.place(TowerFixtures.beaconOwning(this.context, 0, 0, tree, lantern));

        assertThat(beacon.kind().litTowers()).containsExactly(beacon);
        assertThat(beacon.parts().published().stats().value(TowerStat.DISRUPTION_TAKEN)).isLessThan(1f);
    }

    @Test
    void litTowersAreItselfAndTheOthersWhoseCentreIsInTheLightInTheOrderBuilt() {
        ComposedTower<BeaconTower> beacon = this.beaconWith();
        Tower near = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, (int) this.outside(), 0));
        this.beaconAt(0, 0);
        Tower later = this.place(TowerFixtures.tower(TowerFactory.Type.BURST, this.context, 0, 0));

        assertThat(beacon.kind().litTowers()).containsExactly(beacon, near, later);
    }

    @Test
    void afterAWaveEndsATowerHasWhatTheLightGivesItThoughTheBeaconWasJammed() {
        ComposedTower<SniperTower> builtFirst = this.place(TowerFixtures.sniper(this.context, 2, 0));
        ComposedTower<BeaconTower> beacon = this.beaconWith();
        this.context.disruptions().add(beacon.getX(), beacon.getY(), new DisruptionAura(0.5f, 0f, 1f),
                this.context.getBoard().scale());
        beacon.beginTick(1);
        this.context.towers().recalculateAllStats();
        StatModifiers<TowerStat> whileJammed = builtFirst.parts().published().stats().received();

        this.context.towers().endWave();

        assertThat(whileJammed).isEqualTo(StatModifiers.none());
        assertThat(builtFirst.parts().published().stats().received()).isEqualTo(beacon.kind().light());
    }

    @Test
    void aLightWhoseReachGrowsAsItLightsAgainReachesATowerBuiltBeforeItAtOnce() {
        ComposedTower<SniperTower> builtFirst = this.place(TowerFixtures.sniper(this.context, 2, 0));
        ComposedTower<BeaconTower> beacon = this.beaconWith();
        this.context.disruptions().add(beacon.getX(), beacon.getY(), new DisruptionAura(1f, 0f, 0.7f),
                this.context.getBoard().scale());
        this.context.towerFreezes().blackouts().putOut(1, 0, 0, 1);
        beacon.beginTick(1);
        this.context.towers().lightChanged();

        beacon.beginTick(2);
        this.context.towers().lightChanged();

        assertThat(builtFirst.parts().published().stats().received()).isEqualTo(beacon.kind().light());
    }

    @Test
    void anEmitterThatOpensATierByXpReachesTheTowersItBuffsAtOnce() {
        UpgradeTree tree = UpgradeTree.of(List.of(UpgradeTier.open(), UpgradeTier.gated(60).withBonus(TowerModifiers.range(1f))),
                List.of(LANTERN), List.of());
        ComposedTower<BeaconTower> beacon = this.place(TowerFixtures.beaconOwning(this.context, 0, 0, tree, MECHANICS));
        ComposedTower<SniperTower> beyond = this.place(TowerFixtures.sniper(this.context, 3, 0));
        StatModifiers<TowerStat> before = beyond.parts().published().stats().received();

        beacon.earnXp(60);

        assertThat(before).isEqualTo(StatModifiers.none());
        assertThat(beyond.parts().published().stats().received()).isEqualTo(beacon.kind().light());
    }

    @Test
    void sellingTheBeaconTakesItsLightAway() {
        this.context.economy().startEconomy(100, 5);
        ComposedTower<SniperTower> lit = this.place(TowerFixtures.sniper(this.context, 0, 0));
        ComposedTower<BeaconTower> beacon = this.beaconAt(0, 0);

        this.context.towers().sell(beacon);

        assertThat(lit.parts().published().stats().value(TowerStat.DISRUPTION_TAKEN)).isEqualTo(1f);
    }

    @Test
    void theLightRevealsEveryEnemyInsideForItsRevealTimeAndNoneOutside() {
        ComposedTower<BeaconTower> beacon = this.beaconWith();
        FakeEnemyMob inside = FakeEnemyMob.ghostAt(0, 0);
        FakeEnemyMob beyond = FakeEnemyMob.ghostAt(this.outside(), 0);
        this.enemies(inside, beyond);

        beacon.doTick(1);

        assertThat(inside.appliedEffects()).filteredOn(effect -> effect.kind() == EffectKind.REVEALED)
                .extracting(Effect::authoredDurationTicks)
                .containsExactly(Math.round(beacon.parts().published().stats().value(TowerStat.REVEAL_TIME)));
        assertThat(beyond.appliedEffects()).isEmpty();
        assertThat(beacon.kind().reveals()).extracting(RevealedEnemy::enemy).containsExactly(inside);
    }
    @Test
    void theSpotlightHoldsItsEnemyUntilItLeavesTheLightThenPicksAgain() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(LAST_LIGHT);
        FakeEnemyMob first = FakeEnemyMob.at(0, 0).withDistanceToExit(100);
        FakeEnemyMob second = FakeEnemyMob.at(0, 0).withDistanceToExit(200);
        this.enemies(first, second);
        beacon.doTick(1);
        second.withDistanceToExit(50);

        beacon.doTick(2);
        EnemyMob heldWhileInside = beacon.kind().heldEnemy().orElseThrow();
        first.moveTo(this.outside(), 0);
        beacon.doTick(3);

        assertThat(heldWhileInside).isSameAs(first);
        assertThat(beacon.kind().heldEnemy()).containsSame(second);
        assertThat(second.hasEffect(EffectKind.PRIORITY)).isTrue();
    }

    @Test
    void theSearchlightHoldsTheHighestRankThenTheMostHealth() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(SEARCHLIGHT);
        FakeEnemyMob grunt = FakeEnemyMob.at(0, 0).withHealth(900);
        FakeEnemyMob weakElite = FakeEnemyMob.at(0, 0).ranked(Rank.ELITE).withHealth(100);
        FakeEnemyMob strongElite = FakeEnemyMob.at(0, 0).ranked(Rank.ELITE).withHealth(200);
        this.enemies(grunt, weakElite, strongElite);

        beacon.doTick(1);

        assertThat(beacon.kind().heldEnemy()).containsSame(strongElite);
    }

    @Test
    void theRingleaderHoldsAnEnemyThatLeadsItsAlliesBeforeThePack() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(RINGLEADER);
        FakeEnemyMob leader = FakeEnemyMob.at(this.context.getBoard().scale(), 0).leading();
        this.enemies(FakeEnemyMob.at(0, 0), FakeEnemyMob.at(0, 0), leader);

        beacon.doTick(1);

        assertThat(beacon.kind().heldEnemy()).containsSame(leader);
    }

    @Test
    void withoutASpotlightTheLightHoldsNoOne() {
        ComposedTower<BeaconTower> beacon = this.beaconWith();
        FakeEnemyMob enemy = FakeEnemyMob.at(0, 0);
        this.enemies(enemy);

        beacon.doTick(1);

        assertThat(beacon.kind().heldEnemy()).isEmpty();
        assertThat(enemy.hasEffect(EffectKind.PRIORITY)).isFalse();
    }

    @Test
    void theSpotlightPickIsTheOneBought() {
        assertThat(this.beaconWith().kind().spotlightPick()).isEqualTo(SpotlightPick.NONE);
        assertThat(this.beaconWith(SEARCHLIGHT).kind().spotlightPick()).isEqualTo(SpotlightPick.SEARCHLIGHT);
        assertThat(this.beaconWith(LAST_LIGHT).kind().spotlightPick()).isEqualTo(SpotlightPick.LAST_LIGHT);
        assertThat(this.beaconWith(RINGLEADER).kind().spotlightPick()).isEqualTo(SpotlightPick.RINGLEADER);
    }

    @Test
    void glareExposesEveryEnemyInTheLight() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(GLARE);
        FakeEnemyMob inside = FakeEnemyMob.at(0, 0);
        FakeEnemyMob beyond = FakeEnemyMob.at(this.outside(), 0);
        this.enemies(inside, beyond);

        beacon.doTick(1);

        assertThat(inside.hasEffect(EffectKind.EXPOSED)).isTrue();
        assertThat(beyond.hasEffect(EffectKind.EXPOSED)).isFalse();
    }

    @Test
    void daylightLaysItsLightOnTheWorldForEnemiesToRead() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(DAYLIGHT);

        beacon.doTick(1);

        assertThat(this.context.daylight().covers(0, 0)).isTrue();
        assertThat(this.context.daylight().covers(this.outside(), 0)).isFalse();
    }

    @Test
    void aLightWithoutDaylightLaysNone() {
        ComposedTower<BeaconTower> beacon = this.beaconWith();

        beacon.doTick(1);

        assertThat(this.context.daylight().covers(0, 0)).isFalse();
    }

    @Test
    void prismCarriesOneMarkForEachLitTowerTypeHoweverManyAreLit() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(PRISM);
        this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        this.place(TowerFixtures.tower(TowerFactory.Type.MORTAR, this.context, 0, 0));
        this.place(TowerFixtures.tower(TowerFactory.Type.BURST, this.context, 0, 0));
        FakeEnemyMob inside = FakeEnemyMob.at(0, 0);
        this.enemies(inside);

        beacon.doTick(1);
        beacon.doTick(2);

        assertThat(beacon.kind().prismMarks()).containsExactly(PrismMark.SUNDER, PrismMark.CRACK, PrismMark.VULNERABLE);
        assertThat(inside.effectStacks(EffectKind.SUNDERED)).isEqualTo(PrismMark.SUNDER.stacks());
        assertThat(inside.hasEffect(EffectKind.CRACKED)).isTrue();
        assertThat(inside.hasEffect(EffectKind.VULNERABLE)).isTrue();
    }

    @Test
    void prismLeavesEachMarkItsOwnStacksAndATollOnlyAsTheEnemyEnters() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(PRISM);
        Stream.of(TowerFactory.Type.values()).filter(type -> type != TowerFactory.Type.BEACON)
                .forEach(type -> this.place(TowerFixtures.tower(type, this.context, 0, 0)));
        FakeEnemyMob inside = FakeEnemyMob.at(0, 0);
        this.enemies(inside);

        for (int tick = 1; tick <= 3; tick++) {
            beacon.doTick(tick);
        }

        assertThat(beacon.kind().prismMarks()).containsExactlyInAnyOrder(PrismMark.values());
        assertThat(Stream.of(PrismMark.values())).allSatisfy(mark -> assertThat(inside.effectStacks(
                (EffectKind) mark.term())).as(mark.name()).isEqualTo(mark.stacks()));
    }

    @Test
    void prismAddsItsStackOnTopOfWhatAnEnemyEnteringCarriesOnceAndNotEveryTick() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(PRISM);
        this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        FakeEnemyMob enemy = FakeEnemyMob.at(0, 0);
        enemy.applyEffect(Effect.sundered(2));
        this.enemies(enemy);

        beacon.doTick(1);
        beacon.doTick(2);

        assertThat(enemy.effectStacks(EffectKind.SUNDERED)).isEqualTo(2 + PrismMark.SUNDER.stacks());
    }

    @Test
    void eachLightAnEnemyEntersAddsItsOwnStack() {
        ComposedTower<BeaconTower> first = this.beaconWith(PRISM);
        ComposedTower<BeaconTower> second = this.beaconAt(0, 0, PRISM);
        this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        FakeEnemyMob enemy = FakeEnemyMob.at(0, 0);
        this.enemies(enemy);

        first.doTick(1);
        second.doTick(1);

        assertThat(enemy.effectStacks(EffectKind.SUNDERED)).isEqualTo(2 * PrismMark.SUNDER.stacks());
    }

    @Test
    void withoutPrismTheLightCarriesNoMark() {
        ComposedTower<BeaconTower> beacon = this.beaconWith();
        this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));

        assertThat(beacon.kind().prismMarks()).isEmpty();
    }

    @Test
    void breakthroughTeachesEveryOtherLitTowerWhenOneOpensATier() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(BREAKTHROUGH);
        Tower opener = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        Tower other = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        Tower dark = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, (int) this.outside(), 0));
        this.context.playtestRules().setUpgradeGatesIgnored(false);
        opener.beginTick(1);
        opener.earnXp(opener.upgradeTree().tiers().get(1).xp());
        opener.beginTick(2);

        beacon.doTick(2);
        beacon.doTick(3);

        assertThat(other.experience().xp()).isEqualTo(BreakthroughMechanic.XP);
        assertThat(dark.experience().xp()).isZero();
        assertThat(opener.experience().xp()).isEqualTo(opener.upgradeTree().tiers().get(1).xp());
    }

    @Test
    void anEmptyTierSetsOffNoBreakthrough() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(BREAKTHROUGH);
        UpgradeTree tree = UpgradeTree.of(UpgradeNode.of("n", "N", 5).inTier(1)).withTiers(List.of(UpgradeTier.open(),
                UpgradeTier.gated(60).withBonus(TowerModifiers.range(1f)), UpgradeTier.gated(500)));
        Tower opener = this.place(FakeTower.offering(this.context, 0, 0, tree));
        Tower other = this.place(FakeTower.offering(this.context, 0, 0, UpgradeTree.none()));
        this.context.playtestRules().setUpgradeGatesIgnored(false);
        opener.earnXp(60);
        opener.beginTick(1);
        opener.earnXp(440);
        opener.beginTick(2);

        beacon.doTick(2);
        beacon.doTick(3);

        assertThat(opener.tierRise()).isEqualTo(new TierRise(1, 2, 2));
        assertThat(other.experience().xp()).isZero();
    }

    @Test
    void mentorMarksTheLitTowerWithTheLeastXp() {
        ComposedTower<BeaconTower> beacon = this.place(TowerFixtures.beaconBringing(this.context, 0, 0, MentorMechanic::new));
        Tower veteran = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        Tower novice = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        veteran.earnXp(50);
        beacon.earnXp(50);

        assertThat(beacon.xpBonusFor(novice)).isEqualTo(MentorMechanic.XP);
        assertThat(beacon.xpBonusFor(veteran)).isZero();
    }

    @Test
    void kinshipAndMentorAddUpForTheApprentice() {
        UpgradeNode lessons = UpgradeNode.of("test.lessons", "Lessons", 1);
        ComposedTower<BeaconTower> beacon = this.place(TowerFixtures.beaconOwning(this.context, 0, 0,
                UpgradeTree.of(lessons), MechanicCatalogue.of(entry(lessons.id(), KinshipMechanic::new),
                        entry(lessons.id(), MentorMechanic::new))));
        Tower veteran = this.place(TowerFixtures.tower(TowerFactory.Type.BURST, this.context, 0, 0));
        Tower novice = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        veteran.earnXp(50);
        beacon.earnXp(50);
        int otherTypes = List.of(TowerFactory.Type.BEACON, TowerFactory.Type.BURST).size();

        float bonus = beacon.xpBonusFor(novice);

        assertThat(bonus).isEqualTo(KinshipMechanic.xpFor(otherTypes) + MentorMechanic.XP);
    }

    @Test
    void kinshipCountsTheOtherTowerTypesInTheLight() {
        ComposedTower<BeaconTower> beacon = this.place(TowerFixtures.beaconBringing(this.context, 0, 0, KinshipMechanic::new));
        Tower sniper = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        this.place(TowerFixtures.tower(TowerFactory.Type.BURST, this.context, 0, 0));
        this.place(TowerFixtures.tower(TowerFactory.Type.MORTAR, this.context, 0, 0));
        this.place(TowerFixtures.tower(TowerFactory.Type.MORTAR, this.context, (int) this.outside(), 0));

        assertThat(beacon.xpBonusFor(sniper)).isEqualTo(KinshipMechanic.xpFor(3));
    }

    @Test
    void aLitTowerCarriesLitAndAJammedOneJammedAfterIt() {
        this.beaconWith();
        Tower jammed = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        this.context.disruptions().add(jammed.getX(), jammed.getY(), new DisruptionAura(0.625f, 0.4f, 0.2f), 32f);
        jammed.beginTick(1);

        assertThat(jammed.liveReadout().conditions()).extracting(TowerBuffState::term)
                .containsExactly(TowerTerm.LIT, TowerTerm.JAMMED);
    }

    @Test
    void aBeaconAppliesItsRevealToEnemiesAndLitToTowers() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(GLARE);

        assertThat(beacon.applies()).extracting(AppliedEffect::term)
                .containsExactly(EffectKind.REVEALED, TowerTerm.LIT, EffectKind.EXPOSED);
    }

    @Test
    void aTierTheXpFloorOpensTeachesNoOneSoBuildingTowersFarmsNothing() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(BREAKTHROUGH);
        beacon.earnXp(beacon.upgradeTree().tiers().get(3).xp());
        Tower resident = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        beacon.doTick(1);
        Tower built = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));

        beacon.doTick(2);
        beacon.doTick(3);

        assertThat(built.experience().xp()).isEqualTo(HeadStartMechanic.XP);
        assertThat(resident.experience().xp()).isEqualTo(HeadStartMechanic.XP);
    }

    @Test
    void aLitTowerUnderTheXpFloorIsLiftedToItOnceAndAnotherOutsideTheLightIsNot() {
        ComposedTower<BeaconTower> beacon = this.beaconWith();
        beacon.earnXp(beacon.upgradeTree().tiers().get(3).xp());
        Tower built = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));
        Tower dark = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, (int) this.outside(), 0));

        beacon.doTick(1);
        beacon.doTick(2);

        assertThat(built.experience().xp()).isEqualTo(HeadStartMechanic.XP);
        assertThat(dark.experience().xp()).isZero();
    }

    @Test
    void revealedOutlastsTheLightByTheLanternsTimeAndBothAfterglows() {
        int afterglow = 7;
        int longerAfterglow = 11;
        UpgradeNode afterglowNode = UpgradeNode.of("test.afterglow", "Afterglow", 1)
                .withModifiers(TowerModifiers.revealTime(afterglow));
        List<UpgradeTier> tiers = List.of(UpgradeTier.open(), UpgradeTier.gated(60), UpgradeTier.gated(120),
                UpgradeTier.gated(200), UpgradeTier.gated(350).withBonus(TowerModifiers.revealTime(longerAfterglow)));
        ComposedTower<BeaconTower> bare = this.beaconAt((int) this.outside(), 0);
        ComposedTower<BeaconTower> beacon = this.place(TowerFixtures.beaconOwning(this.context, 0, 0,
                UpgradeTree.of(tiers, List.of(LANTERN, afterglowNode), List.of()), MECHANICS));
        beacon.earnXp(350);
        FakeEnemyMob inside = FakeEnemyMob.ghostAt(0, 0);
        this.enemies(inside);

        beacon.doTick(1);

        float lantern = bare.parts().published().stats().value(TowerStat.REVEAL_TIME);
        assertThat(inside.appliedEffects()).filteredOn(effect -> effect.kind() == EffectKind.REVEALED)
                .extracting(Effect::authoredDurationTicks)
                .containsExactly(Math.round(lantern) + afterglow + longerAfterglow);
    }

    @Test
    void theWatchmanKeepsItsTowerWhileAnEnemyThatHidesStandsInItsRangeRevealedOrNotThenLetsGo() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob ghost = EnemyFixtures.plainMob(world, 100, 1);
        ghost.applyEffect(Effect.invisible(Integer.MAX_VALUE, DamageSink.none()));
        int column = (int) (ghost.getX() / BoardFixtures.SCALE);
        int row = (int) (ghost.getY() / BoardFixtures.SCALE);
        ComposedTower<SniperTower> sniper = TowerFixtures.sniperBuying(world, column, row + 2, LONGEST_BARREL);
        world.towers().add(sniper);
        ComposedTower<BeaconTower> beacon = beaconOn(world, column, row + 4, WATCHMAN);
        List<Optional<Tower>> watchedEachTick = new ArrayList<>();
        int ticks = Math.round(3 * TickRate.TICKS_PER_SECOND);

        for (int t = 1; t <= ticks; t++) {
            EnemyFixtures.tickEnemies(world, t, t);
            beacon.doTick(t);
            watchedEachTick.add(beacon.kind().watchedTower());
        }
        boolean shownWhileWatched = !ghost.isHidden();
        world.enemies().remove(ghost);
        beacon.doTick(ticks + 1);

        assertThat(watchedEachTick).allSatisfy(watched -> assertThat(watched).containsSame(sniper));
        assertThat(shownWhileWatched).isTrue();
        assertThat(beacon.kind().watchedTower()).isEmpty();
    }

    @Test
    void theWatchmanRestsOnTheLitTowerThatAimsAndReachesFurthestNeverOneOutsideTheLight() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(WATCHMAN);
        this.place(TowerFixtures.sniper(this.context, 1, 0));
        ComposedTower<SniperTower> farthest = this.place(TowerFixtures.sniperBuying(this.context, 1, 1, LONG_BARREL));
        ComposedTower<SniperTower> dark = this.place(TowerFixtures.sniperBuying(this.context, (int) this.outside(), 0,
                LONGEST_BARREL));
        FakeEnemyMob ghost = FakeEnemyMob.ghostAt(beacon.getX(), beacon.getY());
        FakeEnemyMob ghostInTheDark = FakeEnemyMob.ghostAt(dark.getX(), dark.getY());
        this.enemies(ghost, ghostInTheDark);

        beacon.doTick(1);

        assertThat(beacon.kind().watchedTower()).containsSame(farthest);
        assertThat(ghostInTheDark.hasEffect(EffectKind.REVEALED)).isFalse();
    }

    @Test
    void theWatchmanHoldsItsTowerAgainstOneThatReachesFurtherUntilItsTowerLeavesTheLight() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(WATCHMAN);
        ComposedTower<SniperTower> first = this.place(TowerFixtures.sniperBuying(this.context, 1, 0, LONG_BARREL));
        this.enemies(FakeEnemyMob.ghostAt(beacon.getX(), beacon.getY()));
        beacon.doTick(1);
        ComposedTower<SniperTower> further = this.place(TowerFixtures.sniperBuying(this.context, 1, 1,
                LONGEST_BARREL));
        beacon.doTick(2);
        Optional<Tower> heldAgainstAFurtherOne = beacon.kind().watchedTower();
        this.context.towers().sell(first);

        beacon.doTick(3);

        assertThat(heldAgainstAFurtherOne).containsSame(first);
        assertThat(beacon.kind().watchedTower()).containsSame(further);
    }

    @Test
    void theWatchmanNeverRestsOnALitTowerThatDoesNotAim() {
        ComposedTower<BeaconTower> beacon = this.beaconWith(WATCHMAN);
        ComposedTower<FakeTower> idle = this.place(FakeTower.offering(this.context, 1, 0, UpgradeTree.none()));
        this.enemies(FakeEnemyMob.ghostAt(idle.getX(), idle.getY()));

        beacon.doTick(1);

        assertThat(beacon.kind().watchedTower()).isEmpty();
    }
}
