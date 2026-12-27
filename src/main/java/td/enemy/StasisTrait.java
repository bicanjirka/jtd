package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

/**
 * Held out of time: of every hit, every tick of damage over time and all true damage it takes only {@code lets} of what it would, and its
 * armor and magic resist rise by {@code hardens}, said as one. A class rather than a record so the bundle the sheet
 * re-reads is built once.
 */
public final class StasisTrait implements Trait {

    private final FightGuard guard;
    private final float hardens;
    private final StatModifiers<EnemyStat> modifiers;

    /** {@code lets} of the damage it would take, 0 to 1; {@code hardens} points more armor and magic resist. */
    public StasisTrait(float lets, float hardens) {
        if (hardens < 0f) {
            throw new IllegalArgumentException("A stasis never softens, was " + hardens);
        }
        this.guard = FightGuard.againstAll(lets);
        this.hardens = hardens;
        this.modifiers = this.guard.modifiers()
                .and(EnemyStat.ARMOR, StatModifier.flat(hardens))
                .and(EnemyStat.MAGIC_RESIST, StatModifier.flat(hardens));
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        return this.modifiers;
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.STASIS, TermText.of("takes " + TermNumbers.percent(1f - this.guard.lets())
                + " less damage, true damage as much as any, and its armor and magic resist rise by " + TermNumbers.whole(this.hardens)));
    }
}
