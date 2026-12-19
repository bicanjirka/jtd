package td.tower.burst;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;

import java.util.Set;

/**
 * What a spell hits or hexes is left Vulnerable: for as long as its hex lasts, or a while after its lightning. A spell
 * is any ability that costs the Burst's currencies, so one added later is a spell without naming it.
 */
public final class SpellMarkMechanic implements BurstMechanic {

    /** How long a spell's lightning leaves its enemy Vulnerable, in seconds. */
    public static final float JOLT_SECONDS = 5f;

    private static final Set<Term> SPELL_CURRENCIES = Set.of(TowerTerm.SPARK, TowerTerm.SOUL);

    /** Whether {@code ability} is a spell: it costs Sparks or Souls. */
    public static boolean isSpell(Ability ability) {
        return SPELL_CURRENCIES.contains(ability.currency());
    }

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withSpellsMarking();
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.VULNERABLE);
    }

    @Override
    public TermText describe() {
        return TermText.of(EffectKind.VULNERABLE).plus(" on every enemy a spell (an ability that costs ")
                .plus(TowerTerm.SPARK).plus("s or ").plus(TowerTerm.SOUL).plus("s) hits, hexes or binds: while its ")
                .plus(TowerTerm.HEX).plus(" or ").plus(EffectKind.EFFIGY).plus(" lasts, or for " + TermNumbers.seconds(JOLT_SECONDS)
                        + " after its lightning");
    }
}
