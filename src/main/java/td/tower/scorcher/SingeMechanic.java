package td.tower.scorcher;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

import java.util.Set;

/** Singe: the stream leaves what it touches Singed, the Scorcher's own debuff, its share worth {@code stacks}. */
public final class SingeMechanic implements ScorcherMechanic {

    /** The stream's Singe outlasts its last touch by this, so an enemy at the cone's edge keeps it as the head turns. */
    public static final int LINGER_TICKS = Math.round(TickRate.TICKS_PER_SECOND / 2f);

    private final int stacks;

    public SingeMechanic(int stacks) {
        this.stacks = stacks;
    }

    @Override
    public ScorcherSpec refineSpec(ScorcherSpec spec) {
        return spec.withSinge(this.stacks);
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.SINGED);
    }

    @Override
    public TermText describe() {
        String worth = this.stacks > 1 ? ", worth " + this.stacks + " stacks instead of one," : "";
        return TermText.of("its stream gives its own share of ").plus(EffectKind.SINGED)
                .plus(worth + " while it touches, and "
                        + TermNumbers.seconds(LINGER_TICKS / TickRate.TICKS_PER_SECOND) + " after");
    }
}
