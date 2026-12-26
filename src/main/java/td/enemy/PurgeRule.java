package td.enemy;

import td.effect.Cleanse;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

import java.util.List;

/**
 * Lifts whole debuffs off its enemy each time it is set off, as many as the phase of its fight says, and gives it an
 * even share of {@code heal} for each it did not find.
 *
 * @param byPhase how many it lifts in each phase, the first phase's first; the last holds for every phase after
 */
public record PurgeRule(List<Integer> byPhase, HealTemplate heal) implements CastMechanic {

    /** What it lifts, one at a time. */
    static final Cleanse LIFTS = Cleanse.strongestAffliction();

    public PurgeRule {
        byPhase = List.copyOf(byPhase);
        if (byPhase.isEmpty() || byPhase.stream().anyMatch(lifts -> lifts < 1)) {
            throw new IllegalArgumentException("A purge must lift something in every phase: " + byPhase);
        }
    }

    /** How many it lifts in {@code phase}, the first being 0. */
    public int liftsIn(int phase) {
        return this.byPhase.get(Math.min(phase, this.byPhase.size() - 1));
    }

    /** Whether it would find too little on {@code mob} as it is now, and so heal it. */
    public boolean wouldHeal(DefinedEnemyMob mob) {
        int found = 0;
        for (EffectKind kind : mob.activeEffectKinds()) {
            if (LIFTS.looksFor(kind)) {
                found++;
            }
        }
        return found < this.liftsIn(mob.appearance().phase().reached());
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobPurges();
    }

    @Override
    public boolean cast(MobAbilityContext cast) {
        cast.caster().mechanics().find(MobPurges.class)
                .ifPresent(purges -> purges.purge(cast.caster(), this, cast.source(), cast.gameTime()));
        return true;
    }

    @Override
    public CastFamily family() {
        return CastFamily.HEAL;
    }

    @Override
    public boolean appliesEffects() {
        return true;
    }

    @Override
    public TermText says(AbilityText.Words words) {
        StringBuilder later = new StringBuilder();
        for (int phase = 1; phase < this.byPhase.size(); phase++) {
            later.append(", ").append(TermNumbers.number(this.byPhase.get(phase))).append(" ").append(PhaseSpan.from(phase).told());
        }
        return TermText.of("lifts ").plus(LIFTS.describe()).plus(" from itself whole" + later + ", and shares out a ")
                .plus(EffectKind.HEAL).plus(" of ").plus(GivenEffectText.healOf(this.heal))
                .plus(" among them: it gains the part of each it does not find");
    }
}
