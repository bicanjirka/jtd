package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.stat.DisruptionAura;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.ui.render.MarkerLook;
import td.ui.render.PlacedDraw;
import td.ui.render.RefundMarkDraw;
import td.ui.render.TowerStatusDraw;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

/** Covers the tower effects {@code BoardRendererTest} leaves out. */
class TowerEffectFrameBuilderTest {

    @Test
    void aTowerNoWaveHasUsedWearsTheRefundMarkUntilOneHas() {
        GameWorld context = WorldFixtures.newWorld();
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 0, 0);
        TowerEffectFrameBuilder unused = new TowerEffectFrameBuilder(context, TowerSelection.none(), 0, 0.0, 0.0);
        unused.addStatus(tower);

        WorldFixtures.passAWave(context);
        TowerEffectFrameBuilder used = new TowerEffectFrameBuilder(context, TowerSelection.none(), 0, 0.0, 0.0);
        used.addStatus(tower);

        assertThat(unused.build()).extracting(PlacedDraw::draw).singleElement().isInstanceOf(RefundMarkDraw.class);
        assertThat(used.build()).extracting(PlacedDraw::draw).isEmpty();
    }

    @Test
    void aDisruptedTowerWearsAMarkerInTheDisruptionColourAndAnUndisruptedOneNone() {
        GameWorld context = WorldFixtures.newWorld();
        Tower jammed = TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 0, 0);
        Tower clear = TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 10, 10);
        context.disruptions().add(jammed.getX(), jammed.getY(), new DisruptionAura(0.625f, 0.3f, 0.2f), 32f);
        WorldFixtures.passAWave(context);
        jammed.beginTick(0);
        clear.beginTick(0);

        TowerEffectFrameBuilder builder = new TowerEffectFrameBuilder(context, TowerSelection.none(), 0, 0.0, 0.0);
        builder.addStatus(jammed);
        builder.addStatus(clear);

        assertThat(builder.build()).extracting(PlacedDraw::draw).singleElement().isInstanceOfSatisfying(TowerStatusDraw.class,
                marker -> assertThat(marker.look()).isEqualTo(MarkerLook.DISRUPTION));
    }
}
