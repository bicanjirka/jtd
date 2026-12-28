package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeAbilityMechanic;
import td.fixtures.FakeEnemyMob;
import td.fixtures.FakeTerm;
import td.fixtures.MagazineFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.stat.StatModifiers;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.TowerStatus;
import td.tower.TowerTerm;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityState;
import td.tower.ability.AbilityUnits;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;
import td.tower.beacon.BeaconMechanic;
import td.tower.beacon.BeaconTower;
import td.tower.mortar.MortarTower;
import td.tower.mortar.ShellKind;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.tower.scorcher.ScorcherFuel;
import td.tower.scorcher.TankLevel;
import td.tower.sniper.SniperTower;
import td.tower.upgrade.UpgradeNode;
import td.ui.render.BulletRound;
import td.ui.render.FlameDraw;
import td.ui.render.LoadedMissile;
import td.ui.render.LoadedShell;
import td.ui.render.PlacedDraw;
import td.ui.render.SpellLook;
import td.ui.render.TowerGaugeDraw;
import td.ui.render.Underpasses;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class TowerGaugeFrameBuilderTest {

    private static AbilityState charged(int cost, float units) {
        return new AbilityState.Charging(FakeAbilityMechanic.costing("Spell", cost).ability().orElseThrow().ability(),
                new AbilityBar(cost, AbilityUnits.of(units)));
    }

    /** Pips of spells the gauge has no mark for, filled by {@code shares}. */
    private static TowerGaugeDraw.Charges pips(Float... shares) {
        return new TowerGaugeDraw.Charges(Stream.of(shares)
                .map(share -> new TowerGaugeDraw.Pip(SpellLook.UNMARKED, share)).toList());
    }

    @Test
    void aTallyCountsEveryStackAndHowFarTheNextHasFaded() {
        TowerGaugeDraw.Gauge held = TowerGaugeFrameBuilder.tally(7, 0.4f);
        TowerGaugeDraw.Gauge none = TowerGaugeFrameBuilder.tally(0, 0.4f);

        assertThat(held).isEqualTo(new TowerGaugeDraw.Tally(7, 0.4f));
        assertThat(none).isNull();
    }

    @Test
    void aSnipersRoundsCountTheShotsBegunSinceItsLastCountedOneAndShowThePickedRound() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
        UpgradeNode counted = UpgradeNode.of("test.counted", "Counted", 1).withProc(everyThirdShotIs(TowerTerm.FOURTH_SHOT));
        UpgradeNode picked = UpgradeNode.of("test.picked", "Picked", 1).withProc(everyThirdShotIs(TowerTerm.SILVER_ROUND));
        ComposedTower<SniperTower> sniper = TowerFixtures.sniperBuying(world, 3, 3, counted, picked);
        FakeEnemyMob target = FakeEnemyMob.at(140, 112);
        world.enemies().setEnemies(new EnemyMob[]{target});

        List<TowerGaugeDraw.Gauge> shown = new ArrayList<>();
        int tick = 0;
        for (int landed = 0; landed < 4; landed++) {
            while (target.hits().size() < landed) {
                tick++;
                sniper.beginTick(tick);
                sniper.doTick(tick);
            }
            shown.add(TowerGaugeFrameBuilder.rounds(sniper.kind().tells()));
        }

        assertThat(shown).containsExactly(silver(0), silver(1), silver(2), silver(0));
    }

    private static TowerGaugeDraw.Gauge silver(int fired) {
        return new TowerGaugeDraw.Rounds(BulletRound.SILVER_ROUND, fired, 3);
    }

    private static Proc everyThirdShotIs(TowerTerm round) {
        return Proc.everyNthShot(3, new ProcPayload.GrantStatus(TowerStatus.nextShots(round, 1, StatModifiers.none())));
    }

    @Test
    void eachPipIsFilledAsFarAsItsAbilityIsTowardACastInTheOrderBought() {
        List<AbilityState> abilities = List.of(charged(4, 1f), charged(2, 3f), charged(5, 0f));

        TowerGaugeDraw.Gauge gauge = TowerGaugeFrameBuilder.charges(abilities, false);

        assertThat(gauge).isEqualTo(pips(0.25f, 1f, 0f));
    }

    @Test
    void chargesShowWhileEveryAbilityIsReadyOnlyWithAnEnemyInRange() {
        List<AbilityState> ready = List.of(charged(1, 1f), charged(2, 2f));

        TowerGaugeDraw.Gauge alone = TowerGaugeFrameBuilder.charges(ready, false);
        TowerGaugeDraw.Gauge facing = TowerGaugeFrameBuilder.charges(ready, true);
        TowerGaugeDraw.Gauge owningNone = TowerGaugeFrameBuilder.charges(List.of(), true);

        assertThat(alone).isNull();
        assertThat(facing).isEqualTo(pips(1f, 1f));
        assertThat(owningNone).isNull();
    }

    @Test
    void theTanksBarIsAsFullAsTheTankAndHiddenOnlyWhileItIsFullWithNoEnemyInRange() {
        TankLevel partFull = TankLevel.of(15f, 60f, 60f, 0f);
        TankLevel full = TankLevel.of(60f, 60f, 60f, 0f);

        assertThat(TowerGaugeFrameBuilder.fill(partFull, ScorcherFuel.OIL, false)).isEqualTo(
                new TowerGaugeDraw.Fill(0.25f, FlameDraw.Fire.FLAME));
        assertThat(TowerGaugeFrameBuilder.fill(full, ScorcherFuel.OIL, true)).isEqualTo(
                new TowerGaugeDraw.Fill(1f, FlameDraw.Fire.FLAME));
        assertThat(TowerGaugeFrameBuilder.fill(full, ScorcherFuel.OIL, false)).isNull();
    }

    @Test
    void aNestShowsEveryPlaceItsMissilesFrontFirstAndOnlyTheFirstEmptyPlaceFilling() {
        List<LoadedMissile> held = List.of(LoadedMissile.FROST, LoadedMissile.RUBY);

        List<TowerGaugeDraw.Nest> loading = TowerGaugeFrameBuilder.nest(held, 3, LoadedMissile.SHADE, 0.4f);
        List<TowerGaugeDraw.Nest> full = TowerGaugeFrameBuilder.nest(held, 2, LoadedMissile.SHADE, 0.4f);

        assertThat(loading).containsExactly(new TowerGaugeDraw.Nest(held, 3, LoadedMissile.SHADE, 0.4f));
        assertThat(full).containsExactly(new TowerGaugeDraw.Nest(held, 2, LoadedMissile.SHADE, 0f));
    }

    @Test
    void aNestTooWideForOneRowKeepsEveryPlaceInOrderAndOneFillingPlaceAcrossTwoRows() {
        int places = TowerGaugeFrameBuilder.NEST_ROW + 4;
        for (int stored = 0; stored <= places; stored++) {
            List<LoadedMissile> held = Collections.nCopies(stored, LoadedMissile.MOONSTONE);

            List<TowerGaugeDraw.Nest> rows = TowerGaugeFrameBuilder.nest(held, places, LoadedMissile.FROST, 0.5f);

            assertThat(rows).hasSize(2);
            assertThat(rows.getFirst().places()).isGreaterThanOrEqualTo(rows.getLast().places());
            assertThat(rows.stream().mapToInt(TowerGaugeDraw.Nest::places).sum()).isEqualTo(places);
            assertThat(rows.stream().flatMap(row -> row.held().stream()).toList()).isEqualTo(held);
            assertThat(rows.getLast().held().isEmpty() || rows.getFirst().held().size() == rows.getFirst().places())
                    .as("the second row holds missiles only once the first is full").isTrue();
            assertThat(rows.stream().filter(row -> row.share() > 0f).count()).isEqualTo(stored < places ? 1 : 0);
            rows.stream().filter(row -> row.share() > 0f)
                    .forEach(row -> assertThat(row.held().size()).isLessThan(row.places()));
        }
    }

    @Test
    void aReleasesPipFillsWithTheFreezesTowardItAndIsFullOnceTheNextSetsItOff() {
        assertThat(TowerGaugeFrameBuilder.release(3, 12, false))
                .isEqualTo(new TowerGaugeDraw.Pip(SpellLook.RELEASE, 0.25f));
        assertThat(TowerGaugeFrameBuilder.release(11, 12, true)).isEqualTo(new TowerGaugeDraw.Pip(SpellLook.RELEASE, 1f));
        assertThat(TowerGaugeFrameBuilder.release(0, 0, false)).isNull();
    }

    @Test
    void aTowerWhosePlayersSpellIsReadyShowsItsPipWithNoEnemyNear() {
        GameWorld world = WorldFixtures.newWorld();
        SpellCooldown cooldown = new SpellCooldown(new Cooldown(new FakeTerm("fake.spell", "Spell", TermText.of("a spell")),
                10, TermText.of("nothing shortens it")));
        ComposedTower<BeaconTower> beacon = TowerFixtures.beaconBringing(world, 0, 0, () -> new SpellMechanic(cooldown));
        TowerEffectFrameBuilder effects = new TowerEffectFrameBuilder(world, 0, 0.0, 0.0, Underpasses.none());
        cooldown.end(1);

        effects.addGauge(beacon);

        assertThat(effects.build()).extracting(PlacedDraw::draw).singleElement()
                .isEqualTo(new TowerGaugeDraw((float) beacon.getX(),
                        (float) beacon.getY() + world.level().board().scale() * TowerGaugeDraw.TOP_CELLS,
                        List.of(TowerGaugeDraw.Row.of(pips(1f)))));
    }

    /** A Beacon's mechanic that only brings a spell the player casts. */
    private record SpellMechanic(SpellCooldown held) implements BeaconMechanic {

        @Override
        public Optional<SpellCooldown> cooldown() {
            return Optional.of(this.held);
        }

        @Override
        public TermText describe() {
            return TermText.of("brings a spell");
        }
    }

    @Test
    void aMortarsQueueIsItsWholeMagazineFrontFirstOnlyWhileItHoldsASpecialShell() {
        GameWorld world = WorldFixtures.newWorld();
        ComposedTower<MortarTower> special = TowerFixtures.mortar(world, 0, 0);
        ComposedTower<MortarTower> plain = TowerFixtures.mortar(world, 4, 0);
        MortarTower.loadMagazine(special, MagazineFixtures.frontedBy(ShellKind.NORMAL, ShellKind.HEAVY));
        MortarTower.loadMagazine(plain, MagazineFixtures.frontedBy(ShellKind.NORMAL));
        TowerEffectFrameBuilder effects = new TowerEffectFrameBuilder(world, 0, 0.0, 0.0, Underpasses.none());

        effects.addGauge(special);
        effects.addGauge(plain);

        List<LoadedShell> held = special.kind().scene().magazine().shells().stream()
                .map(kind -> ProjectileFrameBuilder.loadedShellOf(kind.look())).toList();
        assertThat(held).contains(LoadedShell.HEAVY);
        assertThat(effects.build()).extracting(PlacedDraw::draw).singleElement()
                .isEqualTo(new TowerGaugeDraw((float) special.getX(),
                        (float) special.getY() + world.level().board().scale() * TowerGaugeDraw.TOP_CELLS,
                        List.of(TowerGaugeDraw.Row.of(new TowerGaugeDraw.Queue(held, special.kind().scene().loadingCount())))));
    }
}
