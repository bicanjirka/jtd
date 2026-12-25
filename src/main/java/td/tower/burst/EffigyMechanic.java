package td.tower.burst;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;

import java.util.Optional;
import java.util.Set;

/**
 * Effigy: the Hexer binds the enemy the player casts it on, which then loses a share of all the health the others round
 * it lose. A spell of its own, no hex.
 */
public final class EffigyMechanic implements BurstMechanic {

    static final float COOLDOWN_SECONDS = 40f;

    private static final Cooldown COOLDOWN = Cooldown.of(EffectKind.EFFIGY, COOLDOWN_SECONDS,
            WispYield.shortens("soul"));

    // Asked for every tick: kept, so asking builds nothing.
    private final Optional<SpellCooldown> cooldown = Optional.of(new SpellCooldown(COOLDOWN));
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
    public Optional<SpellCooldown> cooldown() {
        return this.cooldown;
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
        return TermText.of("binds the enemy it is cast on, anywhere in"
                        + " sight, for " + TermNumbers.seconds(this.seconds) + ": it also loses "
                        + TermNumbers.percent(this.share) + " of the health every other enemy within "
                        + TermNumbers.cells(this.radiusCells) + " of it loses, as magic ")
                .plus(TowerTerm.TRUE_DAMAGE).plus(" that goes past ").plus(EffectKind.SHIELD)
                .plus("; an enemy carries one ").plus(EffectKind.EFFIGY).plus(" at a time, and it is no ").plus(TowerTerm.HEX).plus("; ").plus(COOLDOWN.words());
    }
}
