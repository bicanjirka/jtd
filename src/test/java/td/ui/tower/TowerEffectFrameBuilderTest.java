package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.cell.CellHighlight;
import td.enemy.DefinedEnemyMob;
import td.fixtures.EnemyFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.projectile.ShellLook;
import td.stat.DisruptionAura;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.mortar.BlastMark;
import td.ui.enemy.BossGround;
import td.ui.enemy.Drenching;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.render.BoardReadouts;
import td.ui.render.EnemyHeatDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.RefundMarkDraw;
import td.ui.render.TowerSnagDraw;
import td.ui.render.Underpasses;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Covers the tower effects {@code BoardRendererTest} leaves out. */
class TowerEffectFrameBuilderTest {

    @Test
    void aTowerNoWaveHasUsedWearsTheRefundMarkUntilOneHas() {
        GameWorld context = WorldFixtures.newWorld();
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 0, 0);
        TowerEffectFrameBuilder unused = new TowerEffectFrameBuilder(context, 0, 0.0, 0.0, Underpasses.none());
        unused.addStatus(tower);

        WorldFixtures.passAWave(context);
        TowerEffectFrameBuilder used = new TowerEffectFrameBuilder(context, 0, 0.0, 0.0, Underpasses.none());
        used.addStatus(tower);

        assertThat(unused.build()).extracting(PlacedDraw::draw).singleElement().isInstanceOf(RefundMarkDraw.class);
        assertThat(used.build()).extracting(PlacedDraw::draw).isEmpty();
    }

    @Test
    void anEnemyANapalmBlastCatchesBurns() {
        GameWorld context = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob caught = EnemyFixtures.plainMob(context, 1_000_000, 0);
        EnemyFixtures.tickEnemies(context, 1, 60);
        DefinedEnemyMob outside = EnemyFixtures.plainMob(context, 1_000_000, 0);
        float edge = (float) (caught.getX() - outside.getX()) / 2;
        EnemyFrameBuilder.HeatSources heat = new EnemyFrameBuilder.HeatSources();

        MortarEffectFrameBuilder.catchFire(BlastMark.of(new Vec2(caught.getX(), caught.getY()), edge / 2, edge, 0,
                ShellLook.NAPALM), 0f, context.enemies().getEnemies(), heat);
        EnemyFrameBuilder enemies = new EnemyFrameBuilder(0, 1.0, Optional.empty(), Set.of(), 0.0, heat,
                EnemyFrameBuilder.AuraBreaths.none(),
                new EnemyFrameBuilder.HexMarks(), BoardReadouts.ON,
                Map.of(), BossGround.none(), Underpasses.none(), Drenching.none());
        caught.accept(enemies);
        outside.accept(enemies);

        assertThat(enemies.buildOverlays()).filteredOn(EnemyHeatDraw.class::isInstance).map(EnemyHeatDraw.class::cast)
                .singleElement().satisfies(burning -> {
                    assertThat(burning.body().x()).isEqualTo((float) caught.getX());
                    assertThat(burning.fromX()).isEqualTo((float) caught.getX());
                });
    }

    @Test
    void aDisruptedTowerShowsItsHoldAndAnUndisruptedOneDoesNot() {
        GameWorld context = WorldFixtures.newWorld();
        Tower jammed = TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 0, 0);
        Tower clear = TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 10, 10);
        context.disruptions().add(jammed.getX(), jammed.getY(), new DisruptionAura(0.625f, 0.3f, 0.2f), 32f);
        WorldFixtures.passAWave(context);
        jammed.beginTick(0);
        clear.beginTick(0);

        TowerSpriteFrameBuilder sprites = new TowerSpriteFrameBuilder(context, TowerSelection.of(CellHighlight.none(), 1), 0, 0.0, 0.0);
        jammed.accept(sprites);
        clear.accept(sprites);

        List<PlacedDraw> placed = new ArrayList<>();
        sprites.build().forEach(sprite -> TowerHoldFrameBuilder.add(sprite, placed));

        assertThat(placed).extracting(PlacedDraw::draw).filteredOn(TowerSnagDraw.class::isInstance)
                .map(TowerSnagDraw.class::cast)
                .singleElement().satisfies(snag -> assertThat(snag.sprite().boardX()).isEqualTo(jammed.getBoardX()));
    }
}
