package td.world;

import td.path.Lane;
import td.spell.LevelSpellSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

/**
 * The acts of a loaded level and where play stands in them: which act is in play, and its open lanes as they run now.
 * <p>
 * The act in play once some rounds are past is the last that has begun by then, and its lanes open are the first few of
 * its list. Within an act the lanes in play stay as a fight left them, walls and all; a new act's lanes come as authored.
 *
 * @param all    every act as built, in the order they begin
 * @param now    which of them is in play
 * @param inPlay the lanes enemies walk now: the open ones of the act in play
 */
public record Acts(List<ActRuntime> all, int now, List<PathRuntime> inPlay) {

    public Acts {
        all = List.copyOf(all);
        inPlay = List.copyOf(inPlay);
    }

    /** The acts of a level as it is loaded, with no round past. */
    public static Acts of(List<ActRuntime> all) {
        int first = actAfter(all, 0);
        return new Acts(all, first, all.get(first).lanes().subList(0, all.get(first).openAfter(0)));
    }

    /** One act of {@code lanes}, each open from the first round. */
    public static Acts whole(List<PathRuntime> lanes) {
        return of(List.of(ActRuntime.whole("", lanes)));
    }

    /** The act in play. */
    public ActRuntime act() {
        return this.all.get(this.now);
    }

    /** These with every act giving the player {@code spells}. */
    Acts withSpells(LevelSpellSet spells) {
        return new Acts(this.all.stream().map(act -> act.withSpells(spells)).toList(), this.now, this.inPlay);
    }

    /** Every lane of every act as authored: all the ground the level's roads cover, whichever of them are open. */
    public List<PathRuntime> roads() {
        return this.all.stream().flatMap(act -> act.lanes().stream()).toList();
    }

    /** These acts with play standing where it does once {@code roundsPast} rounds are past; this one if it stands there already. */
    public Acts after(int roundsPast) {
        int act = actAfter(this.all, roundsPast);
        int open = this.all.get(act).openAfter(roundsPast);
        if (act != this.now) {
            return new Acts(this.all, act, this.all.get(act).lanes().subList(0, open));
        }
        if (open == this.inPlay.size()) {
            return this;
        }
        List<PathRuntime> lanes = new ArrayList<>(this.inPlay.subList(0, Math.min(open, this.inPlay.size())));
        lanes.addAll(this.all.get(act).lanes().subList(lanes.size(), open));
        return new Acts(this.all, act, lanes);
    }

    /** These with lane {@code index} of those in play running as {@code lane} does; this one if it already does. */
    Acts withLane(int index, Lane lane) {
        Objects.checkIndex(index, this.inPlay.size());
        return this.withEveryLane(IntStream.range(0, this.inPlay.size())
                .mapToObj(at -> at == index ? lane : this.inPlay.get(at).lane()).toList());
    }

    /** These with every lane in play running as {@code change} makes it; this one if no lane changes. */
    Acts withEveryLane(UnaryOperator<Lane> change) {
        return this.withEveryLane(this.inPlay.stream().map(path -> change.apply(path.lane())).toList());
    }

    private Acts withEveryLane(List<Lane> lanes) {
        if (IntStream.range(0, lanes.size()).allMatch(at -> lanes.get(at) == this.inPlay.get(at).lane())) {
            return this;
        }
        return new Acts(this.all, this.now,
                IntStream.range(0, lanes.size()).mapToObj(at -> this.inPlay.get(at).withLane(lanes.get(at))).toList());
    }

    /** The last of {@code all} that has begun once {@code roundsPast} rounds are past; the first until one has. */
    private static int actAfter(List<ActRuntime> all, int roundsPast) {
        int last = 0;
        for (int act = 1; act < all.size(); act++) {
            if (all.get(act).hasBegunAfter(roundsPast)) {
                last = act;
            }
        }
        return last;
    }
}
