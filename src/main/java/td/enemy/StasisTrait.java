package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

/**
 * Held out of time: of every hit and every tick of damage over time it takes only {@code lets} of what it would, and its
 * armor and magic resist rise by {@code hardens}, said as one. A class rather than a record so the bundle the sheet
 * re-reads is built once.
 */
public final class StasisTrait implements Trait {

    private final float lets;
    private final float hardens;
    // The periodic stat is left alone: damage over time is scaled by its type's stat and then by that one, so halving
    // both would quarter it.
    private final StatModifiers<EnemyStat> modifiers;

    /** {@code lets} of the damage it would take, 0 to 1; {@code hardens} points more armor and magic resist. */
    public StasisTrait(float lets, float hardens) {
        if (lets <= 0f || lets > 1f || hardens < 0f) {
            throw new IllegalArgumentException("A stasis lets some damage through and hardens, was " + lets + ", " + hardens);
        }
        this.lets = lets;
        this.hardens = hardens;
        this.modifiers = StatModifiers.of(EnemyStat.PHYSICAL_DAMAGE_TAKEN, StatModifier.times(lets))
                .and(EnemyStat.MAGIC_DAMAGE_TAKEN, StatModifier.times(lets))
                .and(EnemyStat.ARMOR, StatModifier.flat(hardens))
                .and(EnemyStat.MAGIC_RESIST, StatModifier.flat(hardens));
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        return this.modifiers;
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.STASIS, TermText.of("takes " + TermNumbers.percent(1f - this.lets)
                + " less damage, and its armor and magic resist rise by " + TermNumbers.whole(this.hardens)));
    }
}
