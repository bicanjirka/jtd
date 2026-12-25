package td.tower.sniper;

import td.enemy.CastWatch;
import td.enemy.EnemyRegistry;
import td.tower.TowerParts;
import td.tower.upgrade.OwnedMechanics;
import td.util.RandomSource;

import java.util.Map;

/** Puts a Sniper together from its parts: its steady aim, its shots, its spells and its sheet, each told the others. */
public final class SniperFactory {

    private SniperFactory() {
    }

    /**
     * A Sniper from {@code parts}, holding {@code mechanics} and showing the barrel {@code barrels} names for the
     * node it bought: it shoots at {@code enemies}, breaks what {@code casts} watches, and rolls on {@code random}.
     */
    public static SniperTower of(TowerParts parts, OwnedMechanics<SniperMechanic> mechanics,
                                 Map<String, BarrelKind> barrels, EnemyRegistry enemies, CastWatch casts, RandomSource random) {
        SteadyAim aim = new SteadyAim(parts.published(), parts.tree());
        SniperFlights flights = new SniperFlights(parts.site(), parts.clock(), enemies, random, parts.arming(),
                parts.hits(), mechanics, parts.abilityBars(), parts.cooldowns());
        SniperRifle rifle = new SniperRifle(parts.published(), parts.arming(), aim, flights, mechanics);
        SniperSights sights = new SniperSights(parts.site(), parts.published(), enemies);
        SniperSpells spells = new SniperSpells(parts.site(), parts.abilityBars(), parts.cooldowns(), parts.clock(), casts,
                sights, rifle);
        SniperChase chase = new SniperChase(sights, mechanics);
        return new SniperTower(parts.site(), parts.published(), mechanics, aim, flights, rifle, spells,
                new SniperSpellCaster(mechanics, parts.cooldowns(), spells, sights, parts.site()), chase,
                new SniperSheet(aim, mechanics, sights::spec),
                new SniperTells(parts.arming(), parts.statuses(), mechanics, chase::target,
                        () -> BarrelKind.of(parts.published().upgrades().owned(), barrels)));
    }
}
