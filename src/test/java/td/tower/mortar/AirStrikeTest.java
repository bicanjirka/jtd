package td.tower.mortar;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import td.board.BoardGeometry;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.CooldownFixtures;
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
import td.tower.ability.Cooldown;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Mortar's Air Strike: what the plane drops and where, what shortens its cooldown, and what it leaves alone. */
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
        tower.readyAbilities();
        assertThat(caster(tower).cast(SpellAim.drawn(from, to))).isTrue();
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

        assertThat(this.dropped(tower)).isNotEmpty();
        assertThat(tower.kind().scene().magazine()).isEqualTo(before);
    }

    @Test
    void aClickBringsThePlaneStraightInFromTheNearestEdge() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE);
        Vec2 pressed = cell(14, 9);

        this.strike(tower, pressed, pressed);
        this.play(tower, WATCH_TICKS);

        double half = AirStrikeMechanic.SPREAD_CELLS / 2 * SCALE;
        assertThat(this.dropped(tower)).extracting(shell -> Math.round(landing(shell).x() - pressed.x()))
                .containsExactly(Math.round(half), 0L, -Math.round(half));
        assertThat(this.dropped(tower)).allSatisfy(shell ->
                assertThat(landing(shell).y()).isCloseTo(pressed.y(), within(1e-6)));
    }

    @Test
    void aStrikePressedByTheEdgeStillLandsEveryShellOnTheBoard() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE);
        BoardGeometry board = this.world.getBoard();

        this.strike(tower, cell(10, 0), cell(10, 0));
        this.play(tower, WATCH_TICKS);

        assertThat(this.dropped(tower)).isNotEmpty()
                .allSatisfy(shell -> assertThat(board.containsPoint(landing(shell).x(), landing(shell).y())).isTrue());
    }

    static Stream<Arguments> loads() {
        return Stream.of(
                Arguments.of(List.of(NAPALM, FLARE), List.of(ShellLook.NORMAL, ShellLook.HEAVY, ShellLook.NORMAL)),
                Arguments.of(List.of(RICH_MIX),
                        List.of(ShellLook.NORMAL, ShellLook.HEAVY, ShellLook.NORMAL, ShellLook.HEAVY)),
                Arguments.of(List.of(RICH_MIX, NAPALM),
                        List.of(ShellLook.NORMAL, ShellLook.HEAVY, ShellLook.NAPALM, ShellLook.HEAVY)),
                Arguments.of(List.of(RICH_MIX, FLARE),
                        List.of(ShellLook.FLARE, ShellLook.HEAVY, ShellLook.NORMAL, ShellLook.HEAVY)),
                Arguments.of(List.of(RICH_MIX, NAPALM, FLARE),
                        List.of(ShellLook.FLARE, ShellLook.HEAVY, ShellLook.NAPALM, ShellLook.HEAVY)));
    }

    @ParameterizedTest
    @MethodSource("loads")
    void theNodesOwnedFixTheShellsItDropsAndTheyAlwaysCoverTheSameSpread(List<UpgradeNode> owned, List<ShellLook> load) {
        List<UpgradeNode> nodes = new ArrayList<>(owned);
        nodes.add(AIR_STRIKE);
        ComposedTower<MortarTower> tower = this.mortar(nodes.toArray(UpgradeNode[]::new));
        Vec2 pressed = cell(10, 10);

        this.strike(tower, pressed, cell(10, 16));
        this.play(tower, WATCH_TICKS);

        List<CannonballProjectile> dropped = this.dropped(tower);
        assertThat(dropped).extracting(CannonballProjectile::look).containsExactlyElementsOf(load);
        for (int i = 0; i < load.size(); i++) {
            double off = AirStrikeMechanic.SPREAD_CELLS * SCALE * ((double) i / (load.size() - 1) - 0.5);
            assertThat(landing(dropped.get(i)).x()).isCloseTo(pressed.x(), within(1e-6));
            assertThat(landing(dropped.get(i)).y()).isCloseTo(pressed.y() + off, within(1e-6));
        }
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
    void aStrikesFlareCallsShellsOntoItselfOutOfTheMortarsRange() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE, FLARE, RICH_MIX, FIRE_FOR_EFFECT);
        Vec2 pressed = cell(16, 16);
        assertThat(Math.hypot(pressed.x() - tower.getX(), pressed.y() - tower.getY()))
                .isGreaterThan(tower.getRangeReal() + AirStrikeMechanic.SPREAD_CELLS * SCALE);

        this.strike(tower, pressed, cell(16, 2));
        this.play(tower, WATCH_TICKS);

        Vec2 flare = this.dropped(tower).stream().filter(shell -> shell.look() == ShellLook.FLARE).findFirst()
                .map(AirStrikeTest::landing).orElseThrow();
        assertThat(this.launched.stream().filter(shell -> fromTheMortar(shell, tower)).map(AirStrikeTest::landing))
                .hasSize(CALLED_SHELLS).containsOnly(flare);
    }

    @Test
    void theNormalsAndTheFlareAStrikeDropsAndTheNormalsThatFlareCalledShortenTheCooldownAsTheMortarsOwn() {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE, FLARE, RICH_MIX, FIRE_FOR_EFFECT);
        Vec2 pressed = cell(16, 16);
        CooldownFixtures.letRunWith(this.world, FakeEnemyMob.at(pressed.x(), pressed.y()));

        this.strike(tower, pressed, cell(16, 2));
        this.play(tower, WATCH_TICKS);

        long normals = this.launched.stream().filter(shell -> shell.look() == ShellLook.NORMAL || shell.look() == ShellLook.FLARE)
                .count();
        assertThat(this.dropped(tower)).anyMatch(shell -> shell.look() == ShellLook.NORMAL);
        assertThat(normals).isGreaterThan(CALLED_SHELLS);
        assertThat(CooldownFixtures.workedOff(tower, WATCH_TICKS))
                .isEqualTo((int) normals * Cooldown.ticksOf(AirStrikeMechanic.NORMAL_SECONDS_OFF));
    }

    static Stream<Arguments> firedShells() {
        return Stream.of(Arguments.of(ShellKind.NORMAL, 1), Arguments.of(ShellKind.HEAVY, 0),
                Arguments.of(ShellKind.FLARE, 1 + CALLED_SHELLS));
    }

    @ParameterizedTest
    @MethodSource("firedShells")
    void eachNormalAndFlareShortensTheCooldownAsItLandsThoughItHurtsNobodyAndNoOtherKindDoes(ShellKind fired, int normals) {
        ComposedTower<MortarTower> tower = this.mortar(AIR_STRIKE, FLARE, FIRE_FOR_EFFECT);
        MortarTower.loadMagazine(tower, MagazineFixtures.frontedBy(fired));
        CooldownFixtures.letRunWith(this.world, FakeEnemyMob.at(tower.getX() + 3 * SCALE, tower.getY()));
        while (this.launched.isEmpty()) {
            this.play(tower, 1);
        }
        FakeEnemyMob outOfReach = FakeEnemyMob.at(cell(18, 18).x(), cell(18, 18).y());
        CooldownFixtures.letRunWith(this.world, outOfReach);

        this.play(tower, WATCH_TICKS);

        assertThat(outOfReach.hits()).isEmpty();
        assertThat(this.launched).hasSize(1 + (fired == ShellKind.FLARE ? CALLED_SHELLS : 0));
        assertThat(CooldownFixtures.workedOff(tower, this.tick - 1))
                .isEqualTo(normals * Cooldown.ticksOf(AirStrikeMechanic.NORMAL_SECONDS_OFF));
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

        assertThat(this.dropped(tower)).isNotEmpty();
        assertThat(under.hits()).isNotEmpty();
    }
}
