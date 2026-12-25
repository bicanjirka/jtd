package td.tower;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectCategory;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.Rank;
import td.fixtures.AbilityFills;
import td.fixtures.BoardFixtures;
import td.fixtures.CooldownFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.spell.AutoCaster;
import td.stat.TowerFreeze;
import td.tower.ability.AbilityBar;
import td.tower.ability.Cooldown;
import td.tower.burst.ArcMechanic;
import td.tower.burst.ArcSpec;
import td.tower.burst.BacklashHex;
import td.tower.burst.BacklashStrike;
import td.tower.burst.BlightCloudMechanic;
import td.tower.burst.BlightHex;
import td.tower.burst.BurstMechanic;
import td.tower.burst.BurstScene;
import td.tower.burst.BurstTower;
import td.tower.burst.ChargedStonesMechanic;
import td.tower.burst.ChokingHexesMechanic;
import td.tower.burst.ContagionMechanic;
import td.tower.burst.Curse;
import td.tower.burst.DoomBite;
import td.tower.burst.DoomHex;
import td.tower.burst.EffigyHold;
import td.tower.burst.EffigyMechanic;
import td.tower.burst.FeedbackMechanic;
import td.tower.burst.FullBarsMechanic;
import td.tower.burst.HexMechanic;
import td.tower.burst.HexSpec;
import td.tower.burst.ReckoningMechanic;
import td.tower.burst.ShockwaveMechanic;
import td.tower.burst.SoulHarvestMechanic;
import td.tower.burst.SoulbrandMechanic;
import td.tower.burst.SpellMarkMechanic;
import td.tower.burst.SplashMechanic;
import td.tower.burst.StaticMechanic;
import td.tower.burst.StormCloud;
import td.tower.burst.StormCloudMechanic;
import td.tower.burst.ThunderstrikeMechanic;
import td.tower.burst.TwinHexMechanic;
import td.tower.burst.WildArcMechanic;
import td.tower.burst.WispYield;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

/**
 * A visible enemy is one the tower may aim at; a ghost is one only what lands reaches. A tower that has to cast is
 * buffed to deal so much that every stone it lands fills its bars.
 */
class BurstTowerTest {

    private static final int S = BoardFixtures.SCALE;
    /** Ticks to wait for something that must happen, so a test that never gets there fails fast. */
    private static final int PATIENCE = 200;
    /** Ticks for what is in flight to land, well inside the time an Effigy lasts. */
    private static final int SETTLE = 20;
    private static final float DISCHARGE_POINTS = 11f;
    private static final float BURST_POINTS = 9f;
    /** What a test's Soul Harvest earns a unit for and its Reckoning pays out: each past what a Burst has without it. */
    private static final float DAMAGE_PER_UNIT = 40f;
    private static final float DOOM_SHARE = 1.5f;
    private static final Damage DISCHARGE = Damage.magic(DamageUnits.ofPoints(DISCHARGE_POINTS));

    private final GameWorld context = WorldFixtures.newWorldOnBoard(S, 20, 20);
    private int now;

    private static final UpgradeNode STORMCALLER = UpgradeNode.of("test.stormcaller", "Stormcaller", 1).inTier(1);
    private static final UpgradeNode HEXER = UpgradeNode.of("test.hexer", "Hexer", 1).inTier(1);
    private static final UpgradeNode ARC = UpgradeNode.of("test.arc", "Arc", 1).after(STORMCALLER).inTier(1);
    private static final UpgradeNode FEEDBACK = UpgradeNode.of("test.feedback", "Feedback", 1).after(ARC).inTier(3);
    private static final UpgradeNode HEX_OF_DOOM = UpgradeNode.of("test.hex_of_doom", "Hex of Doom", 1).after(HEXER)
            .inTier(1);
    private static final UpgradeNode HEX_OF_BLIGHT = UpgradeNode.of("test.hex_of_blight", "Hex of Blight", 1)
            .after(HEXER).inTier(1);
    private static final UpgradeNode RECKONING = UpgradeNode.of("test.reckoning", "Reckoning", 1).after(HEX_OF_DOOM)
            .inTier(2);
    private static final UpgradeNode SOUL_HARVEST = UpgradeNode.of("test.soul_harvest", "Soul Harvest", 1).inTier(3);
    private static final UpgradeNode BLIGHT_CLOUD = UpgradeNode.of("test.blight_cloud", "Blight Cloud", 1)
            .after(HEX_OF_BLIGHT).inTier(2);
    private static final UpgradeNode CONTAGION = UpgradeNode.of("test.contagion", "Contagion", 1).after(HEXER)
            .inTier(2);
    private static final UpgradeNode WILD_ARC = UpgradeNode.of("test.wild_arc", "Wild Arc", 1).after(ARC).inTier(2);
    private static final UpgradeNode HEX_OF_BACKLASH = UpgradeNode.of("test.hex_of_backlash", "Hex of Backlash", 1)
            .after(HEXER).inTier(3);
    private static final UpgradeNode CHOKING_HEXES = UpgradeNode.of("test.choking_hexes", "Choking Hexes", 1)
            .after(HEXER).inTier(3);
    private static final UpgradeNode TWIN_HEX = UpgradeNode.of("test.twin_hex", "Twin Hex", 1).inTier(3);
    private static final UpgradeNode SHOCKWAVE = UpgradeNode.of("test.shockwave", "Shockwave", 1).after(STORMCALLER)
            .inTier(3);
    private static final UpgradeNode THUNDERSTRIKE = UpgradeNode.of("test.thunderstrike", "Thunderstrike", 1)
            .after(STORMCALLER).inTier(3);
    private static final UpgradeNode FULL_BARS = UpgradeNode.of("test.full_bars", "Full Bars", 1).inTier(4);
    private static final UpgradeNode CHARGED_STONES = UpgradeNode.of("test.charged_stones", "Charged Stones", 1)
            .inTier(4);
    private static final UpgradeNode STORM_CLOUD = UpgradeNode.of("test.storm_cloud", "Storm Cloud", 1)
            .after(STORMCALLER).inTier(4);
    private static final UpgradeNode EFFIGY = UpgradeNode.of("test.effigy", "Effigy", 1).after(HEXER).inTier(4);
    /** The most stacks the test's Charged Stones lets one enemy carry. */
    private static final int MOST_STACKS = 3;
    private static final float CLOUD_BOLT_POINTS = 7f;
    private static final float CLOUD_SECONDS = 5f;
    private static final float CLOUD_PACE_SECONDS = 0.5f;
    private static final float CLOUD_RADIUS_CELLS = 1f;
    private static final float EFFIGY_SECONDS = 6f;
    /** Two fifths: what the test's Effigy passes of what others lose. */
    private static final float EFFIGY_SHARE = 0.4f;
    private static final float EFFIGY_RADIUS_CELLS = 2f;
    /** What an enemy beside a bound one loses in a test, and the share of it the test's Effigy passes on. */
    private static final int LOSS = 10_000;
    private static final Damage PASSED = Damage.trueDamage(DamageType.MAGIC, 4_000);
    /** Every kind that is a hex. */
    private static final List<EffectKind> HEXES = Stream.of(EffectKind.values())
            .filter(kind -> kind.category() == EffectCategory.HEX).toList();
    private static final Damage CLOUD_BOLT = Damage.magic(DamageUnits.ofPoints(CLOUD_BOLT_POINTS));
    /** Tier I opens a mechanic of its own, as a Burst's does; no tier gives a bonus. */
    private static final List<UpgradeTier> TIERS = List.of(UpgradeTier.open(), UpgradeTier.gated(60).withMechanics(),
            UpgradeTier.gated(120), UpgradeTier.gated(200), UpgradeTier.gated(500));
    /** Every node a test may name, each with the nodes before it. */
    private static final UpgradeTree NODES = UpgradeTree.of(TIERS, List.of(STORMCALLER, HEXER, ARC, FEEDBACK, HEX_OF_DOOM,
            HEX_OF_BLIGHT, RECKONING, SOUL_HARVEST, BLIGHT_CLOUD, CONTAGION, WILD_ARC, HEX_OF_BACKLASH, CHOKING_HEXES, TWIN_HEX, SHOCKWAVE,
            THUNDERSTRIKE, FULL_BARS, CHARGED_STONES, STORM_CLOUD, EFFIGY), List.of());
    private static final MechanicCatalogue<BurstMechanic> MECHANICS = MechanicCatalogue.of(
            entry(STORMCALLER.id(), () -> new StaticMechanic(DISCHARGE_POINTS)),
            entry(HEXER.id(), () -> new SoulbrandMechanic(BURST_POINTS)),
            entry(ARC.id(), ArcMechanic::new),
            entry(FEEDBACK.id(), FeedbackMechanic::new),
            entry(HEX_OF_DOOM.id(), () -> new HexMechanic(new DoomHex(), 2)),
            entry(HEX_OF_BLIGHT.id(), () -> new HexMechanic(new BlightHex(), 2)),
            entry(RECKONING.id(), () -> new ReckoningMechanic(DOOM_SHARE)),
            entry(SOUL_HARVEST.id(), () -> new SoulHarvestMechanic(DAMAGE_PER_UNIT)),
            entry(BLIGHT_CLOUD.id(), BlightCloudMechanic::new),
            entry(CONTAGION.id(), ContagionMechanic::new),
            entry(WILD_ARC.id(), WildArcMechanic::new),
            entry(HEX_OF_BACKLASH.id(), () -> new HexMechanic(new BacklashHex(), 3)),
            entry(CHOKING_HEXES.id(), ChokingHexesMechanic::new),
            entry(TWIN_HEX.id(), TwinHexMechanic::new),
            entry(SHOCKWAVE.id(), ShockwaveMechanic::new),
            entry(THUNDERSTRIKE.id(), ThunderstrikeMechanic::new),
            entry(FULL_BARS.id(), FullBarsMechanic::new),
            entry(CHARGED_STONES.id(), () -> new ChargedStonesMechanic(MOST_STACKS)),
            entry(STORM_CLOUD.id(), () -> new StormCloudMechanic(CLOUD_BOLT_POINTS, CLOUD_SECONDS, CLOUD_PACE_SECONDS,
                    CLOUD_RADIUS_CELLS)),
            entry(EFFIGY.id(), () -> new EffigyMechanic(EFFIGY_SECONDS, EFFIGY_SHARE, EFFIGY_RADIUS_CELLS)),
            entry(UpgradeTree.tierNodeId(1), SpellMarkMechanic::new));

    /** A Burst in {@code world} owning the nodes named, each with the nodes before it. */
    private static ComposedTower<BurstTower> burst(GameWorld world, String... nodes) {
        return burstAt(world, 3, nodes);
    }

    /** {@link #burst}, standing in column {@code column} of row 3. */
    private static ComposedTower<BurstTower> burstAt(GameWorld world, int column, String... nodes) {
        List<UpgradeNode> owned = Stream.of(nodes)
                .map(name -> NODES.nodes().stream().filter(node -> node.displayName().equals(name)).findFirst()
                        .orElseThrow())
                .flatMap(node -> NODES.pathTo(node).stream()).distinct().toList();
        return TowerFixtures.burstOwning(world, column, 3, UpgradeTree.of(TIERS, owned, List.of()), MECHANICS);
    }

    private ComposedTower<BurstTower> tower(String... nodes) {
        return burst(this.context, nodes);
    }

    /** A tower whose every landed stone earns more than any ability costs. */
    private ComposedTower<BurstTower> casting(String... nodes) {
        return TowerFixtures.buffed(this.tower(nodes), this.context, TowerModifiers.damageTimes(1000f));
    }

    /** {@link #casting}, the cooldown of its player's spell over. */
    private ComposedTower<BurstTower> withSpellReady(String... nodes) {
        ComposedTower<BurstTower> tower = this.casting(nodes);
        tower.readyAbilities();
        return tower;
    }

    /** {@code tower} with the XP that opens its tier I, whose own node it holds free. */
    private static ComposedTower<BurstTower> atTierOne(ComposedTower<BurstTower> tower) {
        tower.earnXp(tower.upgradeTree().tiers().get(1).xp());
        return tower;
    }

    private void enemies(FakeEnemyMob... enemies) {
        CooldownFixtures.letRunWith(this.context, enemies);
    }

    private void run(ComposedTower<BurstTower> tower, int ticks) {
        for (int i = 0; i < ticks; i++) {
            tower.beginTick(this.now);
            AutoCaster.castAtOwnAim(tower);
            tower.doTick(this.now++);
        }
    }

    /** Each tick, every one of {@code towers} takes its turn, frozen or not, in order. */
    private void runAll(int ticks, List<ComposedTower<BurstTower>> towers) {
        for (int i = 0; i < ticks; i++) {
            for (ComposedTower<BurstTower> tower : towers) {
                tower.beginTick(this.now);
                AutoCaster.castAtOwnAim(tower);
                tower.doTick(this.now);
            }
            this.now++;
        }
    }

    /** Ticks until {@code count} more of its stones have landed. */
    private void landStones(ComposedTower<BurstTower> tower, int count) {
        for (int i = 0; i < count; i++) {
            this.runUntil(tower, () -> !tower.kind().scene().stonesInFlight().isEmpty());
            this.runUntil(tower, () -> tower.kind().scene().stonesInFlight().isEmpty());
        }
    }

    /** Ticks until its Storm Cloud has formed over {@code under}, then moves that enemy to {@code x, y}, out of range. */
    private void cloudOver(ComposedTower<BurstTower> tower, FakeEnemyMob under, double x, double y) {
        this.runUntil(tower, () -> !tower.kind().scene().cloudsOverhead().isEmpty());
        under.moveTo(x, y);
        this.run(tower, 1);
    }

    /** A point {@code cells} to the right of where {@code tower} reaches, on its row. */
    private static double pastRange(ComposedTower<BurstTower> tower, float cells) {
        return tower.getX() + (BurstTower.RANGE * 2 + cells) * S;
    }

    private void runUntil(ComposedTower<BurstTower> tower, BooleanSupplier done) {
        for (int i = 0; i < PATIENCE && !done.getAsBoolean(); i++) {
            tower.beginTick(this.now);
            AutoCaster.castAtOwnAim(tower);
            tower.doTick(this.now++);
        }
    }

    /** Ticks until its first stone has landed, and no further. */
    private void landFirstStone(ComposedTower<BurstTower> tower) {
        this.run(tower, 1);
        this.runUntil(tower, () -> tower.kind().scene().stonesInFlight().isEmpty());
    }

    private static FakeEnemyMob near(ComposedTower<BurstTower> tower, float dxCells, float dyCells) {
        return FakeEnemyMob.at(tower.getX() + dxCells * S, tower.getY() + dyCells * S);
    }

    private static FakeEnemyMob ghostBeside(FakeEnemyMob enemy, float cells) {
        return FakeEnemyMob.ghostAt(enemy.getX() + cells * S, enemy.getY());
    }

    /**
     * A heavy enemy beside a tower of its own world that owns {@code spell}, its damage {@code damageTimes} over, once
     * the spell's first magic hit or poison reached it.
     */
    private static FakeEnemyMob struckBySpell(float damageTimes, String spell) {
        GameWorld world = WorldFixtures.newWorldOnBoard(S, 20, 20);
        ComposedTower<BurstTower> tower = burst(world, spell);
        TowerFixtures.buffed(tower, world, TowerModifiers.damageTimes(damageTimes));
        FakeEnemyMob heavy = near(tower, 1, 0).withMaxHealthPoints(1_000_000);
        world.enemies().setEnemies(new FakeEnemyMob[] {heavy});
        for (int t = 0; t < PATIENCE && magicHits(heavy).isEmpty() && !heavy.hasEffect(EffectKind.POISON); t++) {
            AutoCaster.castAtOwnAim(tower);
            tower.doTick(t);
        }
        return heavy;
    }

    private static float poisonFuel(FakeEnemyMob enemy) {
        return (float) enemy.appliedEffects().stream()
                .filter(effect -> effect.kind() == EffectKind.POISON)
                .mapToDouble(Effect::fuelLevel)
                .sum();
    }

    private static List<Integer> remainingTicks(FakeEnemyMob enemy, EffectKind kind) {
        return enemy.activeEffects().stream().filter(effect -> effect.kind() == kind).map(Effect::remainingTicks)
                .toList();
    }

    /** The fill of the bar of the one ability the tower owns, in units. */
    private static float barFill(ComposedTower<BurstTower> tower) {
        return AbilityFills.of(tower.abilities().getFirst()).inUnits();
    }

    /** The points the tower was credited for {@code enemy}'s hits, each at {@code share} of what was dealt. */
    private static float credited(FakeEnemyMob enemy, float share) {
        return (float) enemy.hits().stream()
                .mapToDouble(hit -> DamageUnits.inPoints(Math.round(hit.amount() * share)))
                .sum();
    }

    private static List<Damage> magicHits(FakeEnemyMob enemy) {
        return enemy.hits().stream().filter(hit -> hit.type() == DamageType.MAGIC).toList();
    }

    @Test
    void theHitsOfOneStoneAreOneBlastWithoutWhatTheySetOff() {
        ComposedTower<BurstTower> tower = this.tower(STORMCALLER.displayName());
        FakeEnemyMob target = near(tower, 1f, 0f);
        FakeEnemyMob beside = FakeEnemyMob.at(target.getX() + 1, target.getY());
        target.atHealthFraction(0.01f);
        this.enemies(target, beside);

        this.landFirstStone(tower);

        TowerTally tally = tower.record().tally();
        long byTheStone = target.hits().getFirst().amount() + beside.hits().getFirst().amount();
        assertThat(tally.damageDealt()).as("the stack it set off as well").isGreaterThan(byTheStone);
        assertThat(tally.bests().blast()).isEqualTo(byTheStone);
        assertThat(tally.bests().blastCaught()).isEqualTo(2);
    }

    @Test
    void aWaveStartsWithAStoneReadyAndNoneOfTheLastWaveInFlight() {
        ComposedTower<BurstTower> tower = this.tower();
        this.enemies(near(tower, 2, 0));
        this.run(tower, 1);
        tower.readyForWave();
        int sent = this.now;

        this.run(tower, 1);

        assertThat(tower.kind().scene().stonesInFlight()).extracting(stone -> stone.flight().firedAt()).containsExactly(sent);
    }

    @Test
    void aStoneLandsWhereItsTargetStoodWhenItWasThrown() {
        ComposedTower<BurstTower> tower = this.tower();
        FakeEnemyMob target = near(tower, 1, 0);
        FakeEnemyMob left = FakeEnemyMob.ghostAt(target.getX(), target.getY());
        this.enemies(target, left);

        this.run(tower, 1);
        target.moveTo(target.getX(), target.getY() + 3 * BurstTower.EDGE_CELLS * S);
        this.runUntil(tower, () -> tower.kind().scene().stonesInFlight().isEmpty());

        assertThat(target.hits()).isEmpty();
        assertThat(left.hits()).hasSize(1);
    }

    @Test
    void nothingLandsWhileTheStoneIsInTheAir() {
        ComposedTower<BurstTower> tower = this.tower();
        FakeEnemyMob target = near(tower, 2, 0);
        this.enemies(target);

        this.run(tower, 1);

        assertThat(tower.kind().scene().stonesInFlight()).hasSize(1);
        assertThat(target.hits()).isEmpty();
    }

    @Test
    void theCoreTakesFullDamageTheEdgeItsShareAndBeyondTheEdgeNothing() {
        ComposedTower<BurstTower> tower = this.tower();
        int full = tower.parts().published().stats().damage();
        FakeEnemyMob target = near(tower, 1, 0);
        FakeEnemyMob inEdge = ghostBeside(target, (BurstTower.CORE_CELLS + BurstTower.EDGE_CELLS) / 2);
        FakeEnemyMob beyond = ghostBeside(target, BurstTower.EDGE_CELLS * 1.2f);
        this.enemies(target, inEdge, beyond);

        this.landFirstStone(tower);

        assertThat(target.onlyHitAmount()).isEqualTo(full);
        assertThat(inEdge.onlyHitAmount()).isEqualTo(Math.round(full * SplashMechanic.EDGE_SHARE));
        assertThat(beyond.hits()).isEmpty();
    }

    @Test
    void aStoneDealsWhatTheTowerHadWhenItWasThrown() {
        ComposedTower<BurstTower> tower = this.tower();
        int full = tower.parts().published().stats().damage();
        FakeEnemyMob target = near(tower, 2, 0);
        this.enemies(target);

        this.run(tower, 1);
        TowerFixtures.buffed(tower, this.context, TowerModifiers.damageTimes(2f));
        this.runUntil(tower, () -> tower.kind().scene().stonesInFlight().isEmpty());

        assertThat(target.onlyHitAmount()).isEqualTo(full);
    }

    @Test
    void staticGoesOffOnceItsEnemyIsBadlyHurtAndThenWithEveryHitAtOnce() {
        ComposedTower<BurstTower> tower = this.tower("Stormcaller");
        FakeEnemyMob target = near(tower, 1, 0);
        this.enemies(target);

        this.landFirstStone(tower);
        List<Damage> whileWhole = magicHits(target);
        target.atHealthFraction(StaticMechanic.DISCHARGE_AT / 2);
        this.run(tower, 1);
        List<Damage> onceHurt = magicHits(target);
        this.runUntil(tower, () -> !tower.kind().scene().stonesInFlight().isEmpty());
        this.runUntil(tower, () -> tower.kind().scene().stonesInFlight().isEmpty());
        List<Damage> asTheNextStoneLands = magicHits(target);

        assertThat(whileWhole).isEmpty();
        assertThat(onceHurt).containsExactly(DISCHARGE);
        assertThat(asTheNextStoneLands).containsExactly(DISCHARGE, DISCHARGE);
    }

    @Test
    void aDischargeChargesTheBarsWithWhatItDealtOnlyOnceItsSparkLands() {
        ComposedTower<BurstTower> tower = this.tower("Thunderstrike", "Soul Harvest");
        float share = 0.5f;
        FakeEnemyMob hurt = near(tower, 1, 0).atHealthFraction(StaticMechanic.DISCHARGE_AT / 2)
                .takingShareOfEveryHit(share);
        this.enemies(hurt);

        float before = barFill(tower);
        this.landFirstStone(tower);
        int dischargesDealt = magicHits(hurt).size();
        float whenDealt = barFill(tower);
        this.runUntil(tower, () -> tower.kind().scene().wispsInFlight().isEmpty());
        float whenHome = barFill(tower);

        assertThat(dischargesDealt).isEqualTo(1);
        assertThat(whenDealt).isEqualTo(before);
        assertThat(whenHome - before).isCloseTo(credited(hurt, share) / DAMAGE_PER_UNIT, within(1e-4f));
    }

    @Test
    void aSoulbrandBurstChargesTheBarsWithWhatItDealtOnlyOnceItsSoulLands() {
        ComposedTower<BurstTower> tower = this.tower("Hex of Doom", "Soul Harvest");
        float share = 0.5f;
        FakeEnemyMob victim = near(tower, 1, 0);
        victim.dieOnAnyHit();
        FakeEnemyMob close = ghostBeside(victim, SoulbrandMechanic.BURST_CELLS / 2).takingShareOfEveryHit(share);
        this.enemies(victim, close);

        float before = barFill(tower);
        this.landFirstStone(tower);
        this.run(tower, 1);
        int burstsDealt = magicHits(close).size();
        float whenDealt = barFill(tower);
        this.runUntil(tower, () -> tower.kind().scene().wispsInFlight().isEmpty());
        float whenHome = barFill(tower);

        assertThat(burstsDealt).isEqualTo(1);
        assertThat(whenDealt).isEqualTo(before);
        // The victim counts twice: the stone that killed it, and its own place in the burst, which no share cuts.
        float carried = credited(victim, 1f) + credited(close, share) + BURST_POINTS;
        assertThat(whenHome - before).isCloseTo(carried / DAMAGE_PER_UNIT, within(1e-4f));
    }

    @Test
    void aSoulbrandedEnemyThatDiesAloneStillSendsItsSoulHome() {
        ComposedTower<BurstTower> tower = this.tower("Hex of Doom", "Soul Harvest");
        FakeEnemyMob victim = near(tower, 1, 0);
        victim.dieOnAnyHit();
        this.enemies(victim);

        float before = barFill(tower);
        this.landFirstStone(tower);
        this.runUntil(tower, () -> tower.kind().scene().wispsInFlight().isEmpty());

        float carried = credited(victim, 1f) + BURST_POINTS;
        assertThat(barFill(tower) - before).isCloseTo(carried / DAMAGE_PER_UNIT, within(1e-4f));
    }

    @ParameterizedTest
    @ValueSource(floats = {1f, 1000f})
    void aSparkThatLandsTakesTheSameOffTheCooldownHoweverMuchItCarries(float damageTimes) {
        ComposedTower<BurstTower> tower = TowerFixtures.buffed(this.tower("Storm Cloud"), this.context,
                TowerModifiers.damageTimes(damageTimes));
        this.enemies(near(tower, 1, 0));

        this.landFirstStone(tower);
        int inFlight = CooldownFixtures.workedOff(tower, this.now);
        this.runUntil(tower, () -> tower.kind().scene().wispsInFlight().isEmpty());

        assertThat(inFlight).isZero();
        assertThat(CooldownFixtures.workedOff(tower, this.now)).isEqualTo(Cooldown.ticksOf(WispYield.WISP_SECONDS_OFF));
    }

    @Test
    void anArcJumpsFromWhereItsStoneLandsToTheNearestEnemiesAsMagic() {
        ComposedTower<BurstTower> tower = this.casting("Arc");
        FakeEnemyMob target = near(tower, 1, 0);
        FakeEnemyMob next = ghostBeside(target, (BurstTower.EDGE_CELLS + ArcSpec.REACH_CELLS) / 2);
        FakeEnemyMob tooFar = ghostBeside(next, ArcSpec.REACH_CELLS * 1.2f);
        this.enemies(target, next, tooFar);

        this.runUntil(tower, () -> !magicHits(next).isEmpty());
        this.run(tower, 10);

        assertThat(magicHits(target)).hasSize(1).isEqualTo(magicHits(next));
        assertThat(tooFar.hits()).isEmpty();
    }

    @Test
    void withFeedbackOnlyACriticalArcJumpSendsWhatItDealtHome() {
        ComposedTower<BurstTower> tower = this.tower("Feedback");
        FakeEnemyMob target = near(tower, 1, 0);
        FakeEnemyMob next = ghostBeside(target, (BurstTower.EDGE_CELLS + ArcSpec.REACH_CELLS) / 2);
        next.landEveryHitCritical();
        this.enemies(target, next);

        this.run(tower, 1);
        float before = barFill(tower);
        this.runUntil(tower, () -> !magicHits(next).isEmpty());
        this.enemies();
        this.runUntil(tower, () -> tower.kind().scene().wispsInFlight().isEmpty());

        float stone = DamageUnits.inPoints(target.hits().getFirst().amount());
        assertThat(barFill(tower) - before)
                .isCloseTo((stone + credited(next, 1f)) / WispYield.DAMAGE_PER_UNIT, within(1e-4f));
    }

    @Test
    void withoutFeedbackACriticalArcJumpChargesNothing() {
        ComposedTower<BurstTower> tower = this.tower("Arc");
        FakeEnemyMob target = near(tower, 1, 0);
        FakeEnemyMob next = ghostBeside(target, (BurstTower.EDGE_CELLS + ArcSpec.REACH_CELLS) / 2);
        next.landEveryHitCritical();
        this.enemies(target, next);

        this.run(tower, 1);
        float before = barFill(tower);
        this.runUntil(tower, () -> !magicHits(next).isEmpty());
        this.enemies();
        this.runUntil(tower, () -> tower.kind().scene().wispsInFlight().isEmpty());

        float stone = DamageUnits.inPoints(target.hits().getFirst().amount());
        assertThat(barFill(tower) - before).isCloseTo(stone / WispYield.DAMAGE_PER_UNIT, within(1e-4f));
    }

    @Test
    void anArcJumpLeavesStaticThatGoesOffAtOnceOnABadlyHurtEnemy() {
        ComposedTower<BurstTower> tower = this.casting("Arc");
        FakeEnemyMob target = near(tower, 1, 0);
        FakeEnemyMob next = ghostBeside(target, (BurstTower.EDGE_CELLS + ArcSpec.REACH_CELLS) / 2)
                .atHealthFraction(StaticMechanic.DISCHARGE_AT / 2);
        this.enemies(target, next);

        this.runUntil(tower, () -> !magicHits(next).isEmpty());

        assertThat(magicHits(next)).hasSize(2).last().isEqualTo(DISCHARGE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Arc", "Shockwave", "Thunderstrike"})
    void aSparkSpellDealsTheSameWhateverTheTowersDamage(String spell) {
        FakeEnemyMob weaker = struckBySpell(1000f, spell);
        FakeEnemyMob stronger = struckBySpell(2000f, spell);

        assertThat(magicHits(stronger)).isNotEmpty().first().isEqualTo(magicHits(weaker).getFirst());
    }

    @Test
    void blightsPoisonCarriesTheSameFuelWhateverTheTowersDamage() {
        FakeEnemyMob weaker = struckBySpell(1000f, "Hex of Blight");
        FakeEnemyMob stronger = struckBySpell(2000f, "Hex of Blight");

        assertThat(poisonFuel(stronger)).isPositive().isEqualTo(poisonFuel(weaker));
    }

    @Test
    void spellMarkMakesEachJumpOfASpellsArcLeaveItsEnemyVulnerable() {
        ComposedTower<BurstTower> tower = atTierOne(this.casting("Arc"));
        FakeEnemyMob target = near(tower, 1, 0);
        FakeEnemyMob next = ghostBeside(target, (BurstTower.EDGE_CELLS + ArcSpec.REACH_CELLS) / 2);
        this.enemies(target, next);

        this.runUntil(tower, () -> !magicHits(next).isEmpty());
        this.run(tower, 10);

        assertThat(next.hasEffect(EffectKind.VULNERABLE)).isTrue();
    }

    @Test
    void wildArcStrikesALoneEnemyWithEveryJump() {
        ComposedTower<BurstTower> tower = this.casting("Wild Arc");
        FakeEnemyMob lone = near(tower, 1, 0);
        this.enemies(lone);

        this.runUntil(tower, () -> !magicHits(lone).isEmpty());
        this.run(tower, 10);

        assertThat(magicHits(lone)).hasSize(ArcSpec.JUMPS);
    }

    @Test
    void shockwaveStrikesEveryEnemyInRangeAlikeAndNothingBeyond() {
        ComposedTower<BurstTower> tower = this.casting("Shockwave");
        FakeEnemyMob first = near(tower, 1, 0);
        FakeEnemyMob second = near(tower, -1, 0);
        FakeEnemyMob outOfRange = near(tower, 0, BurstTower.RANGE * 2);
        this.enemies(first, second, outOfRange);

        this.runUntil(tower, () -> !magicHits(first).isEmpty());

        assertThat(magicHits(first)).hasSize(1).isEqualTo(magicHits(second));
        assertThat(outOfRange.hits()).isEmpty();
    }

    @Test
    void thunderstrikeStrikesOnlyTheHealthiestEnemyInRange() {
        ComposedTower<BurstTower> tower = this.casting("Thunderstrike");
        FakeEnemyMob weak = near(tower, 1, 0).withHealth(100);
        FakeEnemyMob strong = near(tower, -1, 0).withHealth(900);
        this.enemies(weak, strong);

        this.runUntil(tower, () -> !magicHits(strong).isEmpty());

        assertThat(magicHits(strong)).hasSize(1);
        assertThat(magicHits(weak)).isEmpty();
    }

    @Test
    void thunderstrikeDazesTheEnemyItStrikes() {
        ComposedTower<BurstTower> tower = this.casting("Thunderstrike");
        FakeEnemyMob strong = near(tower, 1, 0).withHealth(900);
        this.enemies(strong);

        this.runUntil(tower, () -> !magicHits(strong).isEmpty());

        assertThat(strong.hasEffect(EffectKind.DAZED)).isTrue();
    }

    @Test
    void aKilledEnemyTheHexerDamagedBurstsOnTheEnemiesAroundIt() {
        ComposedTower<BurstTower> tower = this.tower("Hexer");
        FakeEnemyMob victim = near(tower, 1, 0);
        victim.dieOnAnyHit();
        FakeEnemyMob close = ghostBeside(victim, SoulbrandMechanic.BURST_CELLS / 2);
        FakeEnemyMob apart = ghostBeside(victim, (SoulbrandMechanic.BURST_CELLS + BurstTower.EDGE_CELLS) / 2);
        this.enemies(victim, close, apart);

        this.landFirstStone(tower);
        this.run(tower, 1);

        assertThat(magicHits(close)).containsExactly(Damage.magic(DamageUnits.ofPoints(BURST_POINTS)));
        assertThat(magicHits(apart)).isEmpty();
    }

    @Test
    void hexOfDoomCursesTheEnemyClosestToLeakingOnlyOnceItsCurseArrives() {
        ComposedTower<BurstTower> tower = this.casting("Hex of Doom");
        FakeEnemyMob behind = near(tower, 1, 0).withProgression(100);
        FakeEnemyMob ahead = near(tower, -1, 0).withProgression(900);
        this.enemies(behind, ahead);

        this.runUntil(tower, () -> !tower.kind().scene().cursesInFlight().isEmpty());
        boolean cursedAtCast = ahead.hasEffect(EffectKind.DOOM);
        this.runUntil(tower, () -> ahead.hasEffect(EffectKind.DOOM));

        assertThat(cursedAtCast).isFalse();
        assertThat(ahead.hasEffect(EffectKind.DOOM)).isTrue();
        assertThat(behind.hasEffect(EffectKind.DOOM)).isFalse();
    }

    @Test
    void hexOfBlightCursesTheEnemyThatWouldLeaveSoonest() {
        ComposedTower<BurstTower> tower = this.casting("Hex of Blight");
        FakeEnemyMob far = near(tower, 1, 0).withDistanceToExit(900);
        FakeEnemyMob close = near(tower, -1, 0).withDistanceToExit(100);
        this.enemies(far, close);

        this.runUntil(tower, () -> close.hasEffect(EffectKind.BLIGHT));

        assertThat(close.hasEffect(EffectKind.BLIGHT)).isTrue();
        assertThat(far.hasEffect(EffectKind.BLIGHT)).isFalse();
    }

    @Test
    void whenDoomEndsItsEnemyTakesItsShareOfWhatItTookMeanwhileAsAShadowHit() {
        ComposedTower<BurstTower> tower = this.casting("Reckoning");
        FakeEnemyMob enemy = near(tower, 1, 0);
        this.enemies(enemy);
        this.runUntil(tower, () -> enemy.hasEffect(EffectKind.DOOM));
        enemy.doDamage(Damage.physical(10_000), AttackProfile.none());
        int hitsBeforeEnd = enemy.hits().size();

        enemy.expire(EffectKind.DOOM);
        this.run(tower, 1);

        assertThat(enemy.hits().get(hitsBeforeEnd)).isEqualTo(Damage.trueDamage(DamageType.MAGIC, Math.round(10_000 * DOOM_SHARE)));
        assertThat(enemy.attackers().get(hitsBeforeEnd).piercesShields()).isTrue();
        assertThat(enemy.attackers().get(hitsBeforeEnd).delivery().name()).isEqualTo("HIT");
    }

    @Test
    void aDoomPaysItsShareOfWhatItRecordedAsTrueDamageWhateverTheEnemysResistAndDebuffsWhenItEnds() {
        GameWorld world = WorldFixtures.newWorldOnBoard(S, 20, 20);
        world.setPath(new Path(List.of(new Vec2(150, 112), new Vec2(600, 112))));
        DefinedEnemyMob enemy = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("warded")
                .withHealthAndPrice(1_000_000, 0).withBaseSpeed(0f).withMagicResist(200f).withInsulation(30f));
        ComposedTower<BurstTower> tower = TowerFixtures.buffed(burst(world, "Reckoning"), world,
                TowerModifiers.damageTimes(1000f));
        int t = 0;
        for (; t < PATIENCE && !enemy.hasEffect(EffectKind.DOOM); t++) {
            tower.doTick(t);
            enemy.doTick(t);
        }
        int whenHexed = enemy.getHealth();
        enemy.doDamage(Damage.physical(DamageUnits.ofPoints(5000)), AttackProfile.none());

        enemy.applyEffect(Effect.vulnerable(5, PATIENCE * 2, DamageSink.none()));
        enemy.applyEffect(Effect.sundered(5));
        int beforePayout = enemy.getHealth();
        for (; enemy.hasEffect(EffectKind.DOOM) && t < PATIENCE * 2; t++) {
            enemy.doTick(t);
        }
        tower.doTick(t);

        assertThat(beforePayout - enemy.getHealth()).isEqualTo(Math.round((whenHexed - beforePayout) * DOOM_SHARE));
    }

    @Test
    void aDoomIsAsStrongAsItsPayoutAgainstTheEnemysMaximumHealthAndBitesForThat() {
        ComposedTower<BurstTower> tower = this.casting("Reckoning");
        FakeEnemyMob enemy = near(tower, 1, 0).withMaxHealthPoints(1000);
        this.enemies(enemy);
        this.runUntil(tower, () -> enemy.hasEffect(EffectKind.DOOM));
        enemy.doDamage(Damage.physical(10_000), AttackProfile.none());
        float share = Math.round(10_000 * DOOM_SHARE) / 100_000f;

        float held = tower.kind().scene().heldHexes().getFirst().strength();
        enemy.expire(EffectKind.DOOM);
        this.run(tower, 1);

        assertThat(held).isEqualTo(share);
        assertThat(tower.kind().scene().recentDoomBites()).singleElement()
                .extracting(DoomBite::enemy, DoomBite::strength).containsExactly(enemy, share);
    }

    @Test
    void aBacklashStrikeIsToldAsItsShareOfTheEnemysMaximumHealth() {
        ComposedTower<BurstTower> tower = this.casting("Hex of Backlash");
        FakeEnemyMob enemy = near(tower, 1, 0).withMaxHealthPoints(1000).thatRegenerates();
        this.enemies(enemy);
        this.runUntil(tower, () -> enemy.hasEffect(EffectKind.BACKLASH));

        enemy.activeEffect(EffectKind.BACKLASH).orElseThrow().sink().apply(Damage.magic(5_000));

        assertThat(tower.kind().scene().recentBacklashStrikes()).singleElement()
                .extracting(BacklashStrike::enemy, BacklashStrike::share).containsExactly(enemy, 0.05f);
    }

    @Test
    void aBiteAndAStrikeOutlastTheWaveTheyEndForAsLongAsAMomentIsKept() {
        ComposedTower<BurstTower> tower = this.casting("Hex of Doom", "Hex of Backlash");
        FakeEnemyMob enemy = near(tower, 1, 0).withMaxHealthPoints(1000).thatRegenerates();
        this.enemies(enemy);
        this.runUntil(tower, () -> enemy.hasEffect(EffectKind.DOOM) && enemy.hasEffect(EffectKind.BACKLASH));
        enemy.doDamage(Damage.physical(10_000), AttackProfile.none());
        enemy.activeEffect(EffectKind.BACKLASH).orElseThrow().sink().apply(Damage.magic(5_000));
        enemy.expire(EffectKind.DOOM);
        this.run(tower, 1);
        int bitten = tower.kind().scene().recentDoomBites().getLast().tick();

        this.enemies();
        tower.readyForWave();
        BurstScene atTheEnd = tower.kind().scene();
        List<DoomBite> bites = atTheEnd.recentDoomBites();
        List<BacklashStrike> strikes = atTheEnd.recentBacklashStrikes();
        this.run(tower, bitten + MomentMemory.TICKS - this.now);
        List<DoomBite> bitesAtTheLast = tower.kind().scene().recentDoomBites();
        this.run(tower, 1);

        assertThat(bites).isNotEmpty();
        assertThat(strikes).isNotEmpty();
        assertThat(bitesAtTheLast).isNotEmpty();
        assertThat(tower.kind().scene().recentDoomBites()).isEmpty();
        assertThat(tower.kind().scene().recentBacklashStrikes()).isEmpty();
    }

    @Test
    void twinHexCursesTwoEnemiesWithOneCast() {
        ComposedTower<BurstTower> tower = this.casting("Hex of Doom", "Twin Hex");
        FakeEnemyMob first = near(tower, 1, 0).withHealth(100);
        FakeEnemyMob second = near(tower, -1, 0).withHealth(900);
        this.enemies(first, second);

        this.runUntil(tower, () -> !tower.kind().scene().cursesInFlight().isEmpty());

        assertThat(tower.kind().scene().cursesInFlight()).extracting(Curse::target).containsExactlyInAnyOrder(first, second);
    }

    @Test
    void spellMarkMakesAHexLeaveItsEnemyVulnerableForAsLongAsItLasts() {
        ComposedTower<BurstTower> tower = atTierOne(this.casting("Hex of Doom"));
        FakeEnemyMob enemy = near(tower, 1, 0);
        this.enemies(enemy);

        this.runUntil(tower, () -> enemy.hasEffect(EffectKind.DOOM));

        assertThat(remainingTicks(enemy, EffectKind.VULNERABLE)).isNotEmpty()
                .isEqualTo(remainingTicks(enemy, EffectKind.DOOM));
    }

    @ParameterizedTest
    @CsvSource({"Shockwave", "Thunderstrike"})
    void spellMarkMakesASpellsLightningLeaveTheEnemyItStrikesVulnerable(String spell) {
        ComposedTower<BurstTower> tower = atTierOne(this.casting(spell));
        FakeEnemyMob enemy = near(tower, 1, 0).withHealth(900);
        this.enemies(enemy);

        this.runUntil(tower, () -> !magicHits(enemy).isEmpty());

        assertThat(enemy.hasEffect(EffectKind.VULNERABLE)).isTrue();
    }

    @Test
    void aStoneIsNoSpellAndLeavesNothingVulnerable() {
        ComposedTower<BurstTower> tower = atTierOne(this.tower());
        FakeEnemyMob enemy = near(tower, 1, 0);
        this.enemies(enemy);

        this.landFirstStone(tower);

        assertThat(enemy.hits()).isNotEmpty();
        assertThat(enemy.hasEffect(EffectKind.VULNERABLE)).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"Hex of Doom, DOOM", "Hex of Blight, BLIGHT", "Hex of Backlash, BACKLASH"})
    void chokingHexesSilenceAHexedEnemyForAsLongAsItsHexLasts(String hexNode, EffectKind hex) {
        ComposedTower<BurstTower> tower = this.casting(hexNode, "Choking Hexes");
        FakeEnemyMob enemy = near(tower, 1, 0).thatRegenerates();
        this.enemies(enemy);

        this.runUntil(tower, () -> enemy.hasEffect(hex));

        assertThat(remainingTicks(enemy, EffectKind.SILENCED)).isNotEmpty().isEqualTo(remainingTicks(enemy, hex));
    }

    @Test
    void blightCloudAlsoCursesTheEnemiesAroundItsTarget() {
        ComposedTower<BurstTower> tower = this.casting("Hex of Blight", "Blight Cloud");
        FakeEnemyMob target = near(tower, 1, 0);
        FakeEnemyMob close = ghostBeside(target, HexSpec.CLOUD_CELLS / 2);
        FakeEnemyMob apart = ghostBeside(target, HexSpec.CLOUD_CELLS * 1.5f);
        this.enemies(target, close, apart);

        this.runUntil(tower, () -> target.hasEffect(EffectKind.BLIGHT));
        this.runUntil(tower, () -> tower.kind().scene().cursesInFlight().isEmpty());

        assertThat(close.hasEffect(EffectKind.BLIGHT)).isTrue();
        assertThat(apart.hasEffect(EffectKind.BLIGHT)).isFalse();
    }

    @Test
    void blightCloudForksItsCurseInFlightBeforeItReachesItsTarget() {
        ComposedTower<BurstTower> tower = this.casting("Hex of Blight", "Blight Cloud");
        FakeEnemyMob target = near(tower, 2, 0);
        FakeEnemyMob close = ghostBeside(target, HexSpec.CLOUD_CELLS / 2);
        this.enemies(target, close);

        this.runUntil(tower, () -> tower.kind().scene().cursesInFlight().stream().anyMatch(curse -> curse.target() == close));

        assertThat(tower.kind().scene().cursesInFlight()).anyMatch(curse -> curse.target() == close);
        assertThat(target.hasEffect(EffectKind.BLIGHT)).isFalse();
    }

    @Test
    void blightCloudCursesOnlyTheFewestEnemiesAroundItsTargetThatWouldLeaveSoonest() {
        ComposedTower<BurstTower> tower = this.casting("Hex of Blight", "Blight Cloud");
        FakeEnemyMob target = near(tower, 1, 0);
        List<FakeEnemyMob> crowd = new ArrayList<>();
        for (int i = 0; i < HexSpec.CLOUD_TARGETS + 2; i++) {
            crowd.add(ghostBeside(target, HexSpec.CLOUD_CELLS / 2).withDistanceToExit(100 + 10 * i));
        }
        this.enemies(Stream.concat(Stream.of(target), crowd.stream()).toArray(FakeEnemyMob[]::new));

        this.runUntil(tower, () -> target.hasEffect(EffectKind.BLIGHT));
        this.runUntil(tower, () -> tower.kind().scene().cursesInFlight().isEmpty());

        assertThat(crowd.stream().filter(enemy -> enemy.hasEffect(EffectKind.BLIGHT)).toList())
                .isEqualTo(crowd.subList(0, HexSpec.CLOUD_TARGETS));
    }

    @ParameterizedTest
    @CsvSource({"Hex of Doom, 1", "Twin Hex, 2"})
    void aHexerHoldsNoMoreDoomsThanOneCastCurses(String node, int most) {
        ComposedTower<BurstTower> tower = this.casting("Hex of Doom", node);
        FakeEnemyMob first = near(tower, 1, 0);
        FakeEnemyMob second = near(tower, -1, 0);
        FakeEnemyMob third = near(tower, 0, 1);
        this.enemies(first, second, third);

        this.run(tower, PATIENCE);

        assertThat(Stream.of(first, second, third).filter(enemy -> enemy.hasEffect(EffectKind.DOOM))).hasSize(most);
        assertThat(tower.kind().scene().cursesInFlight()).isEmpty();
    }

    @Test
    void withoutContagionAHexEndsWithTheEnemyKilledWithIt() {
        ComposedTower<BurstTower> tower = this.casting("Hex of Doom");
        FakeEnemyMob carrier = near(tower, 1, 0);
        FakeEnemyMob beside = ghostBeside(carrier, HexSpec.SPREAD_CELLS / 3);
        this.enemies(carrier, beside);
        this.runUntil(tower, () -> carrier.hasEffect(EffectKind.DOOM));

        carrier.dieOnAnyHit();
        carrier.doDamage(Damage.physical(1), AttackProfile.none());
        this.run(tower, PATIENCE);

        assertThat(beside.hasEffect(EffectKind.DOOM)).isFalse();
    }

    @Test
    void contagionMovesAHexWholeToTheNearestEnemyWithinReachThatCarriesNoHex() {
        ComposedTower<BurstTower> tower = this.casting("Hex of Blight", "Contagion");
        FakeEnemyMob carrier = near(tower, 1, 0);
        FakeEnemyMob hexed = ghostBeside(carrier, HexSpec.SPREAD_CELLS / 4);
        hexed.applyEffect(Effect.hex(EffectKind.DOOM, PATIENCE * 2, DamageSink.none()));
        FakeEnemyMob free = ghostBeside(carrier, HexSpec.SPREAD_CELLS / 2);
        FakeEnemyMob further = ghostBeside(carrier, HexSpec.SPREAD_CELLS * 3 / 4);
        this.enemies(carrier, hexed, free, further);
        this.runUntil(tower, () -> carrier.hasEffect(EffectKind.BLIGHT));

        carrier.dieOnAnyHit();
        carrier.doDamage(Damage.physical(1), AttackProfile.none());
        this.runUntil(tower, () -> free.hasEffect(EffectKind.BLIGHT));
        this.run(tower, PATIENCE);

        assertThat(free.hasEffect(EffectKind.BLIGHT)).isTrue();
        assertThat(hexed.hasEffect(EffectKind.BLIGHT)).isFalse();
        assertThat(further.hasEffect(EffectKind.BLIGHT)).isFalse();
    }

    @Test
    void contagionMovesAHexToNoEnemyBeyondItsReach() {
        ComposedTower<BurstTower> tower = this.casting("Hex of Blight", "Contagion");
        FakeEnemyMob carrier = near(tower, 1, 0);
        FakeEnemyMob beyond = ghostBeside(carrier, HexSpec.SPREAD_CELLS * 1.2f);
        this.enemies(carrier, beyond);
        this.runUntil(tower, () -> carrier.hasEffect(EffectKind.BLIGHT));

        carrier.dieOnAnyHit();
        carrier.doDamage(Damage.physical(1), AttackProfile.none());
        this.run(tower, PATIENCE);

        assertThat(beyond.hasEffect(EffectKind.BLIGHT)).isFalse();
    }

    @Test
    void contagionMovesADoomWithWhatItRecorded() {
        ComposedTower<BurstTower> tower = this.casting("Reckoning", "Contagion");
        FakeEnemyMob carrier = near(tower, 1, 0);
        FakeEnemyMob nearest = ghostBeside(carrier, HexSpec.SPREAD_CELLS / 3);
        this.enemies(carrier, nearest);
        this.runUntil(tower, () -> carrier.hasEffect(EffectKind.DOOM));
        long takenBefore = carrier.damageTaken();
        carrier.doDamage(Damage.physical(10_000), AttackProfile.none());

        carrier.dieOnAnyHit();
        carrier.doDamage(Damage.physical(1), AttackProfile.none());
        this.runUntil(tower, () -> nearest.hasEffect(EffectKind.DOOM));
        int hitsBeforeEnd = nearest.hits().size();
        nearest.expire(EffectKind.DOOM);
        this.run(tower, 1);

        assertThat(nearest.hits().get(hitsBeforeEnd))
                .isEqualTo(Damage.trueDamage(DamageType.MAGIC,
                        Math.round((carrier.damageTaken() - takenBefore) * DOOM_SHARE)));
    }

    @Test
    void theForkNamesTheTower() {
        ComposedTower<BurstTower> plain = this.tower();
        ComposedTower<BurstTower> stormcaller = this.tower("Stormcaller");
        ComposedTower<BurstTower> hexer = this.tower("Hexer");

        assertThat(List.of(plain.inspect().name(), stormcaller.inspect().name(), hexer.inspect().name()))
                .doesNotHaveDuplicates();
    }

    @ParameterizedTest
    @CsvSource({"Stormcaller, 1", "Charged Stones, " + MOST_STACKS})
    void eachHitAddsAStackOnlyWithChargedStonesAndNoMoreThanItsMost(String node, int stacks) {
        ComposedTower<BurstTower> tower = this.tower("Stormcaller", node);
        FakeEnemyMob target = near(tower, 1, 0);
        this.enemies(target);

        this.landStones(tower, MOST_STACKS + 1);
        target.atHealthFraction(StaticMechanic.DISCHARGE_AT / 2);
        this.run(tower, 1);

        assertThat(magicHits(target)).containsExactly(
                Damage.magic(DamageUnits.ofPoints(DISCHARGE_POINTS * stacks)));
    }

    @ParameterizedTest
    @CsvSource({"Hexer, 1", "Charged Stones, " + MOST_STACKS})
    void eachHitAddsASoulbrandStackOnlyWithChargedStonesAndNoMoreThanItsMost(String node, int stacks) {
        ComposedTower<BurstTower> tower = this.tower("Hexer", node);
        FakeEnemyMob branded = near(tower, 1, 0);
        FakeEnemyMob close = ghostBeside(branded, SoulbrandMechanic.BURST_CELLS / 2);
        this.enemies(branded, close);

        this.landStones(tower, MOST_STACKS);
        branded.dieOnAnyHit();
        this.landStones(tower, 1);
        this.run(tower, 1);

        assertThat(magicHits(close)).containsExactly(
                Damage.magic(DamageUnits.ofPoints(BURST_POINTS * stacks)));
    }

    @Test
    void withFullBarsAWaveStartsWithEverySpellBarFullAndWithoutWithOneUnit() {
        ComposedTower<BurstTower> plain = this.tower("Shockwave");
        ComposedTower<BurstTower> full = burstAt(this.context, 6, "Shockwave", "Full Bars");

        plain.readyForWave();
        full.readyForWave();

        assertThat(barFill(plain)).isEqualTo(AbilityBar.atWaveStart(1).fill().inUnits());
        assertThat(barFill(full)).isEqualTo(AbilityBar.CAPACITY);
    }

    @Test
    void aStormCloudFollowsItsEnemyOutOfRangeAndStrikesTheHealthiestEnemyUnderIt() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Storm Cloud");
        FakeEnemyMob followed = near(tower, 1, 0).withHealth(100);
        this.enemies(followed);
        double x = pastRange(tower, 0);
        FakeEnemyMob healthier = FakeEnemyMob.at(x + CLOUD_RADIUS_CELLS / 2 * S, followed.getY())
                .withHealth(900);

        this.cloudOver(tower, followed, x, followed.getY());
        int followedBefore = magicHits(followed).size();
        this.enemies(followed, healthier);
        this.run(tower, Math.round(2 * CLOUD_PACE_SECONDS * TickRate.TICKS_PER_SECOND));

        assertThat(magicHits(healthier)).hasSize(2)
                .containsOnly(CLOUD_BOLT);
        assertThat(magicHits(followed)).hasSize(followedBefore);
    }

    @Test
    void aStormCloudWhoseEnemyDiesFollowsTheNearestEnemyUnderIt() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Storm Cloud");
        FakeEnemyMob followed = near(tower, 1, 0);
        this.enemies(followed);
        double x = pastRange(tower, 0);
        double y = followed.getY();
        FakeEnemyMob nearest = FakeEnemyMob.at(x + CLOUD_RADIUS_CELLS / 3 * S, y).withHealth(100);
        FakeEnemyMob further = FakeEnemyMob.at(x - CLOUD_RADIUS_CELLS * 2 / 3 * S, y).withHealth(900);
        this.cloudOver(tower, followed, x, y);
        this.enemies(followed, nearest, further);

        followed.invalidate();
        this.run(tower, 1);
        nearest.moveTo(x + CLOUD_RADIUS_CELLS * 3 * S, y);
        this.run(tower, Math.round(2 * CLOUD_PACE_SECONDS * TickRate.TICKS_PER_SECOND));

        assertThat(magicHits(nearest)).isNotEmpty();
        assertThat(magicHits(further)).isEmpty();
    }

    @Test
    void aStormCloudWhoseEnemyDiesWithNoneUnderItStaysWhereItIs() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Storm Cloud");
        FakeEnemyMob followed = near(tower, 1, 0);
        this.enemies(followed);
        double x = pastRange(tower, 0);
        double y = followed.getY();
        FakeEnemyMob passer = FakeEnemyMob.at(x + CLOUD_RADIUS_CELLS * 3 * S, y);
        this.cloudOver(tower, followed, x, y);
        this.enemies(followed, passer);

        followed.invalidate();
        this.run(tower, 1);
        passer.moveTo(x, y);
        this.run(tower, Math.round(2 * CLOUD_PACE_SECONDS * TickRate.TICKS_PER_SECOND));

        assertThat(magicHits(passer)).isNotEmpty();
    }

    @Test
    void aStormCloudStrikesOnWhileItsTowerIsFrozen() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Storm Cloud");
        FakeEnemyMob followed = near(tower, 1, 0);
        this.enemies(followed);
        this.cloudOver(tower, followed, pastRange(tower, 0), followed.getY());
        int before = magicHits(followed).size();

        this.context.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, this.now, this.now + PATIENCE));
        this.runAll(Math.round(2 * CLOUD_PACE_SECONDS * TickRate.TICKS_PER_SECOND), List.of(tower));

        assertThat(tower.isFrozen()).isTrue();
        assertThat(magicHits(followed)).hasSize(before + 2);
    }

    @Test
    void aStormCloudFormsOverTheEnemyWithTheMostVisibleOthersRoundItAndCountsNoHiddenOne() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Storm Cloud");
        FakeEnemyMob amongGhosts = near(tower, 1, -1);
        FakeEnemyMob amongTwo = near(tower, 1, 1);
        float apart = CLOUD_RADIUS_CELLS * 0.8f;
        this.enemies(amongGhosts, ghostBeside(amongGhosts, 0.3f), ghostBeside(amongGhosts, -0.3f),
                FakeEnemyMob.ghostAt(amongGhosts.getX(), amongGhosts.getY() - 0.3f * S),
                amongTwo, near(tower, 1 - apart, 1), near(tower, 1 + apart, 1));

        this.runUntil(tower, () -> !tower.kind().scene().cloudsOverhead().isEmpty());

        assertThat(tower.kind().scene().cloudsOverhead()).singleElement().extracting(StormCloud::over)
                .isEqualTo(Optional.of(amongTwo));
    }

    @Test
    void aStormCloudsBoltLeavesStaticOnItsTargetAndStartsTheTowersArcFromIt() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Storm Cloud", "Arc");
        FakeEnemyMob followed = near(tower, 1, 0);
        this.enemies(followed);
        double x = pastRange(tower, 0);
        this.cloudOver(tower, followed, x, followed.getY());
        followed.atHealthFraction(StaticMechanic.DISCHARGE_AT / 2);
        this.run(tower, 1);
        int before = magicHits(followed).size();
        FakeEnemyMob next = FakeEnemyMob.at(x + (CLOUD_RADIUS_CELLS + ArcSpec.REACH_CELLS) / 2 * S, followed.getY());
        this.enemies(followed, next);

        this.runUntil(tower, () -> !magicHits(next).isEmpty());

        assertThat(magicHits(followed).subList(before, magicHits(followed).size()))
                .containsSequence(CLOUD_BOLT, DISCHARGE);
        assertThat(magicHits(next)).isNotEmpty();
    }

    @Test
    void aStormCloudsBoltSkipsAHiddenEnemyUnderIt() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Storm Cloud");
        FakeEnemyMob followed = near(tower, 1, 0).withHealth(100);
        this.enemies(followed);
        double x = pastRange(tower, 0);
        FakeEnemyMob hidden = FakeEnemyMob.ghostAt(x + CLOUD_RADIUS_CELLS / 2 * S, followed.getY()).withHealth(900);
        this.cloudOver(tower, followed, x, followed.getY());
        int followedBefore = magicHits(followed).size();

        this.enemies(followed, hidden);
        this.run(tower, Math.round(2 * CLOUD_PACE_SECONDS * TickRate.TICKS_PER_SECOND));

        assertThat(magicHits(hidden)).isEmpty();
        assertThat(magicHits(followed)).hasSize(followedBefore + 2);
    }

    /** {@code tower} with its player's spell ready, its tick begun; what casts it. */
    private SpellCaster readied(ComposedTower<BurstTower> tower) {
        tower.readyAbilities();
        tower.beginTick(this.now);
        return tower.spellCaster().orElseThrow();
    }

    @Test
    void aPlayersStormCloudTakesTheVisibleEnemyNearestWhereItIsCastAnywhereOnTheBoard() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Storm Cloud");
        FakeEnemyMob far = FakeEnemyMob.at(pastRange(tower, 4), tower.getY());
        FakeEnemyMob hidden = FakeEnemyMob.ghostAt(far.getX() + S / 2.0, far.getY());
        this.enemies(far, hidden);

        boolean cast = this.readied(tower).cast(SpellAim.at(new Vec2(far.getX() + 0.8 * StormCloudMechanic.SNAP_CELLS * S, far.getY())));

        assertThat(cast).isTrue();
        assertThat(tower.kind().scene().cloudsOverhead()).singleElement()
                .satisfies(cloud -> assertThat(cloud.over()).containsSame(far));
    }

    @Test
    void aPlayersStormCloudCastFarFromEveryEnemyStandsWhereItWasCast() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Storm Cloud");
        this.enemies(near(tower, 1, 0));
        Vec2 bare = new Vec2(pastRange(tower, 4), tower.getY());

        boolean cast = this.readied(tower).cast(SpellAim.at(bare));

        assertThat(cast).isTrue();
        assertThat(CooldownFixtures.of(tower).isReady()).isFalse();
        assertThat(tower.kind().scene().cloudsOverhead()).singleElement().satisfies(cloud -> {
            assertThat(cloud.over()).isEmpty();
            assertThat(cloud.at()).isEqualTo(bare);
        });
    }

    @Test
    void aPlayersEffigyBindsALoneEnemyFarOutOfReach() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Effigy");
        FakeEnemyMob lone = FakeEnemyMob.at(pastRange(tower, 6), tower.getY());
        this.enemies(lone);

        boolean cast = this.readied(tower).cast(SpellAim.on(lone));

        assertThat(cast).isTrue();
        assertThat(CooldownFixtures.of(tower).isReady()).isFalse();
        assertThat(lone.hasEffect(EffectKind.EFFIGY)).isTrue();
    }

    @Test
    void anEffigyOnAHiddenEnemyOneAlreadyBoundOrOneThatKeepsItOffIsRefusedAndSpendsNothing() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Effigy");
        FakeEnemyMob hidden = FakeEnemyMob.ghostAt(pastRange(tower, 2), tower.getY());
        FakeEnemyMob bound = near(tower, 1, 0);
        FakeEnemyMob warded = near(tower, -1, 0).immuneTo(EffectKind.EFFIGY);
        this.enemies(hidden, bound, warded);
        SpellCaster caster = this.readied(tower);
        caster.cast(SpellAim.on(bound));
        caster = this.readied(tower);

        List<Boolean> casts = List.of(caster.cast(SpellAim.on(hidden)), caster.cast(SpellAim.on(bound)),
                caster.cast(SpellAim.on(warded)));

        assertThat(casts).containsOnly(false);
        assertThat(CooldownFixtures.of(tower).isReady()).isTrue();
        assertThat(tower.kind().scene().effigies()).extracting(EffigyHold::enemy).containsExactly(bound);
    }

    @Test
    void aBurstCallsNoSecondStormCloudWhileOneStandsAndTheNextWaitsReady() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Storm Cloud");
        this.enemies(near(tower, 1, 0), near(tower, -1, 0));
        this.runUntil(tower, () -> !tower.kind().scene().cloudsOverhead().isEmpty());
        int formedAt = tower.kind().scene().cloudsOverhead().getFirst().formedAt();

        tower.readyAbilities();
        this.run(tower, Math.round(CLOUD_SECONDS * TickRate.TICKS_PER_SECOND) - 1);
        List<StormCloud> standing = tower.kind().scene().cloudsOverhead();
        boolean readyWhileItStands = CooldownFixtures.of(tower).isReady();
        this.runUntil(tower, () -> tower.kind().scene().cloudsOverhead().stream().anyMatch(cloud -> cloud.formedAt() != formedAt));

        assertThat(standing).singleElement().extracting(StormCloud::formedAt).isEqualTo(formedAt);
        assertThat(readyWhileItStands).isTrue();
        assertThat(tower.kind().scene().cloudsOverhead()).singleElement().extracting(StormCloud::formedAt)
                .isNotEqualTo(formedAt);
    }

    @Test
    void spellMarkMakesAStormCloudsBoltLeaveTheEnemyItStrikesVulnerable() {
        ComposedTower<BurstTower> tower = atTierOne(this.withSpellReady("Storm Cloud"));
        FakeEnemyMob followed = near(tower, 1, 0);
        this.enemies(followed);
        this.cloudOver(tower, followed, pastRange(tower, 0), followed.getY());

        this.runUntil(tower, () -> magicHits(followed).contains(CLOUD_BOLT));

        assertThat(followed.hasEffect(EffectKind.VULNERABLE)).isTrue();
    }

    /** Hexers in columns 3 and 4 owning an Effigy that is ready, and every enemy within the range of both. */
    private List<ComposedTower<BurstTower>> twoEffigyHexers() {
        List<ComposedTower<BurstTower>> hexers = List.of(burstAt(this.context, 3, "Effigy"),
                burstAt(this.context, 4, "Effigy"));
        hexers.forEach(ComposedTower::readyAbilities);
        return hexers;
    }

    /** Moves each of {@code enemies} as far to the right as takes the first out of range, keeping them side by side. */
    private static void moveOutOfRange(ComposedTower<BurstTower> tower, FakeEnemyMob... enemies) {
        double shift = pastRange(tower, BurstTower.RANGE) - enemies[0].getX();
        for (FakeEnemyMob enemy : enemies) {
            enemy.moveTo(enemy.getX() + shift, enemy.getY());
        }
    }

    @Test
    void anEffigyPassesItsShareOfWhatOthersRoundItLoseAndNothingOfWhatItLosesItself() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Effigy");
        FakeEnemyMob bound = near(tower, 1, 0).ranked(Rank.CHAMPION);
        FakeEnemyMob other = near(tower, 1, EFFIGY_RADIUS_CELLS / 2);
        this.enemies(bound, other);
        this.runUntil(tower, () -> bound.hasEffect(EffectKind.EFFIGY));
        moveOutOfRange(tower, bound, other);
        this.run(tower, SETTLE);
        int before = bound.hits().size();

        other.doDamage(Damage.physical(LOSS), AttackProfile.none());
        bound.doDamage(Damage.physical(LOSS), AttackProfile.none());
        this.run(tower, SETTLE);

        assertThat(bound.hits().subList(before, bound.hits().size())).containsExactly(Damage.physical(LOSS), PASSED);
    }

    @Test
    void anEffigyLaysEveryHexOnAllItsAreaAndNothingElseItsTowerOwnsAddsToThem() {
        ComposedTower<BurstTower> tower = atTierOne(this.tower("Effigy", "Choking Hexes"));
        FakeEnemyMob bound = FakeEnemyMob.at(pastRange(tower, 6), tower.getY());
        FakeEnemyMob inTheArea = FakeEnemyMob.at(bound.getX() + EFFIGY_RADIUS_CELLS / 2 * S, bound.getY());
        FakeEnemyMob outside = FakeEnemyMob.at(bound.getX() + EFFIGY_RADIUS_CELLS * 1.5 * S, bound.getY());
        this.enemies(bound, inTheArea, outside);

        this.readied(tower).cast(SpellAim.on(bound));

        assertThat(List.of(bound, inTheArea)).allSatisfy(enemy -> assertThat(HEXES).allMatch(enemy::hasEffect));
        assertThat(HEXES).noneMatch(outside::hasEffect);
        assertThat(List.of(bound, inTheArea)).noneMatch(enemy -> enemy.hasEffect(EffectKind.VULNERABLE)
                || enemy.hasEffect(EffectKind.SILENCED));
    }

    @Test
    void anEffigysDoomPaysTheShareOfAHexNoNodeChangedAndMovesOnFromNobody() {
        ComposedTower<BurstTower> tower = this.tower("Effigy", "Reckoning", "Contagion");
        FakeEnemyMob bound = FakeEnemyMob.at(pastRange(tower, 6), tower.getY());
        FakeEnemyMob dying = FakeEnemyMob.at(bound.getX() + EFFIGY_RADIUS_CELLS / 2 * S, bound.getY());
        FakeEnemyMob unhexed = ghostBeside(dying, HexSpec.SPREAD_CELLS / 2);
        this.enemies(bound, dying, unhexed);
        this.readied(tower).cast(SpellAim.on(bound));

        bound.doDamage(Damage.physical(LOSS), AttackProfile.none());
        int hitsBeforeEnd = bound.hits().size();
        bound.expire(EffectKind.DOOM);
        dying.dieOnAnyHit();
        dying.doDamage(Damage.physical(1), AttackProfile.none());
        this.run(tower, PATIENCE);

        assertThat(bound.hits().get(hitsBeforeEnd)).isEqualTo(Damage.trueDamage(DamageType.MAGIC, Math.round(LOSS * HexSpec.DOOM_SHARE)));
        assertThat(HEXES).noneMatch(unhexed::hasEffect);
    }

    @Test
    void anEffigysDoomsLeaveItsTowerFreeToCurseAnotherEnemy() {
        ComposedTower<BurstTower> tower = this.casting("Effigy", "Hex of Doom");
        FakeEnemyMob bound = FakeEnemyMob.at(pastRange(tower, 6), tower.getY());
        FakeEnemyMob inReach = near(tower, 1, 0);
        this.enemies(bound, inReach);
        this.readied(tower).cast(SpellAim.on(bound));

        this.runUntil(tower, () -> inReach.hasEffect(EffectKind.DOOM));

        assertThat(inReach.hasEffect(EffectKind.DOOM)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aDoomThatLandsWhereAnEffigyLaidOneFirstPaysNothingOfItsOwn(boolean fromAnotherHexer) {
        ComposedTower<BurstTower> cursing = TowerFixtures.buffed(burstAt(this.context, 3, "Effigy", "Hex of Doom"),
                this.context, TowerModifiers.damageTimes(1000f));
        ComposedTower<BurstTower> throwing = fromAnotherHexer ? burstAt(this.context, 4, "Effigy") : cursing;
        FakeEnemyMob enemy = near(cursing, 2, 0);
        this.enemies(enemy);
        List<ComposedTower<BurstTower>> hexers = Stream.of(cursing, throwing).distinct().toList();
        for (int t = 0; t < PATIENCE && cursing.kind().scene().cursesInFlight().isEmpty(); t++) {
            this.runAll(1, List.of(cursing));
        }
        this.readied(throwing).cast(SpellAim.on(enemy));
        for (int t = 0; t < PATIENCE && !cursing.kind().scene().cursesInFlight().isEmpty(); t++) {
            this.runAll(1, hexers);
        }
        moveOutOfRange(throwing, enemy);
        this.runAll(SETTLE, hexers);
        enemy.doDamage(Damage.physical(LOSS), AttackProfile.none());

        enemy.expire(EffectKind.DOOM);
        this.runAll(1, hexers);

        assertThat(cursing.kind().scene().recentDoomBites().size() + (fromAnotherHexer ? throwing.kind().scene().recentDoomBites().size() : 0))
                .isEqualTo(1);
    }

    @Test
    void twoHexersNeverBindOneEnemyInEffigies() {
        List<ComposedTower<BurstTower>> hexers = this.twoEffigyHexers();
        FakeEnemyMob champion = near(hexers.getFirst(), 0.5f, 1).ranked(Rank.CHAMPION);
        FakeEnemyMob grunt = near(hexers.getFirst(), 0.5f, 1.5f);
        this.enemies(champion, grunt);

        this.runAll(SETTLE * 3, hexers);

        assertThat(hexers.stream().flatMap(hexer -> hexer.kind().scene().effigies().stream()).map(EffigyHold::enemy))
                .containsExactlyInAnyOrder(champion, grunt);
    }

    @Test
    void twoBoundEnemiesSideBySidePassEachLossOnlyOnce() {
        List<ComposedTower<BurstTower>> hexers = this.twoEffigyHexers();
        FakeEnemyMob champion = near(hexers.getFirst(), 0.5f, 1).ranked(Rank.CHAMPION);
        FakeEnemyMob grunt = near(hexers.getFirst(), 0.5f, 1.5f);
        this.enemies(champion, grunt);
        for (int t = 0; t < PATIENCE && !(champion.hasEffect(EffectKind.EFFIGY) && grunt.hasEffect(EffectKind.EFFIGY)); t++) {
            this.runAll(1, hexers);
        }
        moveOutOfRange(hexers.getLast(), champion, grunt);
        this.runAll(SETTLE, hexers);
        int championBefore = champion.hits().size();
        int gruntBefore = grunt.hits().size();

        champion.doDamage(Damage.physical(LOSS), AttackProfile.none());
        this.runAll(SETTLE, hexers);

        assertThat(champion.hits().subList(championBefore, champion.hits().size()))
                .containsExactly(Damage.physical(LOSS));
        assertThat(grunt.hits().subList(gruntBefore, grunt.hits().size())).containsExactly(PASSED);
    }

    @Test
    void anEnemyInTheAreaThatDiesPassesItsShareOfWhatItLost() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Effigy");
        FakeEnemyMob bound = near(tower, 1, 0).ranked(Rank.CHAMPION);
        FakeEnemyMob dying = near(tower, 1, EFFIGY_RADIUS_CELLS / 2);
        this.enemies(bound, dying);
        this.runUntil(tower, () -> bound.hasEffect(EffectKind.EFFIGY));
        moveOutOfRange(tower, bound, dying);
        this.run(tower, SETTLE);
        int before = bound.hits().size();

        dying.doDamage(Damage.physical(LOSS), AttackProfile.none());
        dying.invalidate();
        this.run(tower, SETTLE);

        assertThat(bound.hits().subList(before, bound.hits().size())).containsExactly(PASSED);
    }

    @Test
    void anEffigyThatRunsOutEndsItsBindingThoughAnotherHexerBindsItsEnemyOnTheSameTick() {
        ComposedTower<BurstTower> first = burstAt(this.context, 3, "Effigy");
        ComposedTower<BurstTower> second = burstAt(this.context, 4, "Effigy");
        FakeEnemyMob champion = near(first, 0.5f, 1).ranked(Rank.CHAMPION);
        FakeEnemyMob grunt = near(first, 0.5f, 1.5f);
        this.enemies(champion, grunt);
        first.readyAbilities();
        for (int t = 0; t < PATIENCE && !champion.hasEffect(EffectKind.EFFIGY); t++) {
            this.runAll(1, List.of(first));
        }
        second.readyAbilities();
        champion.expire(EffectKind.EFFIGY);
        this.runAll(1, List.of(second, first));
        moveOutOfRange(second, champion, grunt);
        this.runAll(SETTLE, List.of(second, first));
        int before = champion.hits().size();

        grunt.doDamage(Damage.physical(LOSS), AttackProfile.none());
        this.runAll(SETTLE, List.of(second, first));

        assertThat(second.kind().scene().effigies()).extracting(EffigyHold::enemy).contains(champion);
        assertThat(champion.hits().subList(before, champion.hits().size())).containsExactly(PASSED);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void anEffigyBindsNobodyAndStaysReadyWhileNoOtherEnemyRoundItCanBeSeen(boolean hiddenBeside) {
        ComposedTower<BurstTower> tower = this.withSpellReady("Effigy");
        FakeEnemyMob champion = near(tower, 1, 0).ranked(Rank.CHAMPION);
        this.enemies(hiddenBeside ? new FakeEnemyMob[] {champion, ghostBeside(champion, EFFIGY_RADIUS_CELLS / 2)}
                : new FakeEnemyMob[] {champion});

        this.landStones(tower, 2);

        assertThat(champion.hits()).isNotEmpty();
        assertThat(champion.hasEffect(EffectKind.EFFIGY)).isFalse();
        assertThat(tower.kind().scene().effigies()).isEmpty();
        assertThat(CooldownFixtures.of(tower).isReady()).isTrue();
    }

    @Test
    void anEffigyBindsTheHealthiestOfTheHighestRank() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Effigy");
        FakeEnemyMob weaker = near(tower, 1, 0).ranked(Rank.CHAMPION).withHealth(100);
        FakeEnemyMob healthier = near(tower, 1, EFFIGY_RADIUS_CELLS / 2).ranked(Rank.CHAMPION).withHealth(900);
        FakeEnemyMob grunt = near(tower, 1, -EFFIGY_RADIUS_CELLS / 2).withHealth(5_000);
        this.enemies(weaker, healthier, grunt);

        this.runUntil(tower, () -> !tower.kind().scene().effigies().isEmpty());

        assertThat(tower.kind().scene().effigies()).extracting(EffigyHold::enemy).containsExactly(healthier);
    }

    @Test
    void anEffigyPassesOnWhileItsTowerIsFrozen() {
        ComposedTower<BurstTower> tower = this.withSpellReady("Effigy");
        FakeEnemyMob bound = near(tower, 1, 0).ranked(Rank.CHAMPION);
        FakeEnemyMob other = near(tower, 1, EFFIGY_RADIUS_CELLS / 2);
        this.enemies(bound, other);
        this.runUntil(tower, () -> bound.hasEffect(EffectKind.EFFIGY));
        moveOutOfRange(tower, bound, other);
        this.run(tower, SETTLE);
        int before = bound.hits().size();

        this.context.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, this.now, this.now + PATIENCE));
        other.doDamage(Damage.physical(LOSS), AttackProfile.none());
        this.runAll(SETTLE, List.of(tower));

        assertThat(tower.isFrozen()).isTrue();
        assertThat(bound.hits().subList(before, bound.hits().size())).containsExactly(PASSED);
    }

    @Test
    void contagionMovesAHexOntoAnEnemyAnEffigyBinds() {
        ComposedTower<BurstTower> tower = this.casting("Hex of Blight", "Contagion");
        FakeEnemyMob carrier = near(tower, 1, 0);
        FakeEnemyMob bound = ghostBeside(carrier, HexSpec.SPREAD_CELLS / 2);
        bound.applyEffect(Effect.timed(EffectKind.EFFIGY, PATIENCE * 2, DamageSink.none()));
        this.enemies(carrier, bound);
        this.runUntil(tower, () -> carrier.hasEffect(EffectKind.BLIGHT));

        carrier.dieOnAnyHit();
        carrier.doDamage(Damage.physical(1), AttackProfile.none());
        this.runUntil(tower, () -> bound.hasEffect(EffectKind.BLIGHT));

        assertThat(bound.hasEffect(EffectKind.BLIGHT)).isTrue();
    }
}
