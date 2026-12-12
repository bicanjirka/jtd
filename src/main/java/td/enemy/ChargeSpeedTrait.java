package td.enemy;

import td.effect.EffectKind;
import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

import java.util.Optional;
import java.util.Set;

/**
 * While it charges a wall ({@link WallChargeRule}) it runs faster the longer it has run: {@code perSecond} of its speed
 * more each second, up to {@code most} times it; no slow takes hold meanwhile.
 */
public record ChargeSpeedTrait(float perSecond, float most) implements Trait {

    private static final Set<EffectKind> SLOWS = Set.of(EffectKind.CHILL, EffectKind.TARRED, EffectKind.DRAGGED,
            EffectKind.ANCHORED);

    public ChargeSpeedTrait {
        if (perSecond <= 0f || most < 1f) {
            throw new IllegalArgumentException("A charge grows: " + perSecond + " up to " + most);
        }
    }

    /** What its speed is multiplied by once it has charged {@code ticks}. */
    public float factorAfter(int ticks) {
        return Math.min(this.most, 1f + this.perSecond * ticks / TickRate.TICKS_PER_SECOND);
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        return this.worksIn(context) ? StatModifiers.of(EnemyStat.MOVE_SPEED, StatModifier.times(this.factorAfter(context.spurredTicks())))
                : StatModifiers.none();
    }

    @Override
    public Optional<ImmunityScope> immunityTo(EffectKind kind) {
        return SLOWS.contains(kind) ? Optional.of(ImmunityScope.WHILE_SPURRED) : Optional.empty();
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return context.spurred();
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.BLOODLUST, TermText.of("while it charges a wall, ").plus(EnemyStat.MOVE_SPEED)
                .plus(" " + TermNumbers.signedPercent(this.perSecond) + " each second, up to " + TermNumbers.times(this.most)
                        + ", and no slow takes hold"));
    }
}
