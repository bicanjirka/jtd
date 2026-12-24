package td.tower.scorcher;

import td.board.BoardGeometry;
import td.enemy.EnemyRegistry;
import td.tower.TowerParts;
import td.tower.TowerStat;
import td.tower.upgrade.OwnedMechanics;
import td.zone.ZoneRoster;

import java.util.function.Supplier;

/** Puts a Scorcher together from its parts: what its fire does past the stream, and the caster of its captives. */
public final class ScorcherFactory {

    private ScorcherFactory() {
    }

    /**
     * A Scorcher from {@code parts}, holding {@code mechanics}: it pours into {@code enemies}, lays its ground among
     * {@code zones} and lets its captive fly across {@code board}.
     */
    public static ScorcherTower of(TowerParts parts, OwnedMechanics<ScorcherMechanic> mechanics,
                                   EnemyRegistry enemies, ZoneRoster zones, Supplier<BoardGeometry> board) {
        LingeringFire lingering = new LingeringFire(parts.site(), parts.clock(), parts.hits(), parts.published(), enemies,
                zones, board);
        ScorcherSpecCache specs = new ScorcherSpecCache(parts.site(), parts.published(), mechanics);
        ScorcherSpellCaster caster = new ScorcherSpellCaster(mechanics, specs::now, parts.published(), parts.abilityBars(),
                parts.site(), lingering.captives());
        return new ScorcherTower(parts.site(), parts.published(), parts.arming(), lingering, caster, specs, enemies,
                ScorcherTower.TANK + parts.mostUpgrades(TowerStat.TANK), mechanics);
    }
}
