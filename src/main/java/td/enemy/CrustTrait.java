package td.enemy;

import td.effect.EffectKind;
import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.Set;

/** A crust over its body that cold opens: whole while warm, thinner while chilled, and gone while frozen. */
public final class CrustTrait implements Trait {

    private final Layer warm;
    private final Layer chilled;

    public CrustTrait(Layer warm, Layer chilled) {
        this.warm = warm;
        this.chilled = chilled;
    }

    /** What one state of the crust adds: {@code proof} of armor and of magic resist, and resilience. */
    public record Layer(float proof, float resilience, StatModifiers<EnemyStat> modifiers) {

        public static Layer of(float proof, float resilience) {
            return new Layer(proof, resilience, StatModifiers.of(EnemyStat.ARMOR, StatModifier.flat(proof))
                    .and(EnemyStat.MAGIC_RESIST, StatModifier.flat(proof))
                    .and(EnemyStat.RESILIENCE, StatModifier.flat(resilience)));
        }

        private String describe() {
            return TermNumbers.signed(this.proof) + " armor and magic resist and " + TermNumbers.signed(this.resilience)
                    + " resilience";
        }
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        if (!this.worksIn(context)) {
            return StatModifiers.none();
        }
        return (context.effects().contains(EffectKind.CHILL) ? this.chilled : this.warm).modifiers();
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return !context.effects().contains(EffectKind.FREEZE);
    }

    @Override
    public Set<TraitInput> reads() {
        return Set.of(TraitInput.EFFECTS);
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.CRUST, TermText.of(this.warm.describe() + "; under ").plus(EffectKind.CHILL)
                .plus(" " + this.chilled.describe() + "; under ").plus(EffectKind.FREEZE).plus(" none"));
    }
}
