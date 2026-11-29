package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.stat.StatWording;
import td.term.Term;
import td.term.TermText;

import java.util.Locale;

/**
 * The same change to one stat on every mob, named after what gave it, so the stat's row says where its number came
 * from and the base stays the enemy's own. A class rather than a record so the bundle the sheet re-reads is built once.
 */
public final class FixedStatTrait implements Trait {

    // No stat a fixed trait changes is stored in pixels, so the board's cell size never reaches its wording.
    private static final StatWording WORDING = new StatWording(1f);

    private final Term source;
    private final EnemyStat stat;
    private final StatModifier modifier;
    private final StatModifiers<EnemyStat> modifiers;

    /** {@code modifier} on {@code stat}, in the units the stat holds, named after {@code source}. */
    public FixedStatTrait(Term source, EnemyStat stat, StatModifier modifier) {
        this.source = source;
        this.stat = stat;
        this.modifier = modifier;
        this.modifiers = StatModifiers.of(stat, modifier);
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        return this.modifiers;
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(this.source, TermText.of(WORDING.change(this.stat, this.modifier) + " "
                + this.stat.title().toLowerCase(Locale.ROOT)));
    }
}
