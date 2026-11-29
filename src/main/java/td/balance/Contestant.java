package td.balance;

import td.tower.TowerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * A player of the play check: its name, what it may buy and what it should show.
 *
 * @param mayBuy the part of the shop it may buy, in words
 */
record Contestant(String name, String mayBuy, SearchingPlayer.Limits limits, Expect expect) {

    static final String BEST = "best effort";
    static final String BARE = "bare towers only";

    /** What a player is there to show. */
    enum Expect { CLEARS, LOSES }

    /**
     * The best effort, the same on bare towers, and one player per judged tower that builds nothing else.
     *
     * @param ahead how many rounds after the coming one every player also holds
     */
    static List<Contestant> field(int ahead) {
        Set<TowerFactory.Type> judged = EnumSet.noneOf(TowerFactory.Type.class);
        Arrays.stream(TowerFactory.Type.values()).filter(type -> TowerSheet.isRival(type.name())).forEach(judged::add);
        List<Contestant> contestants = new ArrayList<>();
        contestants.add(new Contestant(BEST, "every judged tower, every node",
                new SearchingPlayer.Limits(judged, judged, ahead), Expect.CLEARS));
        contestants.add(new Contestant(BARE, "every judged tower, no node",
                new SearchingPlayer.Limits(judged, Set.of(), ahead), Expect.LOSES));
        for (TowerFactory.Type type : judged) {
            contestants.add(new Contestant(type.displayName() + " only", "the " + type.displayName() + " and its nodes",
                    new SearchingPlayer.Limits(EnumSet.of(type), EnumSet.of(type), ahead), Expect.LOSES));
        }
        return contestants;
    }
}
