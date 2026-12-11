package td.enemy;

import td.effect.EffectKind;
import td.term.TermText;

import java.util.Optional;

/** {@code kind} never takes hold on this enemy. */
public record ImmunityTrait(EffectKind kind) implements Trait {

    @Override
    public Optional<ImmunityScope> immunityTo(EffectKind incoming) {
        return incoming == this.kind ? Optional.of(ImmunityScope.ALWAYS) : Optional.empty();
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.immunity(this.kind, TermText.of("immune to ").plus(this.kind));
    }
}
