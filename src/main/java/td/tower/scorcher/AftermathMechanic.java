package td.tower.scorcher;

import td.term.Term;
import td.term.TermText;

import java.util.Set;

/** A captive's second follow-up: what its fire does once it is over, its pool being {@code pool}. */
public final class AftermathMechanic implements ScorcherMechanic {

    private final Aftermath aftermath;
    private final Term pool;

    public AftermathMechanic(Aftermath aftermath, Term pool) {
        this.aftermath = aftermath;
        this.pool = pool;
    }

    @Override
    public ScorcherSpec refineSpec(ScorcherSpec spec) {
        return spec.withAftermath(this.aftermath);
    }

    @Override
    public Set<Term> applies() {
        return this.aftermath.applies(this.pool);
    }

    @Override
    public TermText describe() {
        return this.aftermath.describe(this.pool);
    }
}
