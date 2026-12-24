package td.tower;

import td.tower.aerie.AerieFactory;
import td.tower.aerie.AerieTower;
import td.tower.aerie.AerieUpgrades;
import td.tower.beacon.BeaconFactory;
import td.tower.beacon.BeaconTower;
import td.tower.beacon.BeaconUpgrades;
import td.tower.burst.BurstFactory;
import td.tower.burst.BurstTower;
import td.tower.burst.BurstUpgrades;
import td.tower.mortar.MortarFactory;
import td.tower.mortar.MortarTower;
import td.tower.mortar.MortarUpgrades;
import td.tower.obelisk.ObeliskFactory;
import td.tower.obelisk.ObeliskTower;
import td.tower.obelisk.ObeliskUpgrades;
import td.tower.scorcher.ScorcherFactory;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.ScorcherUpgrades;
import td.tower.sniper.SniperFactory;
import td.tower.sniper.SniperTower;
import td.tower.sniper.SniperUpgrades;
import td.tower.upgrade.OwnedMechanics;
import td.world.GameWorld;
import td.world.PathRuntime;

/**
 * Builds towers from their {@link Type}. The {@code createTower} switch has no {@code default}, so
 * a new constant without its class does not compile.
 */
public class TowerFactory {

    /**
     * A new tower of {@code t} at cell {@code x}, {@code y}, bought for {@code paid}: what selling it gives back a
     * share of. A shop preview passes the list price.
     */
    public static Tower createTower(Type t, GameWorld c, int x, int y, int paid) {
        return switch (t) {
            case SNIPER -> sniper(c, x, y, paid);
            case BURST -> burst(c, x, y, paid);
            case OBELISK -> obelisk(c, x, y, paid);
            case BEACON -> beacon(c, x, y, paid);
            case MORTAR -> mortar(c, x, y, paid);
            case AERIE -> aerie(c, x, y, paid);
            case SCORCHER -> scorcher(c, x, y, paid);
        };
    }

    public static ComposedTower<SniperTower> sniper(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.SNIPER, SniperUpgrades.TREE, SniperTower.BASE,
                parts -> SniperFactory.of(parts, new OwnedMechanics<>(SniperUpgrades.MECHANICS), SniperUpgrades.BARRELS,
                        c.enemies(), c.watches().casts(), c.random())), c, x, y, paid);
    }

    public static ComposedTower<AerieTower> aerie(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.AERIE, AerieUpgrades.TREE, AerieTower.BASE,
                parts -> AerieFactory.of(parts, new OwnedMechanics<>(AerieUpgrades.MECHANICS),
                        c.enemies(), c.watches().exits(), c.projectiles(), c.getBoard(),
                        () -> c.level().paths().stream().map(PathRuntime::lane).toList())), c, x, y, paid);
    }

    public static ComposedTower<BeaconTower> beacon(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.BEACON, BeaconUpgrades.TREE, BeaconTower.BASE,
                parts -> BeaconFactory.of(parts, new OwnedMechanics<>(BeaconUpgrades.MECHANICS),
                        c.towers(), c.daylight(), c.enemies(), c.zones())), c, x, y, paid);
    }

    public static ComposedTower<MortarTower> mortar(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.MORTAR, MortarUpgrades.TREE, MortarTower.BASE,
                parts -> MortarFactory.of(parts, new OwnedMechanics<>(MortarUpgrades.MECHANICS),
                        c.enemies(), c.random(), c.projectiles(), c.zones(),
                        () -> c.level().paths().stream().map(PathRuntime::path).toList(), c::getBoard)), c, x, y, paid);
    }

    public static ComposedTower<BurstTower> burst(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.BURST, BurstUpgrades.TREE, BurstTower.BASE,
                parts -> BurstFactory.of(parts, new OwnedMechanics<>(BurstUpgrades.MECHANICS), c.enemies(),
                        c.random())), c, x, y, paid);
    }

    public static ComposedTower<ObeliskTower> obelisk(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.OBELISK, ObeliskUpgrades.TREE, ObeliskTower.BASE,
                parts -> ObeliskFactory.of(parts, new OwnedMechanics<>(ObeliskUpgrades.MECHANICS),
                        c.enemies(), c.waves(), c.stoneSky(), c.enemies().laneBlocks(),
                        () -> c.level().paths().stream().map(PathRuntime::lane).toList())), c, x, y, paid);
    }

    public static ComposedTower<ScorcherTower> scorcher(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.SCORCHER, ScorcherUpgrades.TREE, ScorcherTower.BASE,
                parts -> ScorcherFactory.of(parts, new OwnedMechanics<>(ScorcherUpgrades.MECHANICS),
                        c.enemies(), c.zones(), c::getBoard)), c, x, y, paid);
    }

    /** The buildable towers, each with its placement key and name; its price is its tower class's. */
    public enum Type {
        SNIPER(SniperTower.PRICE, 'q', "Sniper"),
        BURST(BurstTower.PRICE, 'w', "Burst"),
        MORTAR(MortarTower.PRICE, 'e', "Mortar"),
        SCORCHER(ScorcherTower.PRICE, 'r', "Scorcher"),
        AERIE(AerieTower.PRICE, 't', "Aerie"),
        OBELISK(ObeliskTower.PRICE, 'y', "Obelisk"),
        BEACON(BeaconTower.PRICE, 'u', "Beacon");

        public static final double COPY_PRICE_GROWTH = 1.25;

        /** The list price: what the first copy costs and what upgrade prices are multiples of. */
        public final int price;
        public final char placementKey;
        private final String displayName;

        Type(int price, char placementKey, String displayName) {
            this.price = price;
            this.placementKey = placementKey;
            this.displayName = displayName;
        }

        /** What the shop calls it: the constant, the class and every node id carry the same word. */
        public String displayName() {
            return this.displayName;
        }

        /**
         * The price with {@code copiesOnBoard} of this type already built: each copy multiplies the one before it by
         * the same growth, so the surcharge compounds, rounded half up.
         */
        public int priceFor(int copiesOnBoard) {
            return Math.toIntExact(Math.round(this.price * Math.pow(COPY_PRICE_GROWTH, copiesOnBoard)));
        }
    }

}
