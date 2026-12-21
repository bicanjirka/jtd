package td.tower.burst;

import td.enemy.EnemyRegistry;
import td.tower.AbilityBars;
import td.tower.ShotArming;
import td.tower.TowerHits;
import td.tower.TowerParts;
import td.tower.TowerStatuses;

import java.util.function.Supplier;

/**
 * The parts a Burst fights with, wired to each other once: the Arc and the Stormcaller's lightning, the fork's
 * passive, the stones' blasts, the Hexer's hexes, the Storm Clouds, the Effigies, and the casts that reach them.
 */
record BurstParts(BurstPassive passive, BurstLightning lightning, BurstBlasts blasts, BurstHexes hexes,
                  BurstClouds clouds, BurstEffigies effigies, BurstCasts casts) {

    /** The parts of a Burst built from {@code parts}, fighting {@code enemies}, as {@code spec} makes it now. */
    static BurstParts of(TowerParts parts, EnemyRegistry enemies, Supplier<BurstSpec> spec) {
        ShotArming arming = parts.arming();
        TowerHits hits = parts.hits();
        TowerStatuses statuses = parts.statuses();
        AbilityBars bars = parts.abilityBars();
        BurstPassive passive = new BurstPassive(parts.site(), parts.clock(), enemies, parts.published(), hits, bars);
        BurstLightning lightning = new BurstLightning(parts.site(), parts.clock(), enemies, arming, hits, bars, passive);
        BurstBlasts blasts = new BurstBlasts(parts.site(), parts.clock(), enemies, arming, statuses, hits, passive,
                lightning);
        BurstHexes hexes = new BurstHexes(parts.site(), parts.clock(), enemies, parts.published(), hits, spec);
        BurstClouds clouds = new BurstClouds(parts.site(), parts.clock(), enemies, parts.published(), lightning);
        BurstEffigies effigies = new BurstEffigies(parts.site(), enemies, parts.published(), hits);
        BurstCasts casts = new BurstCasts(parts.clock(), parts.published(), statuses, bars, lightning, hexes, clouds,
                effigies);
        return new BurstParts(passive, lightning, blasts, hexes, clouds, effigies, casts);
    }
}
