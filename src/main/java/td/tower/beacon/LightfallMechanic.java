package td.tower.beacon;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityUnits;
import td.util.TickRate;

import java.util.Optional;
import java.util.Set;

/**
 * Lightfall: the player throws the Beacon's light anywhere for a while, charged by the hits that land from the towers in
 * its own light.
 */
public final class LightfallMechanic implements BeaconMechanic {

    static final int COST = 5;
    /** What each hit that lands from a tower in its own light puts into the bar. */
    static final AbilityUnits HIT_UNITS = AbilityUnits.of(0.05f);
    /** How many hits that land earn one unit of the bar, as the texts say it. */
    public static final int HITS_PER_UNIT = Math.toIntExact(AbilityUnits.whole(1).parts() / HIT_UNITS.parts());
    /** How long a thrown light stands. */
    static final int TICKS = Math.round(5f * TickRate.TICKS_PER_SECOND);

    // Asked for every tick: one kept, so asking builds nothing.
    private final Optional<AbilityCharge> charge = Optional.of(new AbilityCharge(
            Ability.of(TowerTerm.LIGHTFALL, TowerTerm.RADIANCE, COST).castByPlayer()));

    @Override
    public Optional<AbilityCharge> ability() {
        return this.charge;
    }

    @Override
    public Set<Term> applies() {
        return Set.of(TowerTerm.LIT, EffectKind.REVEALED);
    }

    @Override
    public TermText describe() {
        return TermText.of("costs " + COST + " ").plus(TowerTerm.RADIANCE).plus(": throws its ").plus(TowerTerm.LIGHT)
                .plus(" where the player casts it, for " + TermNumbers.seconds(TICKS / TickRate.TICKS_PER_SECOND)
                        + ", without its ").plus(TowerTerm.SPOTLIGHT).plus(", its ").plus(TowerTerm.WATCHMAN)
                .plus(" and its lessons");
    }
}
