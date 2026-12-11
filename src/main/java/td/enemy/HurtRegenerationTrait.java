package td.enemy;

import td.damage.DamageUnits;
import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

/**
 * Regrows the faster the more it has lost: for each tenth of its health it is missing now, {@code pointsPerTenth} back
 * every second.
 *
 * @param healthShare the share of its full health it regrows a second for each tenth, worth nothing until
 *                    {@link #sizedFor} sizes it
 */
public record HurtRegenerationTrait(float healthShare, float pointsPerTenth) implements Trait {

    private static final int STEPS = 10;
    /** So that a health of exactly a tenth less counts as it, whatever a float makes of it. */
    private static final float ROUNDING = 1e-4f;

    /** Regrows {@code share} of its full health a second for each tenth it is missing. */
    public static HurtRegenerationTrait ofHealth(float share) {
        return new HurtRegenerationTrait(share, 0f);
    }

    @Override
    public HurtRegenerationTrait sizedFor(int healthPoints) {
        return new HurtRegenerationTrait(0f, this.pointsPerTenth + this.healthShare * healthPoints);
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        int tenths = (int) ((1f - context.healthFraction()) * STEPS + ROUNDING);
        return StatModifiers.of(EnemyStat.REGENERATION,
                StatModifier.flat(tenths * this.pointsPerTenth * DamageUnits.PER_POINT / TickRate.TICKS_PER_SECOND));
    }

    @Override
    public TraitEntry entry() {
        String each = this.healthShare > 0f ? TermNumbers.number(100f * this.healthShare) + "% of its full health"
                : TermNumbers.number(this.pointsPerTenth) + " health";
        return TraitEntry.of(TraitTerm.REGENERATION,
                TermText.of("heals " + each + " a second for each " + TermNumbers.percent(1f / STEPS) + " of its health it is missing"));
    }
}
