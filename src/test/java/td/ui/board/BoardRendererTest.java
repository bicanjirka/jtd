package td.ui.board;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import td.GameEngine;
import td.board.BoardGround;
import td.board.GroundMotif;
import td.cell.CellHighlight;
import td.damage.AttackOrigin;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeGameHost;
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
import td.tower.TowerModifiers;
import td.tower.TowerStat;
import td.tower.burst.BurstTower;
import td.tower.burst.DoomHex;
import td.tower.burst.HexMechanic;
import td.tower.burst.SoulbrandMechanic;
import td.tower.mortar.MortarTower;
import td.tower.mortar.ShellKind;
import td.tower.scorcher.ScorcherTower;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.ui.render.BoardReadouts;
import td.ui.render.EnemyBarLook;
import td.ui.render.EnemyBarsDraw;
import td.ui.render.EnemyBeltDraw;
import td.ui.render.EnemyHeatDraw;
import td.ui.render.PathMarkerDraw;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

class BoardRendererTest {

    /** Ticks to wait for something that must happen, so a test that never gets there fails fast. */
    private static final int PATIENCE = 300;

    private static GameEngine newEngine() {
        GameEngine engine = new GameEngine(new RecordingGameHost());
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        return engine;
    }

    private static BoardRenderer rendererFor(GameWorld context) {
        return rendererFor(context, CellHighlight.none());
    }

    private static BoardRenderer rendererFor(GameWorld context, CellHighlight highlight) {
        return new BoardRenderer(context, () -> highlight, Optional::empty, List::of, () -> 0);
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
    void aRoadThatOpensWaitsForItsGroundBetweenRoundsButIsMarkedAtOnceWithARoundOut() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.twoActLevelSending("e").withGround(BoardGround.of(0, GroundMotif.COMB, 0)));
        BoardRenderer renderer = new BoardRenderer(engine.getGameWorld(), CellHighlight::none, Optional::empty, List::of,
                engine::getCurrentWaveIndex);
        engine.nextWave();
        for (EnemyMob enemy : engine.getGameWorld().enemies().getEnemies()) {
            enemy.doDamage(Damage.physical(DamageUnits.ofPoints(1_000_000)));
        }
        engine.doTick(1);

        List<PathMarkerDraw> between = renderer.buildFrame(1, 0.0, 0.0).pathMarkers();
        engine.nextWave();
        engine.doTick(2);
        List<PathMarkerDraw> out = renderer.buildFrame(2, 0.0, 0.0).pathMarkers();

        assertThat(between).anyMatch(PathMarkerDraw::comesWithGround).anyMatch(marker -> !marker.comesWithGround());
        assertThat(out).hasSameSizeAs(between).noneMatch(PathMarkerDraw::comesWithGround);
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
        world.enemySelection().applyRequest(world.enemies());
        BoardRenderer renderer = rendererFor(world, CellHighlight.select(5, 5));
        renderer.setReadouts(readouts);

        RenderFrame frame = renderer.buildFrame(60, 0.0, 0.0, world.enemySelection().inspect(world.enemies()));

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

    /** A Hexer that knows only Hex of Doom, its damage so high that each stone it lands fills its bar. */
    private static ComposedTower<BurstTower> doomCaster(GameWorld world) {
        UpgradeNode hexer = UpgradeNode.of("test.hexer", "Hexer", 1).inTier(1);
        UpgradeNode doom = UpgradeNode.of("test.hex_of_doom", "Hex of Doom", 1).after(hexer).inTier(1);
        List<UpgradeTier> tiers = List.of(UpgradeTier.open(), UpgradeTier.gated(60));
        ComposedTower<BurstTower> tower = TowerFixtures.burstOwning(world, 3, 3,
                UpgradeTree.of(tiers, List.of(hexer, doom), List.of()), MechanicCatalogue.of(
                        entry(hexer.id(), () -> new SoulbrandMechanic(1f)),
                        entry(doom.id(), () -> new HexMechanic(new DoomHex(), 1))));
        return TowerFixtures.buffed(tower, world, TowerModifiers.damageTimes(1000f));
    }

    private static EnemyBarsDraw.Bar healthBarOf(RenderFrame frame) {
        return frame.scene().stream().filter(EnemyBarsDraw.class::isInstance).map(EnemyBarsDraw.class::cast)
                .flatMap(bars -> bars.bars().stream()).filter(bar -> bar.look() == EnemyBarLook.HEALTH)
                .findFirst().orElseThrow();
    }

    @ParameterizedTest
    @CsvSource({"0.05, false", "0.999, true"})
    void aDoomedEnemysHealthBarShowsWhatItsDoomThenTakes(float shareOfWhatIsLeft, boolean kills) {
        GameWorld world = worldAheadOfAScorcherCell();
        DefinedEnemyMob enemy = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("doomed")
                .withHealthAndPrice(1_000_000, 0).withBaseSpeed(0f));
        ComposedTower<BurstTower> hexer = doomCaster(world);
        world.towers().add(hexer);
        int t = 0;
        for (; t < PATIENCE && !(enemy.hasEffect(EffectKind.DOOM) && hexer.kind().scene().stonesInFlight().isEmpty()); t++) {
            hexer.doTick(t);
            enemy.doTick(t);
        }
        enemy.doDamage(Damage.physical(Math.round(enemy.getHealth() * shareOfWhatIsLeft)));
        float health = enemy.getHealthFraction();

        EnemyBarsDraw.Doom shown = healthBarOf(rendererFor(world).buildFrame(t, 0.0, 0.0)).doom();
        for (; enemy.hasEffect(EffectKind.DOOM) && t < PATIENCE * 2; t++) {
            enemy.doTick(t);
        }
        hexer.doTick(t);

        assertThat(shown.share()).isPositive().isCloseTo(health - enemy.getHealthFraction(), within(1e-5f));
        assertThat(shown.kills()).isEqualTo(enemy.isDead()).isEqualTo(kills);
    }
}
