package td.tower.sniper;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.targeting.ExecuteThreshold;
import td.util.ThreadConfined;

import java.util.Optional;

/** Executioner: a crit that leaves an enemy below Elite under a sliver of health kills it. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class ExecutionerMechanic implements SniperMechanic {

    private static final ExecuteThreshold LINE = ExecuteThreshold.EXECUTIONER;

    private int executions;

    @Override
    public ShotResult settle(ShotResult result, ShotActions actions) {
        if (!result.critical() || result.killed() || !LINE.executes(result.target())) {
            return result;
        }
        boolean executed = actions.execute(result.target());
        if (executed) {
            this.executions++;
        }
        return new ShotResult(result.target(), true, executed);
    }

    @Override
    public Optional<ExecutionTally> executions() {
        return Optional.of(new ExecutionTally(LINE, this.executions));
    }

    @Override
    public TermText describe() {
        return TermText.of("a crit that leaves an enemy other than an Elite or a Boss under "
                + TermNumbers.percent(LINE.below()) + " health kills it");
    }
}
