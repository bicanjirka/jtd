package td.balance;

import td.balance.EnemyMeter.Subject;
import td.enemy.Rank;

import java.util.Set;

/**
 * The enemy stage's rules, on the values it measured: whether an enemy weighs at least the Walker of its rank blind,
 * and the bounty its power asks for.
 *
 * @param underTheFloor the kinds allowed to weigh less than the Walker
 */
record EnemyJudge(Set<String> underTheFloor) {

    /** The Walker is the weakest enemy of every rank: nothing else may weigh less blind. */
    private static final double BLIND_FLOOR = 1.0;

    EnemyJudge {
        underTheFloor = Set.copyOf(underTheFloor);
    }

    /**
     * The built-in rules. The kinds allowed under the floor: one fragile on purpose and paid as a prize for catching
     * it, one a swarm member a single probe hit kills whatever its numbers.
     */
    static EnemyJudge builtIn() {
        return new EnemyJudge(Set.of("courier", "mite"));
    }

    /** What {@code subject} weighing {@code blind} times its rank's Walker shows: a unique enemy or a Boss is an estimate. */
    String verdict(Subject subject, double blind) {
        if (subject.unique() || subject.rank() == Rank.BOSS) {
            return "estimate";
        }
        if (blind >= BLIND_FLOOR) {
            return ReportPage.OK;
        }
        return this.underTheFloor.contains(subject.kind()) ? "ok: under the floor by design" : "BREACH: under the Walker";
    }

    /**
     * The bounty a power of {@code blind} Walkers asks for: the Walker's bounty that many times, less what its spawns
     * paid, and never under nothing.
     *
     * @param spawnPay what its spawns paid per enemy, not a number when it was not measured
     */
    static double fairBounty(int walkerBounty, double blind, double spawnPay) {
        double spawns = Double.isNaN(spawnPay) ? 0 : Math.max(0, spawnPay);
        return Math.max(0, walkerBounty * blind - spawns);
    }
}
