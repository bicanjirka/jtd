package td.level;

import td.spell.LevelSpellSet;
import td.wave.PathDefinition;

import java.util.List;

/**
 * A named part of a level with lanes of its own: enemies walk these from the act's first round until the next act's.
 * A lane may open with a later round of the act and is open from then on.
 * <p>
 * <strong>The lanes are listed in the order they open</strong>, so the lanes of any round are the first few of the list
 * and a lane keeps its number for the whole act: a wave, a save and a panel name a lane by that number.
 *
 * @param spells the spells the level itself gives the player while the act is in play
 */
public record ActDefinition(String name, List<LaneOpening> openings, LevelSpellSet spells) {

    public ActDefinition {
        openings = List.copyOf(openings);
        if (openings.isEmpty()) {
            throw new IllegalArgumentException("An act needs at least 1 lane");
        }
        for (int lane = 1; lane < openings.size(); lane++) {
            if (openings.get(lane).round() < openings.get(lane - 1).round()) {
                throw new IllegalArgumentException("The lanes of act '" + name + "' must be listed in the order they open");
            }
        }
    }

    /** An act of the lanes {@code openings} open, in that order. */
    public static ActDefinition of(String name, LaneOpening... openings) {
        return new ActDefinition(name, List.of(openings), LevelSpellSet.none());
    }

    /** An act whose every lane is open from the level's first round. */
    public static ActDefinition whole(String name, List<PathDefinition> lanes) {
        return new ActDefinition(name, lanes.stream().map(lane -> LaneOpening.in(1, lane)).toList(), LevelSpellSet.none());
    }

    /** This act giving the player {@code spells}. */
    public ActDefinition withSpells(LevelSpellSet spells) {
        return new ActDefinition(this.name, this.openings, spells);
    }

    /** The round its first lane opens with, counted from 1: the act is in play from then until the next act's. */
    public int firstRound() {
        return this.openings.getFirst().round();
    }

    /** Every lane of it, open or not, in the order of their numbers. */
    public List<PathDefinition> lanes() {
        return this.openings.stream().map(LaneOpening::lane).toList();
    }

    /** Those open in round {@code round}, counted from 1. */
    public List<PathDefinition> lanesIn(int round) {
        return this.openings.stream().takeWhile(opening -> opening.round() <= round).map(LaneOpening::lane).toList();
    }

    /** This act with every opening {@code rounds} rounds sooner. */
    ActDefinition sooner(int rounds) {
        return new ActDefinition(this.name, this.openings.stream().map(opening -> opening.sooner(rounds)).toList(), this.spells);
    }
}
