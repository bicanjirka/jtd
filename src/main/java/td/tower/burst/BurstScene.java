package td.tower.burst;

import td.enemy.EnemyRegistry;
import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;

import java.util.List;
import java.util.function.Supplier;

/**
 * What a frame reads of a Burst: what its parts have in flight, hold and struck lately. Each answer is a fresh copy,
 * so the frame keeps nothing of the parts.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class BurstScene {

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final EnemyRegistry enemies;
    private final BurstBlasts blasts;
    private final BurstLightning lightning;
    private final BurstPassive passive;
    private final BurstHexes hexes;
    private final BurstClouds clouds;
    private final BurstEffigies effigies;
    private final Supplier<BurstSpec> spec;

    BurstScene(TowerSite site, TowerStatPublisher published, EnemyRegistry enemies, BurstBlasts blasts,
               BurstLightning lightning, BurstPassive passive, BurstHexes hexes, BurstClouds clouds,
               BurstEffigies effigies, Supplier<BurstSpec> spec) {
        this.site = site;
        this.published = published;
        this.enemies = enemies;
        this.blasts = blasts;
        this.lightning = lightning;
        this.passive = passive;
        this.hexes = hexes;
        this.clouds = clouds;
        this.effigies = effigies;
        this.spec = spec;
    }

    /** The stones in flight, oldest first. */
    public List<Stone> stonesInFlight() {
        return this.blasts.inFlight();
    }

    /** The curses on their way. */
    public List<Curse> cursesInFlight() {
        return this.hexes.cursesInFlight();
    }

    /** Each hex it holds on a living enemy, and how strong it is now. */
    public List<HexHold> heldHexes() {
        return this.hexes.held(this.spec.get().hexes());
    }

    /** The Dooms that paid out in the last moments. */
    public List<DoomBite> recentDoomBites() {
        return this.hexes.recentBites();
    }

    /** The Backlash strikes of the last moments. */
    public List<BacklashStrike> recentBacklashStrikes() {
        return this.hexes.recentStrikes();
    }

    /** The Storm Clouds overhead. */
    public List<StormCloud> cloudsOverhead() {
        return this.clouds.overhead();
    }

    /** The enemies it has bound in an Effigy. */
    public List<EffigyHold> effigies() {
        return this.effigies.held();
    }

    /** The souls and sparks flying home. */
    public List<Wisp> wispsInFlight() {
        return this.passive.wispsInFlight();
    }

    /** The blasts that landed in the last moments. */
    public List<Blast> recentBlasts() {
        return this.blasts.recent();
    }

    /** The bolts that struck in the last moments: the Arc's jumps and the casts. */
    public List<Bolt> recentBolts() {
        return this.lightning.recentBolts();
    }

    /** Whether an enemy it may aim at stands in its range. */
    public boolean seesAnEnemy() {
        return InRangeTargetQuery.visible(this.site.centerX(), this.site.centerY(), this.published.stats().rangeReal())
                .anyIn(this.enemies);
    }
}
