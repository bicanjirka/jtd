package td.ui.board;

import org.junit.jupiter.api.Test;
import td.GameEngine;
import td.cell.CellHighlight;
import td.damage.AttackOrigin;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.DefinedEnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.LevelFixtures;
import td.fixtures.MagazineFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.stat.StatModifiers;
import td.tower.ComposedTower;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.TowerStat;
import td.tower.mortar.MortarTower;
import td.tower.mortar.ShellKind;
import td.tower.scorcher.ScorcherTower;
import td.ui.render.BoardReadouts;
import td.ui.render.EnemyBeltDraw;
import td.ui.render.EnemyHeatDraw;
import td.ui.render.RenderFrame;
import td.ui.render.SheetLine;
import td.ui.render.TowerGaugeDraw;
import td.ui.render.TowerSheet;
import td.world.GameWorld;
import td.world.RecordingGameHost;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZoneOwner;
import td.zone.ZonePulse;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BoardRendererTest {

    private static GameEngine newEngine() {
        GameEngine engine = new GameEngine(new RecordingGameHost());
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        return engine;
    }

    private static BoardRenderer rendererFor(GameWorld context) {
        return rendererFor(context, CellHighlight.none());
    }

    private static BoardRenderer rendererFor(GameWorld context, CellHighlight highlight) {
        return new BoardRenderer(context, () -> highlight, List::of, () -> 0);
    }

    /** A world whose path starts at (150, 112), in the cone of a Scorcher on cell (3, 3), whose nozzle faces it. */
    private static GameWorld worldAheadOfAScorcherCell() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
        world.setPath(new Path(List.of(new Vec2(150, 112), new Vec2(600, 112))));
        return world;
    }

    private static List<EnemyHeatDraw> burning(RenderFrame frame) {
        return frame.scene().stream().filter(EnemyHeatDraw.class::isInstance).map(EnemyHeatDraw.class::cast).toList();
    }

    /** The heat of the one enemy a Scorcher with {@code buff} feeds, once it has streamed a few ticks. */
    private static float heatFedBy(StatModifiers<TowerStat> buff) {
        GameWorld world = worldAheadOfAScorcherCell();
        EnemyFixtures.plainMob(world, 1_000_000, 0);
        ComposedTower<ScorcherTower> scorcher = TowerFixtures.buffed(TowerFixtures.scorcher(world, 3, 3), world, buff);
        world.towers().add(scorcher);
        for (int t = 1; t <= 3; t++) {
            scorcher.doTick(t);
        }

        return burning(rendererFor(world).buildFrame(3, 0.0, 0.0)).getFirst().heat();
    }

    @Test
    void anEnemyInAStreamBurnsAsHotAsItIsFed() {
        float fedPlainly = heatFedBy(TowerFixtures.flat(TowerStat.DAMAGE, 0f));
        float fedMore = heatFedBy(TowerFixtures.flat(TowerStat.DAMAGE, DamageUnits.ofPoints(40)));

        assertThat(fedMore).isGreaterThan(fedPlainly);
    }

    @Test
    void anEnemyOnBurningGroundBurns() {
        GameWorld world = worldAheadOfAScorcherCell();
        DefinedEnemyMob walkedOn = EnemyFixtures.plainMob(world, 1_000_000, 0);
        EnemyFixtures.tickEnemies(world, 1, 60);
        DefinedEnemyMob standing = EnemyFixtures.plainMob(world, 1_000_000, 0);
        world.zones().add(new Zone(ZoneKind.BURNING_GROUND, standing.getX(), standing.getY(), BoardFixtures.SCALE / 2f,
                Zone.UNTIL_WAVE_END, ZonePulse.of(0), ZoneOwner.nobody()));

        List<EnemyHeatDraw> burning = burning(rendererFor(world).buildFrame(60, 0.0, 0.0));

        assertThat(walkedOn.getX()).isGreaterThan(standing.getX() + BoardFixtures.SCALE);
        assertThat(burning).singleElement().satisfies(heat -> assertThat(heat.body().x()).isEqualTo((float) standing.getX()));
    }

    @Test
    void aSelectedTowersSheetIsBuiltWithTheFrame() {
        GameEngine engine = newEngine();
        GameWorld context = engine.getGameWorld();
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 1, 2);
        context.towers().add(tower);

        RenderFrame frame = rendererFor(context, CellHighlight.select(1, 2)).buildFrame(0, 0.0, 0.0);

        TowerSheet sheet = frame.towerSheet().orElseThrow();
        assertThat(sheet.x()).isEqualTo(tower.getX());
        assertThat(sheet.y()).isEqualTo(tower.getY());
        assertThat(sheet.sheet().lines().getFirst()).isInstanceOf(SheetLine.TowerHeader.class);
    }

    @Test
    void noTowerSheetWithoutASelection() {
        GameEngine engine = newEngine();
        GameWorld context = engine.getGameWorld();
        context.towers().add(TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 1, 1));

        assertThat(rendererFor(context).buildFrame(0, 0.0, 0.0).towerSheet()).isEmpty();
    }

    @Test
    void aTowerThatCannotPayForAnythingShowsNoUpgradeArrow() {
        GameEngine engine = newEngine();
        GameWorld context = engine.getGameWorld();
        context.economy().startEconomy(0, 5);
        context.towers().add(TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 1, 1));

        RenderFrame frame = rendererFor(context).buildFrame(0, 0.0, 0.0);

        assertThat(frame.towerSprites().getFirst().upgradeReady()).isFalse();
    }

    @Test
    void aFundedTowerWithAnUpgradeOnOfferShowsTheUpgradeArrow() {
        GameEngine engine = newEngine();
        GameWorld context = engine.getGameWorld();
        context.economy().startEconomy(1000, 5);
        context.towers().add(TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 1, 1));

        RenderFrame frame = rendererFor(context).buildFrame(0, 0.0, 0.0);

        assertThat(frame.towerSprites().getFirst().upgradeReady()).isTrue();
    }

    @Test
    void theHoverIsAmberWhereCreditsFallShort() {
        GameEngine engine = newEngine();
        GameWorld context = engine.getGameWorld();
        int credits = context.economy().getCredits();

        Placing shortOfCash = Placing.of(rendererFor(context, CellHighlight.place(0, 0, 1f, credits + 1))
                .buildFrame(0, 0.0, 0.0).cells().getFirst());
        Placing covered = Placing.of(rendererFor(context, CellHighlight.place(0, 0, 1f, credits))
                .buildFrame(0, 0.0, 0.0).cells().getFirst());

        assertThat(shortOfCash).isEqualTo(Placing.SHORT);
        assertThat(covered).isEqualTo(Placing.BUILD);
    }

    /**
     * Two Mortars each holding a Heavy, the one on cell (5, 5) selected, and two exposed enemies on the path, the
     * first inspected: which towers' gauges and which enemies' belts a frame in {@code readouts} draws.
     */
    private static List<Object> readoutsIn(BoardReadouts readouts) {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        for (int x : new int[] {5, 8}) {
            ComposedTower<MortarTower> mortar = TowerFixtures.mortar(world, x, 5);
            MortarTower.loadMagazine(mortar, MagazineFixtures.frontedBy(ShellKind.HEAVY));
            world.towers().add(mortar);
        }
        DefinedEnemyMob inspected = EnemyFixtures.plainMob(world, 1_000_000, 0);
        EnemyFixtures.tickEnemies(world, 1, 60);
        DefinedEnemyMob other = EnemyFixtures.plainMob(world, 1_000_000, 0);
        for (DefinedEnemyMob mob : List.of(inspected, other)) {
            mob.applyEffect(Effect.exposed(1_000, DamageSink.none()), AttackOrigin.fresh());
        }
        world.enemySelection().requestAt((int) inspected.getX(), (int) inspected.getY());
        BoardRenderer renderer = rendererFor(world, CellHighlight.select(5, 5));
        renderer.setReadouts(readouts);

        RenderFrame frame = renderer.buildFrame(60, 0.0, 0.0, world.enemySelection().resolve(world.enemies()));

        List<Object> shown = new ArrayList<>();
        frame.scene().stream().filter(TowerGaugeDraw.class::isInstance).map(TowerGaugeDraw.class::cast)
                .forEach(gauge -> shown.add("gauge at " + Math.round(gauge.x())));
        frame.scene().stream().filter(EnemyBeltDraw.class::isInstance).map(EnemyBeltDraw.class::cast)
                .forEach(belt -> shown.add(belt.uncapped() ? "inspected belt" : "other belt"));
        return shown;
    }

    @Test
    void selectedOnlyDrawsTheSelectedTowersGaugeAndTheInspectedEnemysBeltAndOffDrawsNone() {
        int selectedX = Math.round((float) TowerFixtures.mortar(WorldFixtures.newWorldOnStraightPath(), 5, 5).getX());
        int otherX = Math.round((float) TowerFixtures.mortar(WorldFixtures.newWorldOnStraightPath(), 8, 5).getX());

        List<Object> on = readoutsIn(BoardReadouts.ON);
        List<Object> selectedOnly = readoutsIn(BoardReadouts.SELECTED_ONLY);
        List<Object> off = readoutsIn(BoardReadouts.OFF);

        assertThat(on).containsExactlyInAnyOrder("gauge at " + selectedX, "gauge at " + otherX, "inspected belt",
                "other belt");
        assertThat(selectedOnly).containsExactlyInAnyOrder("gauge at " + selectedX, "inspected belt");
        assertThat(off).isEmpty();
    }
}
