package td.enemy;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Calls one more {@code definitionId} to where the caster's lane begins, to walk it whole; it pays nothing. The first
 * {@code ofEach} come at the first of {@code ranks}, as many at the next, and all after those at the last.
 *
 * @param most how many of those it called may live at once: while as many do it calls none
 */
public record MarchAction(String definitionId, List<Rank> ranks, int ofEach, int most) implements BirthAction {

    public MarchAction {
        ranks = List.copyOf(ranks);
        if (ranks.isEmpty() || ofEach < 1 || most < 1) {
            throw new IllegalArgumentException("A march needs ranks, some of each and room for one: " + ranks + ", " + ofEach
                    + ", " + most);
        }
        if (ranks.contains(Rank.BOSS)) {
            throw new IllegalArgumentException("A march is never of bosses, which may march themselves");
        }
    }

    /**
     * This march called by a Boss at {@code power}: every rank moved by as many steps of {@code marched}'s ladder as
     * bring its last rank's health nearest the power's share of it, and held within the ladder. Each one called is its
     * rank in full.
     */
    @Override
    public MarchAction atPower(BossPower power, EnemyCatalog ladders) {
        RankedEnemy marched = ladders.ranked(this.definitionId);
        Rank last = this.ranks.getLast();
        double wanted = marched.definitionFor(last).baseHealth() * power.share();
        List<Rank> ladder = Stream.of(Rank.values()).filter(rank -> rank != Rank.BOSS && marched.effectiveRank(rank) == rank)
                .toList();
        Rank nearest = ladder.stream().min(Comparator.comparingDouble(
                rank -> Math.abs(Math.log(marched.definitionFor(rank).baseHealth() / wanted)))).orElseThrow();
        int steps = nearest.ordinal() - last.ordinal();
        List<Rank> moved = this.ranks.stream()
                .map(rank -> ladder.get(Math.clamp(rank.ordinal() + steps, 0, ladder.size() - 1))).toList();
        return new MarchAction(this.definitionId, moved, this.ofEach, this.most);
    }

    /** The rank the next comes at once {@code called} have been called. */
    Rank rankAfter(int called) {
        return this.ranks.get(Math.min(called / this.ofEach, this.ranks.size() - 1));
    }
}
