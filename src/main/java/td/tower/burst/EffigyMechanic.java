package td.tower.burst;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityCharge;

import java.util.Optional;
import java.util.Set;

/**
 * Effigy: once its Souls are in, the Hexer binds the highest rank in range that has others round it a tower may see,
 * which then loses a share of all the health they lose. A spell of its own, no hex.
 */
public final class EffigyMechanic implements BurstMechanic {

    public static final int COST = 5;

    private final AbilityCharge charge = new AbilityCharge(Ability.of(EffectKind.EFFIGY, TowerTerm.SOUL, COST)
            .castByPlayer());
    private final float seconds;
    private final float share;
    private final float radiusCells;

    /**
     * An Effigy that holds for {@code seconds}: its enemy loses {@code share} of what every other enemy within
     * {@code radiusCells} of it loses.
     */
    public EffigyMechanic(float seconds, float share, float radiusCells) {
        this.seconds = seconds;
        this.share = share;
        this.radiusCells = radiusCells;
    }

    @Override
    public Optional<AbilityCharge> ability() {
        return Optional.of(this.charge);
    }

    @Override
    public Optional<BurstSpell> playerSpell() {
        return Optional.of(new BurstSpell.Effigy(this.seconds, this.share, this.radiusCells));
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.EFFIGY);
    }

    @Override
    public TermText describe() {
        return TermText.of("costs " + COST + " ").plus(TowerTerm.SOUL).plus("s: binds the enemy in range of the highest"
                + " rank, the healthiest among equals, with another visible enemy within "
                + TermNumbers.cells(this.radiusCells) + " in an ").plus(EffectKind.EFFIGY).plus(" for "
                + TermNumbers.seconds(this.seconds) + ": it also loses " + TermNumbers.percent(this.share)
                + " of the health every other enemy within " + TermNumbers.cells(this.radiusCells) + " of it loses, as magic ")
                .plus(TowerTerm.TRUE_DAMAGE).plus(" that goes past ").plus(EffectKind.SHIELD).plus("; what an ")
                .plus(EffectKind.EFFIGY).plus(" passes on is never passed on again, and an enemy carries one; it is no ")
                .plus(TowerTerm.HEX).plus(": an enemy it binds is not hexed");
    }
}
