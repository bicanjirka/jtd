package td.tower.sniper;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.targeting.ExecuteThreshold;
import td.util.ThreadConfined;

import java.util.Optional;

/** Executioner: a crit that leaves an enemy of a rank the line does not spare under a sliver of health kills it outright. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class ExecutionerMechanic implements SniperMechanic {

    private final ExecuteThreshold line;
    private int executions;

    ExecutionerMechanic(ExecuteThreshold line) {
        this.line = line;
    }

    @Override
    public ShotResult settle(ShotResult result, ShotActions actions) {
        if (!result.critical() || result.killed() || !this.line.executes(result.target())) {
            return result;
        }
        boolean executed = actions.execute(result.target());
        if (executed) {
            this.executions++;
        }
        return result.settledAs(true, executed);
    }

    @Override
    public Optional<ExecutionTally> executions() {
        return Optional.of(new ExecutionTally(this.line, this.executions));
    }

    @Override
    public TermText describe() {
        return TermText.of("a crit that leaves an enemy ranked below " + this.line.sparedFrom().title() + " under "
                + TermNumbers.percent(this.line.below()) + " health kills it outright");
    }
}
