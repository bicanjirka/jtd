package td.world;

import td.spell.LevelSpellSet;

import java.util.List;

/**
 * One act of a level, built: its lanes as authored, every wall up and running forward, in the order they open, and how
 * many rounds are past when each does.
 *
 * @param opensAfter for each lane, the rounds past as it opens: nothing for a lane open from the level's first round
 * @param spells     the spells the level gives the player while the act is in play
 */
public record ActRuntime(String name, List<PathRuntime> lanes, List<Integer> opensAfter,
                         LevelSpellSet spells) {

    public ActRuntime {
        lanes = List.copyOf(lanes);
        opensAfter = List.copyOf(opensAfter);
        if (lanes.size() != opensAfter.size()) {
            throw new IllegalArgumentException("Act '" + name + "' has " + lanes.size() + " lanes and " + opensAfter.size() + " openings");
        }
    }

    /** An act whose every lane is open from the level's first round. */
    public static ActRuntime whole(String name, List<PathRuntime> lanes) {
        return new ActRuntime(name, lanes, lanes.stream().map(_ -> 0).toList(), LevelSpellSet.none());
    }

    ActRuntime withSpells(LevelSpellSet spells) {
        return new ActRuntime(this.name, this.lanes, this.opensAfter, spells);
    }

    /** Whether it has begun once {@code roundsPast} rounds are past: an act with no lane is there from the first. */
    boolean hasBegunAfter(int roundsPast) {
        return this.opensAfter.isEmpty() || this.opensAfter.getFirst() <= roundsPast;
    }

    /** How many of its lanes are open once {@code roundsPast} rounds are past: the first so many of them. */
    int openAfter(int roundsPast) {
        int open = 0;
        while (open < this.opensAfter.size() && this.opensAfter.get(open) <= roundsPast) {
            open++;
        }
        return open;
    }
}
