package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.Set;

/**
 * Runs {@code faster} where its {@link RunTrail} of the lap before lies, {@code 0.5} being half again as fast; nothing
 * ever takes its speed past {@code most} times its base.
 */
public record TrailTrait(float faster, float most) implements Trait {

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        StatModifier held = StatModifier.capAtShareOfBase(this.most);
        return StatModifiers.of(EnemyStat.MOVE_SPEED,
                this.worksIn(context) ? held.plus(StatModifier.times(1f + this.faster)) : held);
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return context.onTrail();
    }

    @Override
    public Set<TraitInput> reads() {
        return Set.of(TraitInput.TRAIL);
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.BEATEN_TRACK, TermText.of("leaves a line wherever nothing slows or stops it; along that of the lap before, ")
                .plus(EnemyStat.MOVE_SPEED).plus(" " + TermNumbers.signedPercent(this.faster) + "; never more than "
                        + TermNumbers.times(this.most) + " its own"));
    }
}
