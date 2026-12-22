package td.tower.mortar;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityUnits;

import java.util.Optional;

/**
 * Air Strike: a plane flies the line the player draws and drops shells drawn as the magazine draws them, charged by the
 * Mortar's shells that hurt an enemy.
 */
public final class AirStrikeMechanic implements MortarMechanic {

    static final int COST = 5;
    /** How many shells that hurt an enemy earn one unit of the bar. */
    public static final int SHELLS_PER_UNIT = 3;
    /** What a shell that hurt an enemy earns, rounded up so that a whole unit's shells fill one. */
    static final AbilityUnits SHELL_UNITS = new AbilityUnits(
            Math.ceilDiv(AbilityUnits.whole(1).parts(), SHELLS_PER_UNIT));
    /** How many shells a strike drops without Rich Mix or Fusion. */
    static final int SHELLS = 3;
    static final float GAP_CELLS = 2f;

    // Asked for every tick: one kept, so asking builds nothing.
    private final Optional<AbilityCharge> charge = Optional.of(new AbilityCharge(
            Ability.of(TowerTerm.AIR_STRIKE, TowerTerm.RANGING, COST).castByPlayer()));

    @Override
    public Optional<AbilityCharge> ability() {
        return this.charge;
    }

    @Override
    public TermText describe() {
        return TermText.of("costs " + COST + " ").plus(TowerTerm.RANGING)
                .plus(", earned by " + COST * SHELLS_PER_UNIT + " of its shells that hurt an enemy: ")
                .plus(TowerTerm.AIR_STRIKE).plus(", a plane that flies the line the player draws and drops " + SHELLS
                        + " shells drawn as its magazine draws them, " + TermNumbers.cells(GAP_CELLS)
                        + " apart from where the line starts; one of each kind it owns while its kinds never repeat, and"
                        + " while its Heavies fuse one ").plus(TowerTerm.NUKE_SHELL).plus(" where the line starts");
    }
}
