package td.tower.mortar;

import org.junit.jupiter.api.Test;
import td.board.BoardGeometry;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.MagazineFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.projectile.CannonballProjectile;
import td.projectile.Projectile;
import td.projectile.ShellLook;
import td.stat.TowerFreeze;
import td.tower.ComposedTower;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Mortar's Air Strike: what the plane drops and where, what charges it, and what it leaves alone. */
class AirStrikeTest {

    private static final int SCALE = BoardFixtures.SCALE;
    /** Long enough for a plane to cross the board and every shell it dropped, or called, to land. */
    private static final int WATCH_TICKS = 300;
    private static final int CALLED_SHELLS = 2;

    private static final UpgradeNode AIR_STRIKE = UpgradeNode.of("test.air_strike", "Air Strike", 1);
    private static final UpgradeNode FLARE = UpgradeNode.of("test.flare", "Flare", 1);
    private static final UpgradeNode NAPALM = UpgradeNode.of("test.napalm", "Napalm", 1);
    private static final UpgradeNode RICH_MIX = UpgradeNode.of("test.rich_mix", "Rich Mix", 1);
    private static final UpgradeNode FUSION = UpgradeNode.of("test.fusion", "Fusion", 1);
    private static final UpgradeNode FIRE_FOR_EFFECT = UpgradeNode.of("test.fire_for_effect", "Fire for Effect", 1);
    private static final List<UpgradeTier> TIERS = List.of(UpgradeTier.open());
    private static final MechanicCatalogue<MortarMechanic> MECHANICS = MechanicCatalogue.of(
            entry(AIR_STRIKE.id(), AirStrikeMechanic::new),
            entry(FLARE.id(), FlareMechanic::new),
            entry(NAPALM.id(), () -> new PayloadMechanic(ShellKind.NAPALM)),
            entry(RICH_MIX.id(), RichMixMechanic::new),
            entry(FUSION.id(), FusionMechanic::new),
            entry(FIRE_FOR_EFFECT.id(), () -> new FireForEffectMechanic(CALLED_SHELLS)));

    private final GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
    private final List<CannonballProjectile> launched = new ArrayList<>();
    private int tick = 1;

    /** A Mortar at cell 3, 3 owning {@code nodes}. */
    private ComposedTower<MortarTower> mortar(UpgradeNode... nodes) {
        return TowerFixtures.mortarOwning(this.world, 3, 3, UpgradeTree.of(TIERS, List.of(nodes), List.of()), MECHANICS);
    }

    private static Vec2 cell(double cellX, double cellY) {
        return new Vec2((cellX + 0.5) * SCALE, (cellY + 0.5) * SCALE);
    }

    private static SpellCaster caster(ComposedTower<MortarTower> tower) {
        return tower.spellCaster().orElseThrow();
    }

    private void strike(ComposedTower<MortarTower> tower, Vec2 from, Vec2 to) {
        tower.fillAbilityBars();
        assertThat(caster(tower).cast(SpellAim.drawn(from, to))).isTrue();
    }

    private static float bar(ComposedTower<MortarTower> tower) {
        return tower.abilities().getFirst().bar().fill().inUnits();
    }

    /** Ticks the projectiles and the tower, each on one clock, for {@code ticks}, noting every shell launched. */
    private void play(ComposedTower<MortarTower> tower, int ticks) {
        for (int end = this.tick + ticks; this.tick < end; this.tick++) {
            this.world.projectiles().doTick(this.tick);
            tower.beginTick(this.tick);
            List<Projectile> flying = this.world.projectiles().getProjectiles();
            int before = flying.size();
            tower.doTick(this.tick);
            for (Projectile shell : flying.subList(before, flying.size())) {
                this.launched.add((CannonballProjectile) shell);
            }
        }
    }

    private static Vec2 landing(CannonballProjectile shell) {
        return new Vec2(shell.destinationX(), shell.destinationY());
    }

    private static boolean fromTheMortar(CannonballProjectile shell, ComposedTower<MortarTower> tower) {
        return shell.startX() == tower.getX() && shell.startY() == tower.getY();
    }

    private List<CannonballProjectile> dropped(ComposedTower<MortarTower> tower) {
        return this.launched.stream().filter(shell -> !fromTheMortar(shell, tower)).toList();
    }

    @Test
    void aStrikeLeavesTheMagazineAsItWasShellForShell() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE, FLARE);
        MortarTower.loadMagazine(tower, MagazineFixtures.frontedBy(ShellKind.FLARE, ShellKind.HEAVY, ShellKind.NORMAL));
        Magazine before = tower.kind().scene().magazine();

        this.strike(tower, cell(12, 10), cell(16, 10));
        this.play(tower, WATCH_TICKS);

        assertThat(this.dropped(tower)).hasSize(AirStrikeMechanic.SHELLS);
        assertThat(tower.kind().scene().magazine()).isEqualTo(before);
    }

    @Test
    void aPlainStrikeDropsItsShellsAGapApartAlongTheLineWithTheirMiddleWhereItWasPressed() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE);
        Vec2 pressed = cell(8, 12);

        this.strike(tower, pressed, cell(8, 2));
        this.play(tower, WATCH_TICKS);

        List<CannonballProjectile> dropped = this.dropped(tower);
        assertThat(dropped).hasSize(AirStrikeMechanic.SHELLS);
        for (int i = 0; i < dropped.size(); i++) {
            Vec2 at = landing(dropped.get(i));
            assertThat(at.x()).isCloseTo(pressed.x(), within(1e-6));
            assertThat(at.y()).isCloseTo(pressed.y() + (1 - i) * AirStrikeMechanic.GAP_CELLS * SCALE, within(1e-6));
        }
    }

    @Test
    void aClickBringsThePlaneStraightInFromTheNearestEdge() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE);
        Vec2 pressed = cell(14, 9);

        this.strike(tower, pressed, pressed);
        this.play(tower, WATCH_TICKS);

        double gap = AirStrikeMechanic.GAP_CELLS * SCALE;
        assertThat(this.dropped(tower)).extracting(shell -> Math.round(landing(shell).x() - pressed.x()))
                .containsExactly(Math.round(gap), 0L, -Math.round(gap));
        assertThat(this.dropped(tower)).allSatisfy(shell ->
                assertThat(landing(shell).y()).isCloseTo(pressed.y(), within(1e-6)));
    }

    @Test
    void aStrikePressedByTheEdgeStillLandsEveryShellOnTheBoard() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE);
        BoardGeometry board = this.world.getBoard();

        this.strike(tower, cell(10, 0), cell(10, 0));
        this.play(tower, WATCH_TICKS);

        assertThat(this.dropped(tower)).hasSize(AirStrikeMechanic.SHELLS)
                .allSatisfy(shell -> assertThat(board.containsPoint(landing(shell).x(), landing(shell).y())).isTrue());
    }

    @Test
    void withRichMixItDropsOneOfEachKindOwnedFlarePayloadNormalHeavy() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE, NAPALM, RICH_MIX, FLARE);

        this.strike(tower, cell(10, 4), cell(10, 16));
        this.play(tower, WATCH_TICKS);

        assertThat(this.dropped(tower)).extracting(CannonballProjectile::look)
                .containsExactly(ShellLook.FLARE, ShellLook.NAPALM, ShellLook.NORMAL, ShellLook.HEAVY);
    }

    @Test
    void withFusionItDropsOneNukeWherePressedWhateverTheDrag() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE, FUSION);
        Vec2 from = cell(11, 6);

        this.strike(tower, from, cell(2, 17));
        this.play(tower, WATCH_TICKS);

        assertThat(this.dropped(tower)).singleElement().satisfies(nuke -> {
            assertThat(nuke.look()).isEqualTo(ShellLook.NUKE);
            assertThat(landing(nuke).x()).isCloseTo(from.x(), within(1e-6));
            assertThat(landing(nuke).y()).isCloseTo(from.y(), within(1e-6));
        });
    }

    @Test
    void aStrikesFlareCallsTheMagazineOntoItselfOutOfTheMortarsRange() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE, FLARE, RICH_MIX, FIRE_FOR_EFFECT);
        Vec2 from = cell(17, 17);
        Vec2 pressed = cell(17, 17 - AirStrikeMechanic.GAP_CELLS);
        assertThat(Math.hypot(from.x() - tower.getX(), from.y() - tower.getY())).isGreaterThan(tower.getRangeReal());

        this.strike(tower, pressed, cell(17, 2));
        this.play(tower, WATCH_TICKS);

        assertThat(this.launched.stream().filter(shell -> fromTheMortar(shell, tower)).map(AirStrikeTest::landing))
                .hasSize(CALLED_SHELLS).containsOnly(from);
    }

    @Test
    void neitherAStrikesShellsNorTheShellsItsFlareCalledChargeTheStrike() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE, FLARE, RICH_MIX, FIRE_FOR_EFFECT);
        Vec2 from = cell(12, 3);
        List<EnemyMob> under = new ArrayList<>();
        // Rich Mix with a Flare and no payload drops a Flare, a Normal and a Heavy.
        for (int i = 0; i < 3; i++) {
            under.add(FakeEnemyMob.at(from.x() + i * AirStrikeMechanic.GAP_CELLS * SCALE, from.y()));
        }
        this.world.enemies().setEnemies(under.toArray(EnemyMob[]::new));

        this.strike(tower, cell(12 + AirStrikeMechanic.GAP_CELLS, 3), cell(18, 3));
        this.play(tower, WATCH_TICKS);

        assertThat(under).allSatisfy(enemy -> assertThat(((FakeEnemyMob) enemy).hits()).isNotEmpty());
        assertThat(this.launched.stream().filter(shell -> fromTheMortar(shell, tower))).isNotEmpty();
        assertThat(bar(tower)).isZero();
    }

    @Test
    void onlyAShellThatHurtAnEnemyChargesTheStrike() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE);
        FakeEnemyMob dodger = FakeEnemyMob.at(tower.getX() + 3 * SCALE, tower.getY());
        this.world.enemies().setEnemies(new EnemyMob[]{dodger});
        float before = bar(tower);
        while (this.launched.isEmpty() && this.tick < 200) {
            this.play(tower, 1);
        }
        this.world.enemies().setEnemies(new EnemyMob[]{});
        this.play(tower, 60);
        float afterAMiss = bar(tower);
        this.world.enemies().setEnemies(new EnemyMob[]{dodger});
        int fired = this.launched.size();
        while (dodger.hits().isEmpty() && this.tick < 600) {
            this.play(tower, 1);
        }

        assertThat(this.launched.size()).isGreaterThan(fired);
        assertThat(afterAMiss).isEqualTo(before);
        assertThat(bar(tower)).isGreaterThan(before);
    }

    @Test
    void aStrikeUnderWayGoesOnWhileItsMortarIsFrozen() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE);
        Vec2 from = cell(12, 12);
        FakeEnemyMob under = FakeEnemyMob.at(from.x(), from.y());
        this.world.enemies().setEnemies(new EnemyMob[]{under});

        this.strike(tower, from, cell(12, 2));
        this.world.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, this.tick, this.tick + WATCH_TICKS * 2));
        this.play(tower, WATCH_TICKS);

        assertThat(this.dropped(tower)).hasSize(AirStrikeMechanic.SHELLS);
        assertThat(under.hits()).isNotEmpty();
    }
}
