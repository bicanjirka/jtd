package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

/** Changes {@code stat} by {@code perMark} for each tenth of its health it has ever lost, a tenth healed back included. */
public record HurtMarksTrait(TraitTerm term, EnemyStat stat, StatModifier perMark) implements Trait {

    private static final int MARKS = 10;

    /** {@code amount} points of {@code stat} more at each mark. */
    public static HurtMarksTrait points(TraitTerm term, EnemyStat stat, float amount) {
        return new HurtMarksTrait(term, stat, StatModifier.flat(amount));
    }

    /** {@code share} of its {@code stat} more at each mark. */
    public static HurtMarksTrait percent(TraitTerm term, EnemyStat stat, float share) {
        return new HurtMarksTrait(term, stat, StatModifier.percent(share));
    }

    /** How many marks an enemy has passed whose health has been down to {@code lowest} of full. */
    static int passedAt(float lowest) {
        return MARKS - (int) Math.ceil(lowest * MARKS);
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        int passed = passedAt(context.healthLowest());
        StatModifier change = StatModifier.none();
        for (int i = 0; i < passed; i++) {
            change = change.plus(this.perMark);
        }
        return StatModifiers.of(this.stat, change);
    }

    @Override
    public TraitEntry entry() {
        String amount = this.perMark.flat() == 0f ? TermNumbers.signedPercent(this.perMark.percentAdd())
                : TermNumbers.signed(this.perMark.flat());
        return TraitEntry.of(this.term, TermText.of(this.stat).plus(" " + amount + " for each "
                + TermNumbers.percent(1f / MARKS) + " of its health it has ever lost, and no heal takes that back"));
    }
}
