package td.enemy;

import java.util.List;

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

    /** The rank the next comes at once {@code called} have been called. */
    Rank rankAfter(int called) {
        return this.ranks.get(Math.min(called / this.ofEach, this.ranks.size() - 1));
    }
}
