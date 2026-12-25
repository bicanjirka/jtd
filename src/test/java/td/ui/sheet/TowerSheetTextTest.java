package td.ui.sheet;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.EffectKind;
import td.effect.StackingDebuff;
import td.fixtures.FakeAbilityMechanic;
import td.fixtures.FakeEnemyMob;
import td.fixtures.FakeTower;
import td.fixtures.MagazineFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.stat.DisruptionAura;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.HeldCount;
import td.tower.NodeProgress;
import td.tower.Tower;
import td.tower.TowerBuffState;
import td.tower.TowerFactory;
import td.tower.TowerModifiers;
import td.tower.TowerStat;
import td.tower.TowerStatRow;
import td.tower.TowerStatus;
import td.tower.TowerTerm;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityState;
import td.tower.ability.AbilityUnits;
import td.tower.ability.Cooldown;
import td.tower.beacon.LanternMechanic;
import td.tower.beacon.PrismMechanic;
import td.tower.mortar.CarpetBombingMechanic;
import td.tower.mortar.CoatedShellsMechanic;
import td.tower.mortar.Magazine;
import td.tower.mortar.MagazineView;
import td.tower.mortar.MortarMechanic;
import td.tower.mortar.MortarTower;
import td.tower.mortar.PayloadMechanic;
import td.tower.mortar.ShellKind;
import td.tower.mortar.ShellProfile;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitBonus;
import td.tower.proc.HitScaling;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.tower.scorcher.ScorcherTower;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.ui.render.GaugeReadout;
import td.ui.render.InfoSheet;
import td.ui.render.LoadedShell;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.SheetLine.Trend;
import td.ui.render.TitledIcon;
import td.world.GameHost;
import td.world.GameWorld;
import td.zone.ZoneKind;
import td.zone.ZonePulse;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static td.tower.upgrade.MechanicCatalogue.entry;

class TowerSheetTextTest {

    private static final UpgradeNode CARPET_BOMBING = UpgradeNode.of("test.carpet_bombing", "Carpet Bombing", 1);
    private static final UpgradeNode TAR = UpgradeNode.of("test.tar", "Tar", 1);
    private static final UpgradeNode NAPALM = UpgradeNode.of("test.napalm", "Napalm", 1);
    private static final UpgradeNode COATED_SHELLS = UpgradeNode.of("test.coated_shells", "Coated Shells", 1);
    private static final MechanicCatalogue<MortarMechanic> MORTAR_MECHANICS = MechanicCatalogue.of(
            entry(CARPET_BOMBING.id(), CarpetBombingMechanic::new),
            entry(TAR.id(), () -> new PayloadMechanic(ShellKind.TAR)),
            entry(NAPALM.id(), () -> new PayloadMechanic(ShellKind.NAPALM)),
            entry(COATED_SHELLS.id(), CoatedShellsMechanic::new));

    private final GameWorld world = WorldFixtures.newWorld();

    /** As the toolbar builds it: a tower in a throwaway world, never placed, at the live price. */
    private InfoSheet shopSheet(TowerFactory.Type type) {
        return TowerSheetText.shop(TowerFixtures.tower(type, new GameWorld(GameHost.noOp()), 0, 0).inspect()
                .withPrice(this.world.towers().priceOf(type)));
    }

    private Tower place(TowerFactory.Type type, int x, int y) {
        return this.place(TowerFixtures.tower(type, this.world, x, y));
    }

    private <T extends Tower> T place(T tower) {
        this.world.towers().add(tower);
        return tower;
    }

    /** A Mortar placed at the corner whose tree is {@code nodes}, every one bought, each bringing its mechanic. */
    private Tower mortarOwning(UpgradeNode... nodes) {
        return this.place(TowerFixtures.mortarOwning(this.world, 0, 0, UpgradeTree.of(nodes), MORTAR_MECHANICS));
    }

    private static List<String> labels(InfoSheet sheet) {
        return rows(sheet).stream().map(Row::label).toList();
    }

    private static List<Row> rows(InfoSheet sheet) {
        return sheet.lines().stream().filter(Row.class::isInstance).map(Row.class::cast).toList();
    }

    private static List<TitledIcon> group(InfoSheet sheet, String caption) {
        return sheet.lines().stream().filter(SheetLine.TermBand.class::isInstance).map(SheetLine.TermBand.class::cast)
                .flatMap(band -> band.groups().stream()).filter(group -> group.caption().equals(caption)).findFirst()
                .map(SheetLine.BandGroup::terms).orElse(List.of());
    }

    private static GaugeReadout.Meter xp(InfoSheet sheet) {
        return sheet.lines().stream().filter(SheetLine.Gauge.class::isInstance).map(SheetLine.Gauge.class::cast)
                .filter(gauge -> gauge.name().equals("XP")).map(gauge -> (GaugeReadout.Meter) gauge.readout()).findFirst()
                .orElseThrow();
    }

    private static SheetLine.Gauge gauge(List<SheetLine> lines) {
        return lines.stream().filter(SheetLine.Gauge.class::isInstance).map(SheetLine.Gauge.class::cast)
                .filter(gauge -> !gauge.name().equals("XP")).findFirst()
                .orElseThrow();
    }

    private static InfoSheet liveStatus(Tower tower) {
        return TowerSheetText.status(tower.inspect().withConditions(tower.liveReadout().conditions()));
    }

    private static Row row(InfoSheet sheet, String label) {
        return rows(sheet).stream().filter(row -> row.label().equals(label)).findFirst().orElseThrow();
    }

    @Test
    void theShopsFreeGroupNamesWhatTheTiersOwnNodesGiveAtEveryTierAndNothingAPaidNodeGives() {
        UpgradeNode paid = UpgradeNode.of("test.paid", "Paid", 1)
                .withProc(Proc.onHit(new ProcPayload.ApplyStacks(StackingDebuff.UNRAVELED, 1))).inTier(1);
        UpgradeTree tree = UpgradeTree.of(List.of(UpgradeTier.open().withMechanics(), UpgradeTier.gated(60),
                        UpgradeTier.gated(120).withPerk("Perk",
                                Proc.onHit(new ProcPayload.ApplyStacks(StackingDebuff.SUNDERED, 1))),
                        UpgradeTier.gated(200).withHitBonus(HitBonus.per(
                                new HitScaling.PerFocus(TowerTerm.STEADY_AIM, 0), HitAdjustment.critChance(0.1f))),
                        UpgradeTier.gated(UpgradeTier.TIER_FOUR_XP).withMechanics()),
                List.of(paid), List.of());
        MechanicCatalogue<MortarMechanic> mechanics = MechanicCatalogue.of(
                entry(UpgradeTree.tierNodeId(0), () -> new NamingMechanic(TowerTerm.SPLASH, Set.of(EffectKind.CRACKED))),
                entry(UpgradeTree.tierNodeId(4), () -> new NamingMechanic(TowerTerm.FLARE, Set.of())),
                entry(paid.id(), () -> new NamingMechanic(TowerTerm.BARRAGE, Set.of(EffectKind.BURN))));

        InfoSheet sheet = TowerSheetText.shop(
                TowerFixtures.mortarOn(new GameWorld(GameHost.noOp()), 0, 0, tree, mechanics).inspect());

        assertThat(namedIn(sheet, "Free"))
                .containsExactly(TowerTerm.SPLASH.title(), EffectKind.CRACKED.title(), EffectKind.SUNDERED.title(),
                        TowerTerm.STEADY_AIM.title(), TowerTerm.FLARE.title());
    }

    /** A mechanic whose words name {@code named} first and that applies {@code applied}. */
    private record NamingMechanic(Term named, Set<Term> applied) implements MortarMechanic {
        @Override
        public Set<Term> applies() {
            return this.applied;
        }

        @Override
        public TermText describe() {
            return TermText.of(this.named).plus(" and more");
        }
    }

    /** The titles of the terms the sheet's group under {@code caption} holds, in its order. */
    private static List<String> namedIn(InfoSheet sheet, String caption) {
        return group(sheet, caption).stream().map(TitledIcon::title).toList();
    }

    @Test
    void theShopShowsWhatTheNextCopyCostsWithTheCopiesAlreadyBuilt() {
        this.place(TowerFactory.Type.BURST, 0, 0);
        this.place(TowerFactory.Type.BURST, 1, 0);

        InfoSheet sheet = this.shopSheet(TowerFactory.Type.BURST);

        int nextCopy = this.world.towers().priceOf(TowerFactory.Type.BURST);
        assertThat(nextCopy).isGreaterThan(TowerFactory.Type.BURST.price);
        assertThat(((SheetLine.TowerHeader) sheet.lines().getFirst()).price()).isEqualTo("$" + nextCopy);
    }

    @Test
    void aTowerThatFiresShowsItsDpsAndOneThatCritsShowsItsCritDamage() {
        Tower sniper = TowerFixtures.sniperOwning(this.world, 0, 0,
                UpgradeTree.of(UpgradeNode.of("test.crit", "Crit", 1).withModifiers(TowerModifiers.critChance(0.1f))),
                MechanicCatalogue.empty());

        InfoSheet sheet = TowerSheetText.status(sniper.inspect());

        assertThat(labels(sheet)).contains("Fire rate", "DPS", "Crit chance", "Crit dmg");
    }

    @Test
    void aStatAReceivedBuffRaisesReadsBaseToCurrentInTheBetterColourAndTheBuffIsABuff() {
        Tower sniper = this.place(TowerFactory.Type.SNIPER, 0, 0);
        this.world.towers().add(FakeTower.giving(this.world, 1, 0, TowerModifiers.damagePercent(0.2f)));
        sniper.recalculateStats();

        InfoSheet sheet = liveStatus(sniper);

        assertThat(row(sheet, "Phys dmg")).extracting(Row::trend, Row::arrow)
                .containsExactly(Trend.BETTER, SheetLine.Arrow.UP);
        assertThat(row(sheet, "Fire rate").trend()).isEqualTo(Trend.NONE);
        assertThat(group(sheet, "Buffs")).hasSize(1);
    }

    @Test
    void whatPassesOverATowerNeverAddsAStatRow() {
        Tower burst = this.place(TowerFactory.Type.BURST, 0, 0);
        List<String> before = labels(liveStatus(burst));
        StatModifiers<TowerStat> everything = Stream.of(TowerStat.values())
                .map(stat -> StatModifiers.of(stat, StatModifier.flat(1f))).reduce(StatModifiers.none(), StatModifiers::plus);

        this.world.towers().add(FakeTower.giving(this.world, 1, 0, everything));
        burst.recalculateStats();

        assertThat(labels(liveStatus(burst))).isEqualTo(before);
    }

    @Test
    void aPrismBeaconsPaneListsTheMarksItsLightCarriesNow() {
        UpgradeNode lantern = UpgradeNode.of("test.lantern", "Lantern", 1);
        UpgradeNode prism = UpgradeNode.of("test.prism", "Prism", 1);
        Tower beacon = this.place(TowerFixtures.beaconOwning(this.world, 0, 0, UpgradeTree.of(lantern, prism),
                MechanicCatalogue.of(entry(lantern.id(), LanternMechanic::new), entry(prism.id(), PrismMechanic::new))));
        InfoSheet empty = TowerSheetText.status(TowerSheetText.liveInspection(beacon));
        this.place(TowerFactory.Type.SNIPER, 1, 0);

        InfoSheet lit = TowerSheetText.status(TowerSheetText.liveInspection(beacon));

        assertThat(group(empty, "Light carries")).isEmpty();
        assertThat(group(lit, "Light carries")).hasSize(1);
    }

    @Test
    void aJammedTowersStatusShowsADebuffAndTheLostRangeAndRateInTheWorseColour() {
        Tower sniper = this.place(TowerFactory.Type.SNIPER, 0, 0);
        this.world.disruptions().add(sniper.getX(), sniper.getY(), new DisruptionAura(0.625f, 0.3f, 0.2f), 32f);
        sniper.beginTick(0);

        InfoSheet sheet = liveStatus(sniper);

        assertThat(group(sheet, "Debuffs")).hasSize(1);
        assertThat(row(sheet, "Range")).extracting(Row::trend, Row::arrow)
                .containsExactly(Trend.WORSE, SheetLine.Arrow.DOWN);
        assertThat(row(sheet, "Fire rate")).extracting(Row::trend, Row::arrow)
                .containsExactly(Trend.WORSE, SheetLine.Arrow.DOWN);
        assertThat(row(sheet, "Phys dmg").trend()).isEqualTo(Trend.NONE);
    }

    @Test
    void theStatusCountsKillsAndDamageDealt() {
        ComposedTower<FakeTower> tower = FakeTower.offering(this.world, 0, 0, UpgradeTree.none());
        TowerFixtures.setKillCount(tower, 3);

        InfoSheet sheet = TowerSheetText.status(tower.inspect());

        assertThat(row(sheet, "Kills")).isEqualTo(Row.plain(Glyph.SKULL, "Kills", "3"));
        assertThat(row(sheet, "Damage").value()).isEqualTo("0");
    }

    @Test
    void theStatusShowsTheTowersTierAndItsXpTowardTheNextUntilNoneIsLeft() {
        ComposedTower<FakeTower> tower = FakeTower.offering(this.world, 0, 0, UpgradeTree.none()
                .withTiers(List.of(UpgradeTier.open(), UpgradeTier.gated(10), UpgradeTier.gated(40))));
        tower.earnXp(20);
        InfoSheet climbing = TowerSheetText.status(tower.inspect());
        tower.earnXp(20);
        InfoSheet top = TowerSheetText.status(tower.inspect());

        assertThat(((SheetLine.TowerHeader) climbing.lines().getFirst()).tier()).isEqualTo("Tier I");
        assertThat(xp(climbing)).isEqualTo(GaugeReadout.Meter.inTheLevelsVoice(0.5f, "20 / 40 to Tier II"));
        assertThat(((SheetLine.TowerHeader) top.lines().getFirst()).tier()).isEqualTo("Tier II");
        assertThat(xp(top).fill()).isEqualTo(1f);
    }

    @Test
    void aCountingNodeShowsItsProgress() {
        UpgradeNode counted = UpgradeNode.of("test.counted", "Counted", 1).withProc(Proc.everyNthShot(4,
                new ProcPayload.GrantStatus(TowerStatus.nextShots(TowerTerm.FOURTH_SHOT, 1, StatModifiers.none()))));
        Tower sniper = this.place(TowerFixtures.sniperBuying(this.world, 0, 0, counted));
        String id = counted.id();

        InfoSheet sheet = TowerSheetText.status(sniper.inspect().withProgress(List.of(new NodeProgress(id, 2, 4))));

        assertThat(row(sheet, counted.displayName()).value()).isEqualTo("2 / 4");
    }

    @Test
    void aCountShowsACellPerPlaceItsHeldUnitsInTheirFacesFrontFirstAndItsHoverHowManyOfHowMany() {
        Tower sniper = this.place(TowerFactory.Type.SNIPER, 0, 0);
        HeldCount count = HeldCount.of(TowerBuffState.of(TowerTerm.NEST, TermText.of("ready")),
                List.of(TowerTerm.HOLLOW_POINT, TowerTerm.SILVER_ROUND), 4);

        InfoSheet sheet = TowerSheetText.status(sniper.inspect().withCounts(List.of(count)));

        SheetLine.Gauge gauge = gauge(sheet.lines());
        GaugeReadout.Cells row = (GaugeReadout.Cells) gauge.readout();
        assertThat(row.places()).isEqualTo(4);
        assertThat(row.units()).containsExactly(TermLooks.faceOf(TowerTerm.HOLLOW_POINT),
                TermLooks.faceOf(TowerTerm.SILVER_ROUND));
        assertThat(row(gauge.tooltip().sheet(), "Holds").value()).isEqualTo("2 / 4");
    }

    @Test
    void anAbilityShowsHowFarItsBarIsTowardOneCastAndItsHoverHowFarTowardFull() {
        UpgradeNode bolt = UpgradeNode.of("test.bolt", "Bolt", 0);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.world, 0, 0, UpgradeTree.of(bolt),
                MechanicCatalogue.of(
                        entry(bolt.id(), () -> FakeAbilityMechanic.of(TowerTerm.HOLLOW_POINT, EffectKind.EXPOSED, 2))));
        this.world.economy().startEconomy(100, 5);
        tower.buyUpgrade(bolt);
        tower.kind().earn(AbilityUnits.of(0.25f));

        InfoSheet sheet = TowerSheetText.status(tower.inspect().withConditions(tower.liveReadout().conditions())
                .withProgress(tower.liveReadout().progress()).withAbilities(tower.abilities()));

        SheetLine.Gauge ability = gauge(sheet.lines());
        assertThat(ability.name()).isEqualTo(TowerTerm.HOLLOW_POINT.title());
        assertThat(((GaugeReadout.Meter) ability.readout()).says()).isEqualTo("1.2 / 2");
        assertThat(row(ability.tooltip().sheet(), EffectKind.EXPOSED.title()).value()).isEqualTo("1.2 / " + AbilityBar.CAPACITY);
    }

    @Test
    void aSpellOnItsCooldownSaysTheWholeSecondsLeftNeverFewerThanAreAndItsHoverTheLengthItWasCutTo() {
        Cooldown cooldown = new Cooldown(TowerTerm.HOLLOW_POINT, 600, TermText.of("each hit helps"));
        Tower sniper = this.place(TowerFactory.Type.SNIPER, 0, 0);

        SheetLine.Gauge running = gauge(TowerSheetText.status(sniper.inspect().withAbilities(
                List.of(new AbilityState.Cooling(cooldown, 500, 221, 0)))).lines());
        SheetLine.Gauge over = gauge(TowerSheetText.status(sniper.inspect().withAbilities(
                List.of(new AbilityState.Cooling(cooldown, 500, 0, 7)))).lines());

        assertThat(((GaugeReadout.Meter) running.readout()).says()).isEqualTo("in 12 s");
        assertThat(row(running.tooltip().sheet(), "Cooldown").value()).isEqualTo("30");
        assertThat(row(running.tooltip().sheet(), "This time").value()).isEqualTo("25");
        assertThat(((GaugeReadout.Meter) over.readout()).says()).isEqualTo("ready");
        assertThat(((GaugeReadout.Meter) over.readout()).fill()).isEqualTo(1f);
    }

    @Test
    void aScorchersBarShowsWhatItsTankHoldsNow() {
        ComposedTower<ScorcherTower> scorcher = this.place(TowerFixtures.scorcher(this.world, 3, 3));
        this.world.enemies().setEnemies(new FakeEnemyMob[]{FakeEnemyMob.at(scorcher.getX() + 10, scorcher.getY())});
        for (int tick = 1; tick <= 5; tick++) {
            scorcher.doTick(tick);
        }

        InfoSheet sheet = TowerSheetText.status(TowerSheetText.liveInspection(scorcher));

        GaugeReadout.Meter bar = (GaugeReadout.Meter) gauge(sheet.lines()).readout();
        assertThat(bar.fill()).isEqualTo(scorcher.kind().tank().share()).isStrictlyBetween(0f, 1f);
    }

    @Test
    void withCarpetBombingTheStripShowsTheSneakedNormalsAmongTheShellsTheNextFiringSends() {
        Tower mortar = this.mortarOwning(CARPET_BOMBING);
        MortarTower.loadMagazine(mortar, MagazineFixtures.frontedBy(ShellKind.HEAVY, ShellKind.HEAVY, ShellKind.HEAVY));

        InfoSheet sheet = TowerSheetText.status(TowerSheetText.liveInspection(mortar));

        SheetLine.Gauge gauge = gauge(sheet.lines());
        GaugeReadout.Shells row = gauge.shells().orElseThrow();
        List<SheetLine.MagazineSlot> sent = row.slots().subList(0, row.loading());
        List<SheetLine.MagazineSlot> sneaked = sent.stream().filter(slot -> !slot.fromMagazine()).toList();
        assertThat(sent).hasSizeGreaterThan(1);
        for (int i = 0; i < sent.size(); i++) {
            assertThat(sent.get(i).fromMagazine()).as("slot " + i).isEqualTo(i % 2 == 0);
            assertThat(sent.get(i).shell()).as("slot " + i).isEqualTo(i % 2 == 0 ? LoadedShell.HEAVY : LoadedShell.NORMAL);
        }
        assertThat(row.slots()).hasSize(row.loading() + Magazine.QUEUED);
        assertThat(row.slots().subList(row.loading(), row.slots().size())).allMatch(SheetLine.MagazineSlot::fromMagazine);
        assertThat(sneaked.getFirst().tooltip().orElseThrow().key())
                .isNotEqualTo(row.slots().getLast().tooltip().orElseThrow().key());
    }

    @Test
    void aMortarsPaneShowsItsShellsFrontFirstAndItsLabelARowPerKindWithItsShareBothOpeningThatKindsSheet() {
        Tower mortar = this.mortarOwning(TAR);
        MortarTower.loadMagazine(mortar, MagazineFixtures.frontedBy(ShellKind.TAR, ShellKind.HEAVY));

        InfoSheet sheet = TowerSheetText.status(TowerSheetText.liveInspection(mortar));

        List<SheetLine> lines = sheet.lines();
        SheetLine.Gauge gauge = gauge(lines);
        GaugeReadout.Shells row = gauge.shells().orElseThrow();
        MagazineView view = MortarTower.magazineViewOf(mortar).orElseThrow();
        assertThat(row.slots()).hasSize(view.shells().size()).extracting(SheetLine.MagazineSlot::shell)
                .startsWith(LoadedShell.TAR, LoadedShell.HEAVY);
        assertThat(row.loading()).isEqualTo(1);
        List<Row> kinds = gauge.tooltip().sheet().lines().stream().filter(Row.class::isInstance).map(Row.class::cast)
                .toList();
        assertThat(kinds).extracting(Row::label).containsExactly(ShellKind.NORMAL.title(), ShellKind.HEAVY.title(),
                ShellKind.TAR.title());
        assertThat(kinds.get(2).value()).isEqualTo(TermNumbers.percent(view.chances().get(ShellKind.TAR)));
        assertThat(row.slots().getFirst().tooltip().orElseThrow()).isEqualTo(kinds.get(2).tooltip().orElseThrow());
    }

    @Test
    void withCoatedShellsANormalRightBehindAPayloadShowsThePayloadItCarriesInItsSlotAndItsSheet() {
        Tower mortar = this.mortarOwning(NAPALM, COATED_SHELLS);
        MortarTower.loadMagazine(mortar, MagazineFixtures.frontedBy(ShellKind.NAPALM, ShellKind.NORMAL, ShellKind.NORMAL));

        InfoSheet sheet = TowerSheetText.status(TowerSheetText.liveInspection(mortar));

        SheetLine.Gauge gauge = gauge(sheet.lines());
        GaugeReadout.Shells row = gauge.shells().orElseThrow();
        SheetLine.MagazineSlot normal = row.slots().get(1);
        assertThat(normal.carried()).contains(LoadedShell.NAPALM);
        assertThat(row.slots().get(2).carried()).isEmpty();
        assertThat(row.slots().get(2).tooltip().orElseThrow().sheet().lines()).doesNotContain(SheetLine.Sentence.of(
                TermText.of("Carries some ").plus(ShellKind.NAPALM.mention()).asSentence()));
        assertThat(normal.tooltip().orElseThrow().sheet().lines()).contains(SheetLine.Sentence.of(
                TermText.of("Carries some ").plus(ShellKind.NAPALM.mention()).asSentence()));
    }

    @Test
    void aShellsSheetGivesWhatItDealsFliesAndAppliesAsTheTowerFiresItNow() {
        ShellProfile heavy = ShellProfile.of(ShellKind.HEAVY, Damage.physical(DamageUnits.ofPoints(77)), 3f,
                new ShellProfile.Blast(1f, 2f, 0.5f, List.of(EffectKind.CRACKED, EffectKind.DAZED)));

        InfoSheet sheet = MagazineText.shellSheet(heavy, 0.25f);

        assertThat(row(sheet, TowerStatRow.PHYSICAL_DAMAGE.shortName()).value()).isEqualTo("77");
        assertThat(row(sheet, "Speed").value()).isEqualTo("3");
        assertThat(row(sheet, "Blast edge").value()).isEqualTo("2");
        assertThat(row(sheet, "Share").value()).isEqualTo(TermNumbers.percent(0.25f));
        assertThat(sheet.lines()).contains(SheetLine.Sentence.of(TermText.of("Applies ").plus(EffectKind.CRACKED)
                .plus(", ").plus(EffectKind.DAZED).asSentence()));
    }

    @Test
    void aShellWhoseGroundBurnsSaysWhatEachPulseAddsToTheBurn() {
        ShellProfile napalm = ShellProfile.of(ShellKind.NAPALM, Damage.magic(DamageUnits.ofPoints(20)), 5f,
                new ShellProfile.Blast(1f, 2f, 0.5f, List.of(EffectKind.BURN))).withGround(
                new ShellProfile.Ground(ZoneKind.BURNING_GROUND, 1f, 60, ZonePulse.of(DamageUnits.ofPoints(37))));

        InfoSheet sheet = MagazineText.shellSheet(napalm, 0.25f);

        assertThat(row(sheet, EffectKind.BURN.title()).value()).isEqualTo("37");
    }
}
