package td.tower.burst;

import td.enemy.EnemyRegistry;
import td.tower.AbilityBars;
import td.tower.ShotArming;
import td.tower.TowerHits;
import td.tower.TowerParts;
import td.tower.TowerStatuses;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.RandomSelector;
import td.tower.upgrade.OwnedMechanics;
import td.util.RandomSource;

/** Puts a Burst together from its parts: the lightning, the passive, the stones, the hexes and the casts that reach them. */
public final class BurstFactory {

    private BurstFactory() {
    }

    /** A Burst from {@code parts}, holding {@code mechanics}: it blasts {@code enemies} and rolls on {@code random}. */
    public static BurstTower of(TowerParts parts, OwnedMechanics<BurstMechanic> mechanics, EnemyRegistry enemies,
                                RandomSource random) {
        BurstSpecs specs = new BurstSpecs(parts.site(), parts.published(), mechanics);
        ShotArming arming = parts.arming();
        TowerHits hits = parts.hits();
        TowerStatuses statuses = parts.statuses();
        AbilityBars bars = parts.abilityBars();
        BurstPassive passive = new BurstPassive(parts.site(), parts.clock(), enemies, parts.published(), hits, bars,
                parts.cooldowns());
        BurstLightning lightning = new BurstLightning(parts.site(), parts.clock(), enemies, arming, hits, passive);
        BurstBlasts blasts = new BurstBlasts(parts.site(), parts.clock(), enemies, arming, statuses, hits, passive,
                lightning);
        BurstHexes hexes = new BurstHexes(parts.site(), parts.clock(), enemies, parts.published(), hits, specs::now);
        BurstClouds clouds = new BurstClouds(parts.site(), parts.clock(), enemies, parts.published(), lightning);
        BurstEffigies effigies = new BurstEffigies(parts.site(), enemies, parts.published(), hits, hexes);
        BurstCasts casts = new BurstCasts(parts.clock(), parts.published(), statuses, bars, lightning, hexes);
        return new BurstTower(mechanics, parts.published(), enemies, PreferringSelector.priority(new RandomSelector(random)),
                specs, blasts, lightning, passive, hexes, clouds, effigies, casts,
                new BurstScene(parts.site(), parts.published(), enemies, blasts, lightning, passive, hexes, clouds, effigies,
                        specs::now),
                new BurstSpellCaster(mechanics, specs::now, enemies, parts.cooldowns(), clouds, effigies, casts));
    }
}
