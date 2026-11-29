package td.tower;

import td.tower.aura.AuraUpgrades;
import td.tower.cinder.CinderUpgrades;
import td.tower.mortar.MortarUpgrades;
import td.tower.pulse.PulseUpgrades;
import td.tower.seeker.SeekerUpgrades;
import td.tower.sniper.SniperUpgrades;
import td.tower.splash.SplashUpgrades;
import td.world.GameWorld;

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
            case SPLASH -> splash(c, x, y, paid);
            case PULSE -> pulse(c, x, y, paid);
            case AURA -> aura(c, x, y, paid);
            case MORTAR -> mortar(c, x, y, paid);
            case SEEKER -> seeker(c, x, y, paid);
            case CINDER -> cinder(c, x, y, paid);
        };
    }

    public static ComposedTower<SniperTower> sniper(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.SNIPER, SniperUpgrades.TREE, SniperTower.BASE,
                parts -> new SniperTower(parts.site(), parts.clock(), parts.published(), parts.arming(), parts.hits(),
                        parts.statuses(), c.enemies(), c.random())), c, x, y, paid);
    }

    public static ComposedTower<SeekerTower> seeker(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.SEEKER, SeekerUpgrades.TREE, SeekerTower.BASE,
                parts -> new SeekerTower(parts.site(), parts.clock(), parts.published(), parts.arming(), parts.hits(),
                        c.enemies(), c.projectiles())), c, x, y, paid);
    }

    public static ComposedTower<AuraTower> aura(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.AURA, AuraUpgrades.TREE, AuraTower.BASE,
                parts -> new AuraTower(parts.site(), parts.published(), parts.hits(), c.towers(), c.daylight(),
                        c.enemies())), c, x, y, paid);
    }

    public static ComposedTower<MortarTower> mortar(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.MORTAR, MortarUpgrades.TREE, MortarTower.BASE,
                parts -> new MortarTower(parts.site(), parts.clock(), parts.published(), parts.arming(), parts.hits(), c)),
                c, x, y, paid);
    }

    public static ComposedTower<SplashTower> splash(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.SPLASH, SplashUpgrades.TREE, SplashTower.BASE,
                parts -> new SplashTower(parts.site(), parts.clock(), parts.published(), parts.arming(), parts.hits(),
                        parts.statuses(), parts.abilityBars(), c.enemies(), c.random())), c, x, y, paid);
    }

    public static ComposedTower<PulseTower> pulse(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.PULSE, PulseUpgrades.TREE, PulseTower.BASE,
                parts -> new PulseTower(parts.site(), parts.published(), parts.arming(), parts.hits(), c.enemies(),
                        c.waves())), c, x, y, paid);
    }

    public static ComposedTower<CinderTower> cinder(GameWorld c, int x, int y, int paid) {
        return new ComposedTower<>(new TowerBlueprint<>(Type.CINDER, CinderUpgrades.TREE, CinderTower.BASE,
                parts -> new CinderTower(parts.site(), parts.published(), parts.arming(), parts.hits(), c.enemies())),
                c, x, y, paid);
    }

    /** The buildable towers, each with its placement key and name; its price is its tower class's. */
    public enum Type {
        SNIPER(SniperTower.PRICE, 'q', "Sniper"),
        SPLASH(SplashTower.PRICE, 'w', "Burst"),
        MORTAR(MortarTower.PRICE, 'e', "Mortar"),
        CINDER(CinderTower.PRICE, 'r', "Scorcher"),
        SEEKER(SeekerTower.PRICE, 't', "Aerie"),
        PULSE(PulseTower.PRICE, 'y', "Obelisk"),
        AURA(AuraTower.PRICE, 'u', "Beacon");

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

        /** What the shop calls it. Display only: the constant, the class and every node id keep the old name. */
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
