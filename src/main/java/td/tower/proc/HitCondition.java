package td.tower.proc;

import td.effect.EffectKind;
import td.term.TermText;

import java.util.List;
import java.util.Set;

/** When a hit bonus applies; each record decides it and says it in words. */
public sealed interface HitCondition {

    boolean holds(HitContext context);

    /** When it holds, after what it adds: "against Elite and Boss enemies". Empty for every hit. */
    TermText describe();

    /** Whether it holds on every hit, so that what it adds is known before a target is picked. */
    default boolean everyHit() {
        return false;
    }

    /** Every hit. */
    record Always() implements HitCondition {
        @Override
        public boolean holds(HitContext context) {
            return true;
        }

        @Override
        public boolean everyHit() {
            return true;
        }

        @Override
        public TermText describe() {
            return TermText.empty();
        }
    }

    /** A target under any of {@code kinds}. */
    record TargetHasAnyOf(Set<EffectKind> kinds) implements HitCondition {
        @Override
        public boolean holds(HitContext context) {
            for (EffectKind kind : this.kinds) {
                if (context.target().hasEffect(kind)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public TermText describe() {
            return TermText.of("against an enemy with ").plus(ProcText.kinds(this.kinds, "or"));
        }
    }

    /** A hit of one of {@code kinds}. */
    record HitKindIn(Set<HitKind> kinds) implements HitCondition {
        @Override
        public boolean holds(HitContext context) {
            return this.kinds.contains(context.kind());
        }

        @Override
        public TermText describe() {
            return TermText.of("on ").plus(ProcText.hits(this.kinds, "and", ProcText::plural));
        }
    }

    /** Every one of {@code conditions}. */
    record All(List<HitCondition> conditions) implements HitCondition {
        @Override
        public boolean holds(HitContext context) {
            for (HitCondition condition : this.conditions) {
                if (!condition.holds(context)) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public TermText describe() {
            return TermText.join(" ", this.conditions.stream().map(HitCondition::describe).toList());
        }
    }
}
