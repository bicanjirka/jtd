package td.tower.mortar;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityUnits;

import java.util.Optional;

/**
 * Air Strike: a plane flies the line the player draws and drops a fixed row of the Mortar's shells, charged by the
 * Mortar's shells that hurt an enemy.
 */
public final class AirStrikeMechanic implements MortarMechanic {

    static final int COST = 5;
    /** How many shells that hurt an enemy earn one unit of the bar. */
    public static final int SHELLS_PER_UNIT = 3;
    /** What a shell that hurt an enemy earns, rounded up so that a whole unit's shells fill one. */
    static final AbilityUnits SHELL_UNITS = new AbilityUnits(
            Math.ceilDiv(AbilityUnits.whole(1).parts(), SHELLS_PER_UNIT));
    /** How far the last shell lands from the first, however many fall between them. */
    static final float SPREAD_CELLS = 4f;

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
                .plus(": a plane flies the line the player draws and drops a Normal, a ").plus(TowerTerm.HEAVY_SHELL)
                .plus(" and a Normal over " + TermNumbers.cells(SPREAD_CELLS) + " round where it is pressed; while its"
                        + " kinds never repeat, four shells with its ").plus(TowerTerm.FLARE)
                .plus(" and payload among them, and while its Heavies fuse, one ").plus(TowerTerm.NUKE_SHELL);
    }
}
