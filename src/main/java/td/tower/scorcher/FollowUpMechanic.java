package td.tower.scorcher;

import td.term.Term;
import td.term.TermText;

import java.util.Set;

/** What a captive's follow-up adds to the stream of the fuel it comes after, whose pool is {@code pool}. */
public final class FollowUpMechanic implements ScorcherMechanic {

    private final CaptiveFollowUp followUp;
    private final Term pool;

    public FollowUpMechanic(CaptiveFollowUp followUp, Term pool) {
        this.followUp = followUp;
        this.pool = pool;
    }

    @Override
    public ScorcherSpec refineSpec(ScorcherSpec spec) {
        return spec.withFollowUp(this.followUp);
    }

    @Override
    public Set<Term> applies() {
        return this.followUp.applies();
    }

    @Override
    public TermText describe() {
        return this.followUp.describe(this.pool);
    }
}
