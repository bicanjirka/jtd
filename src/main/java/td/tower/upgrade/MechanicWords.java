package td.tower.upgrade;

import td.term.Term;
import td.term.TermText;
import td.tower.TowerStats;

import java.util.Set;

/** What a mechanic tells the player: its words, and the terms it puts on enemies or towers. */
public interface MechanicWords {

    /** Every term this mechanic's tower puts on enemies or gives towers because of it. */
    default Set<Term> applies() {
        return Set.of();
    }

    /** What this mechanic adds, lower-case first, no full stop: "every 4th shell is a [Nuke Shell]". */
    TermText describe();

    /**
     * What this mechanic adds on a tower that has {@code stats} now: a figure it works out from a share of the tower's
     * hit says the points it comes to. The words without a tower by default.
     */
    default TermText describe(TowerStats stats) {
        return this.describe();
    }
}
