package td.fixtures;

import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.Tower;
import td.tower.TowerBlueprint;
import td.tower.TowerFactory;
import td.tower.TowerKind;
import td.tower.TowerRecord;
import td.tower.TowerStat;
import td.tower.TowerTally;
import td.tower.aerie.AerieFactory;
import td.tower.aerie.AerieMechanic;
import td.tower.aerie.AerieTower;
import td.tower.beacon.BeaconFactory;
import td.tower.beacon.BeaconMechanic;
import td.tower.beacon.BeaconTower;
import td.tower.burst.BurstMechanic;
import td.tower.burst.BurstTower;
import td.tower.mortar.MortarFactory;
import td.tower.mortar.MortarMechanic;
import td.tower.mortar.MortarTower;
import td.tower.obelisk.ObeliskFactory;
import td.tower.obelisk.ObeliskMechanic;
import td.tower.obelisk.ObeliskTower;
import td.tower.scorcher.LingeringFire;
import td.tower.scorcher.ScorcherMechanic;
import td.tower.scorcher.ScorcherTower;
import td.tower.sniper.SniperFactory;
import td.tower.sniper.SniperMechanic;
import td.tower.sniper.SniperTower;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;
import td.world.PathRuntime;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static td.tower.upgrade.MechanicCatalogue.entry;

public final class TowerFixtures {

    /** The one node of a tree a test builds a tower's mechanic into. */
    private static final UpgradeNode ONE_NODE = UpgradeNode.of("test.node", "Test Node", 1);
    private static final UpgradeTree ONE_NODE_TREE = UpgradeTree.of(ONE_NODE);

    private TowerFixtures() {
    }

    /**
     * A tower of {@code type} at cell {@code x}, {@code y}, built the way the game builds one and not yet on the
     * board. The way in for a test that needs any tower of a type; the typed factories below are for a test that
     * reads the tower's own queries.
     */
    public static Tower tower(TowerFactory.Type type, GameWorld world, int x, int y) {
        return TowerFactory.createTower(type, world, x, y, world.towers().priceOf(type));
    }

    public static ComposedTower<SniperTower> sniper(GameWorld world, int x, int y) {
        return TowerFactory.sniper(world, x, y, world.towers().priceOf(TowerFactory.Type.SNIPER));
    }

    public static ComposedTower<BurstTower> burst(GameWorld world, int x, int y) {
        return TowerFactory.burst(world, x, y, world.towers().priceOf(TowerFactory.Type.BURST));
    }

    public static ComposedTower<ObeliskTower> obelisk(GameWorld world, int x, int y) {
        return TowerFactory.obelisk(world, x, y, world.towers().priceOf(TowerFactory.Type.OBELISK));
    }

    public static ComposedTower<MortarTower> mortar(GameWorld world, int x, int y) {
        return TowerFactory.mortar(world, x, y, world.towers().priceOf(TowerFactory.Type.MORTAR));
    }

    public static ComposedTower<AerieTower> aerie(GameWorld world, int x, int y) {
        return TowerFactory.aerie(world, x, y, world.towers().priceOf(TowerFactory.Type.AERIE));
    }

    public static ComposedTower<ScorcherTower> scorcher(GameWorld world, int x, int y) {
        return TowerFactory.scorcher(world, x, y, world.towers().priceOf(TowerFactory.Type.SCORCHER));
    }

    public static ComposedTower<BeaconTower> beacon(GameWorld world, int x, int y) {
        return TowerFactory.beacon(world, x, y, world.towers().priceOf(TowerFactory.Type.BEACON));
    }

    /**
     * An Obelisk whose tree is one node, bought, that brings {@code mechanic}: a mechanic tested apart from the built-in
     * tree.
     */
    public static ComposedTower<ObeliskTower> obeliskBringing(GameWorld world, int x, int y,
                                                              Supplier<? extends ObeliskMechanic> mechanic) {
        return boughtWhole(world, x, y, new TowerBlueprint<>(TowerFactory.Type.OBELISK, ONE_NODE_TREE, ObeliskTower.BASE,
                parts -> ObeliskFactory.of(parts, oneNode(mechanic), world.enemies(), world.waves(),
                        world.stoneSky(), world.enemies().laneBlocks(),
                        () -> world.level().paths().stream().map(PathRuntime::lane).toList())));
    }

    /**
     * A Beacon whose tree is one node, bought, that brings {@code mechanic}: a mechanic tested apart from the built-in
     * tree.
     */
    public static ComposedTower<BeaconTower> beaconBringing(GameWorld world, int x, int y,
                                                            Supplier<? extends BeaconMechanic> mechanic) {
        return boughtWhole(world, x, y, new TowerBlueprint<>(TowerFactory.Type.BEACON, ONE_NODE_TREE, BeaconTower.BASE,
                parts -> BeaconFactory.of(parts, oneNode(mechanic), world.towers(), world.daylight(), world.enemies(),
                        world.zones())));
    }

    /**
     * A Beacon of {@code tree} with every node bought, a node or open tier bringing what {@code mechanics} holds for
     * its id: nodes and mechanics tested apart from the built-in tree.
     */
    public static ComposedTower<BeaconTower> beaconOwning(GameWorld world, int x, int y, UpgradeTree tree,
                                                          MechanicCatalogue<BeaconMechanic> mechanics) {
        return boughtWhole(world, x, y, new TowerBlueprint<>(TowerFactory.Type.BEACON, tree,
                BeaconTower.BASE, parts -> BeaconFactory.of(parts, new OwnedMechanics<>(mechanics), world.towers(),
                world.daylight(), world.enemies(), world.zones())));
    }

    /**
     * A Burst of {@code tree} with every node bought, a node or open tier bringing what {@code mechanics} holds for its
     * id: nodes and mechanics tested apart from the built-in tree.
     */
    public static ComposedTower<BurstTower> burstOwning(GameWorld world, int x, int y, UpgradeTree tree,
                                                        MechanicCatalogue<BurstMechanic> mechanics) {
        return boughtWhole(world, x, y, new TowerBlueprint<>(TowerFactory.Type.BURST, tree, BurstTower.BASE,
                parts -> BurstTower.of(parts, new OwnedMechanics<>(mechanics), world.enemies(),
                        world.random())));
    }

    /**
     * A Mortar of {@code tree} with no node bought, a node or open tier bringing what {@code mechanics} holds for its
     * id: nodes and mechanics tested apart from the built-in tree.
     */
    public static ComposedTower<MortarTower> mortarOn(GameWorld world, int x, int y, UpgradeTree tree,
                                                      MechanicCatalogue<MortarMechanic> mechanics) {
        return new ComposedTower<>(new TowerBlueprint<>(TowerFactory.Type.MORTAR, tree, MortarTower.BASE,
                parts -> MortarFactory.of(parts, new OwnedMechanics<>(mechanics), world.enemies(), world.random(),
                        world.projectiles(), world.zones(),
                        () -> world.level().paths().stream().map(PathRuntime::path).toList(), world::getBoard)),
                world, x, y, world.towers().priceOf(TowerFactory.Type.MORTAR));
    }

    /** {@link #mortarOn} with every node of {@code tree} bought. */
    public static ComposedTower<MortarTower> mortarOwning(GameWorld world, int x, int y, UpgradeTree tree,
                                                          MechanicCatalogue<MortarMechanic> mechanics) {
        return boughtAll(mortarOn(world, x, y, tree, mechanics), world);
    }

    /**
     * A Scorcher of {@code tree} with every node bought, a node or open tier bringing what {@code mechanics} holds for
     * its id: nodes and mechanics tested apart from the built-in tree.
     */
    public static ComposedTower<ScorcherTower> scorcherOwning(GameWorld world, int x, int y, UpgradeTree tree,
                                                              MechanicCatalogue<ScorcherMechanic> mechanics) {
        return boughtWhole(world, x, y, new TowerBlueprint<>(TowerFactory.Type.SCORCHER, tree,
                ScorcherTower.BASE, parts -> ScorcherTower.of(parts, new OwnedMechanics<>(mechanics), world.enemies(),
                new LingeringFire(parts, world.enemies(), world.zones(), world::getBoard))));
    }

    /**
     * A Sniper of {@code tree} with every node bought, a node or open tier bringing what {@code mechanics} holds for
     * its id: nodes and mechanics tested apart from the built-in tree.
     */
    public static ComposedTower<SniperTower> sniperOwning(GameWorld world, int x, int y, UpgradeTree tree,
                                                          MechanicCatalogue<SniperMechanic> mechanics) {
        return boughtWhole(world, x, y, new TowerBlueprint<>(TowerFactory.Type.SNIPER, tree, SniperTower.BASE,
                parts -> SniperFactory.of(parts, new OwnedMechanics<>(mechanics), Map.of(), world.enemies(),
                        world.watches().casts(), world.random())));
    }

    /** A Sniper whose tree is {@code nodes}, every one bought: what a node's data does, apart from the built-in tree. */
    public static ComposedTower<SniperTower> sniperBuying(GameWorld world, int x, int y, UpgradeNode... nodes) {
        return boughtWhole(world, x, y, new TowerBlueprint<>(TowerFactory.Type.SNIPER, UpgradeTree.of(nodes),
                SniperTower.BASE, parts -> SniperFactory.of(parts, new OwnedMechanics<>(MechanicCatalogue.empty()), Map.of(),
                world.enemies(), world.watches().casts(), world.random())));
    }

    /**
     * A Sniper whose tree is one node, bought, that brings {@code mechanic}: a mechanic tested apart from the built-in
     * tree.
     */
    public static ComposedTower<SniperTower> sniperBringing(GameWorld world, int x, int y,
                                                            Supplier<? extends SniperMechanic> mechanic) {
        return boughtWhole(world, x, y, new TowerBlueprint<>(TowerFactory.Type.SNIPER, ONE_NODE_TREE, SniperTower.BASE,
                parts -> SniperFactory.of(parts, oneNode(mechanic), Map.of(), world.enemies(), world.watches().casts(),
                        world.random())));
    }

    /**
     * An Aerie of {@code tree} with every node bought, a node or open tier bringing what {@code mechanics} holds for
     * its id: nodes and mechanics tested apart from the built-in tree.
     */
    public static ComposedTower<AerieTower> aerieOwning(GameWorld world, int x, int y, UpgradeTree tree,
                                                        MechanicCatalogue<AerieMechanic> mechanics) {
        return boughtWhole(world, x, y, new TowerBlueprint<>(TowerFactory.Type.AERIE, tree,
                AerieTower.BASE, parts -> AerieFactory.of(parts, new OwnedMechanics<>(mechanics), world.enemies(),
                world.watches().exits(), world.projectiles(), world.getBoard(),
                () -> world.level().paths().stream().map(PathRuntime::lane).toList())));
    }

    /** Fresh mechanics for a tower of the one-node tree, its node bringing {@code mechanic}. */
    private static <P extends Mechanic> OwnedMechanics<P> oneNode(Supplier<? extends P> mechanic) {
        return new OwnedMechanics<>(MechanicCatalogue.of(entry(ONE_NODE.id(), mechanic)));
    }

    /** A tower of {@code blueprint} at the list price, every node of its tree bought. */
    private static <K extends TowerKind> ComposedTower<K> boughtWhole(GameWorld world, int x, int y,
                                                                      TowerBlueprint<K> blueprint) {
        return boughtAll(new ComposedTower<>(blueprint, world, x, y, world.towers().priceOf(blueprint.type())), world);
    }

    /** {@code tower} with every node of its tree bought. */
    private static <T extends Tower> T boughtAll(T tower, GameWorld world) {
        UpgradePaths.buy(tower, world, tower.upgradeTree().nodes().stream().map(UpgradeNode::displayName)
                .toArray(String[]::new));
        return tower;
    }

    /**
     * {@code tower} with {@code buff} from a neighbour, as an aura would give it: a stat changed without
     * the node that changes it in the game.
     */
    public static <T extends Tower> T buffed(T tower, GameWorld world, StatModifiers<TowerStat> buff) {
        world.towers().add(FakeTower.giving(world, 0, 0, buff));
        tower.recalculateStats();
        return tower;
    }

    /** {@code amount} more of {@code stat}, for a stat change no content makes this way. */
    public static StatModifiers<TowerStat> flat(TowerStat stat, float amount) {
        return StatModifiers.of(stat, StatModifier.flat(amount));
    }

    /** {@code stat} {@code fraction} larger, for a stat change no content makes this way. */
    public static StatModifiers<TowerStat> percent(TowerStat stat, float fraction) {
        return StatModifiers.of(stat, StatModifier.percent(fraction));
    }

    /** Sets {@code tower}'s kill count directly, skipping real damage, the way a loaded game brings it back. */
    public static void setKillCount(Tower tower, int killCount) {
        TowerRecord now = tower.record();
        TowerTally tally = TowerTally.of(now.tally().xp(), now.tally().damageDealt(), killCount);
        tower.restore(tally, now.use());
    }

    /**
     * Ticks until no projectile is left, capped at 50 ticks so a test that never fires fails fast.
     */
    public static void flyProjectilesToCompletion(GameWorld world) {
        flyProjectilesToCompletion(world, 1);
    }

    /** Flies every projectile until none is left, on ticks counted from {@code firstTick}; the tick after the last. */
    public static int flyProjectilesToCompletion(GameWorld world, int firstTick) {
        int tick = firstTick;
        while (tick < firstTick + 50 && !world.projectiles().getProjectiles().isEmpty()) {
            world.projectiles().doTick(tick++);
        }
        return tick;
    }

    /** Each text as its plain words, mentions as their titles. */
    public static List<String> plain(List<TermText> texts) {
        return texts.stream().map(TermText::plain).toList();
    }
}
