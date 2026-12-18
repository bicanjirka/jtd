package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.fixtures.FakeAbilityMechanic;
import td.fixtures.MagazineFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.ComposedTower;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityState;
import td.tower.ability.AbilityUnits;
import td.tower.mortar.MortarTower;
import td.tower.mortar.ShellKind;
import td.tower.scorcher.TankLevel;
import td.ui.render.EffectLook;
import td.ui.render.LoadedShell;
import td.ui.render.PlacedDraw;
import td.ui.render.TowerGaugeDraw;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TowerGaugeFrameBuilderTest {

    private static AbilityState charged(int cost, float units) {
        return new AbilityState(FakeAbilityMechanic.costing("Spell", cost).ability().orElseThrow().ability(),
                new AbilityBar(cost, AbilityUnits.of(units)));
    }

    @Test
    void aTallyCountsEveryStackAndHowFarTheNextHasFaded() {
        TowerGaugeDraw.Gauge held = TowerGaugeFrameBuilder.tally(7, 0.4f);
        TowerGaugeDraw.Gauge none = TowerGaugeFrameBuilder.tally(0, 0.4f);

        assertThat(held).isEqualTo(new TowerGaugeDraw.Tally(7, 0.4f));
        assertThat(none).isNull();
    }

    @Test
    void eachPipIsFilledAsFarAsItsAbilityIsTowardACastInTheOrderBought() {
        List<AbilityState> abilities = List.of(charged(4, 1f), charged(2, 3f), charged(5, 0f));

        TowerGaugeDraw.Gauge gauge = TowerGaugeFrameBuilder.charges(abilities, false, EffectLook.ARC);

        assertThat(gauge).isEqualTo(new TowerGaugeDraw.Charges(EffectLook.ARC, List.of(0.25f, 1f, 0f)));
    }

    @Test
    void chargesShowWhileEveryAbilityIsReadyOnlyWithAnEnemyInRange() {
        List<AbilityState> ready = List.of(charged(1, 1f), charged(2, 2f));

        TowerGaugeDraw.Gauge alone = TowerGaugeFrameBuilder.charges(ready, false, EffectLook.ARC);
        TowerGaugeDraw.Gauge facing = TowerGaugeFrameBuilder.charges(ready, true, EffectLook.ARC);
        TowerGaugeDraw.Gauge owningNone = TowerGaugeFrameBuilder.charges(List.of(), true, EffectLook.ARC);

        assertThat(alone).isNull();
        assertThat(facing).isEqualTo(new TowerGaugeDraw.Charges(EffectLook.ARC, List.of(1f, 1f)));
        assertThat(owningNone).isNull();
    }

    @Test
    void theTanksBarIsAsFullAsTheTankAndHiddenOnlyWhileItIsFullWithNoEnemyInRange() {
        TankLevel partFull = TankLevel.of(15f, 60f, 60f, 0f);
        TankLevel full = TankLevel.of(60f, 60f, 60f, 0f);

        assertThat(TowerGaugeFrameBuilder.fill(partFull, false)).isEqualTo(new TowerGaugeDraw.Fill(0.25f));
        assertThat(TowerGaugeFrameBuilder.fill(full, true)).isEqualTo(new TowerGaugeDraw.Fill(1f));
        assertThat(TowerGaugeFrameBuilder.fill(full, false)).isNull();
    }

    @Test
    void aMortarsQueueIsItsWholeMagazineFrontFirstOnlyWhileItHoldsASpecialShell() {
        GameWorld world = WorldFixtures.newWorld();
        ComposedTower<MortarTower> special = TowerFixtures.mortar(world, 0, 0);
        ComposedTower<MortarTower> plain = TowerFixtures.mortar(world, 4, 0);
        MortarTower.loadMagazine(special, MagazineFixtures.frontedBy(ShellKind.NORMAL, ShellKind.HEAVY));
        MortarTower.loadMagazine(plain, MagazineFixtures.frontedBy(ShellKind.NORMAL));
        TowerEffectFrameBuilder effects = new TowerEffectFrameBuilder(world, 0, 0.0, 0.0);

        effects.addGauge(special);
        effects.addGauge(plain);

        List<LoadedShell> held = special.kind().magazine().shells().stream()
                .map(kind -> ProjectileFrameBuilder.loadedShellOf(kind.look())).toList();
        assertThat(held).contains(LoadedShell.HEAVY);
        assertThat(effects.build()).extracting(PlacedDraw::draw).singleElement()
                .isEqualTo(new TowerGaugeDraw((float) special.getX(),
                        (float) special.getY() + world.level().board().scale() * TowerGaugeDraw.TOP_CELLS,
                        new TowerGaugeDraw.Queue(held, special.kind().loadingCount())));
    }
}
