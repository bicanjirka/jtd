package td.ui.hud;

import td.level.LevelDefinition;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * The acts a level's rounds fall into, as the panels tell them. A level of one act has nothing to tell apart, so its act
 * has no name. Pure.
 *
 * @param acts in the order they begin, the first with the first round
 */
record RoundActs(List<RoundActs.Act> acts) {

    private static final RoundActs ONE = new RoundActs(List.of(new Act("", 0)));

    /** @param first the round it begins with, from 0 */
    record Act(String name, int first) {
    }

    /** An act and the rounds that are its own: {@code [first, end)}. */
    record Span(String name, int first, int end) {
    }

    RoundActs {
        acts = List.copyOf(acts);
    }

    /** All rounds as one act. */
    static RoundActs one() {
        return ONE;
    }

    static RoundActs of(LevelDefinition level) {
        return level.acts().size() == 1 ? ONE
                : new RoundActs(level.acts().stream().map(act -> new Act(act.name(), act.firstRound() - 1)).toList());
    }

    /** The name of the act round {@code round}, from 0, is played in; empty where there is nothing to tell apart. */
    Optional<String> nameAt(int round) {
        return this.acts.stream().filter(act -> act.first <= round).reduce((_, later) -> later).map(Act::name)
                .filter(name -> !name.isEmpty());
    }

    /** The title of a panel that shows round {@code round}, from 0: with its act where the level has more than one. */
    String titled(String panel, int round) {
        return this.nameAt(round).map(name -> panel + " · " + name).orElse(panel);
    }

    /** Whether the level turns before round {@code round}: another act was in play until then. */
    boolean turnsAt(int round) {
        return this.turnsBetween(round - 1, round) > 0;
    }

    /** How often the level turns after round {@code from} up to round {@code to}, as it begins. */
    int turnsBetween(int from, int to) {
        int turns = 0;
        for (int act = 1; act < this.acts.size(); act++) {
            if (this.acts.get(act).first > from && this.acts.get(act).first <= to) {
                turns++;
            }
        }
        return turns;
    }

    /** The acts of a level of {@code rounds} rounds, each with its own. */
    List<Span> spans(int rounds) {
        return IntStream.range(0, this.acts.size()).mapToObj(at -> new Span(this.acts.get(at).name, this.acts.get(at).first,
                at + 1 < this.acts.size() ? this.acts.get(at + 1).first : rounds)).toList();
    }
}
