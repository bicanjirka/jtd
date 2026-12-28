package td.level;

import td.board.BoardGround;
import td.enemy.EnemyDefinition;
import td.enemy.RankedEnemy;
import td.path.PathColor;
import td.spell.LevelSpellSet;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;

import java.util.List;

/**
 * A playable level: name, board size, its {@link ActDefinition}s with their lanes, its {@link RoundDefinition}s and
 * starting economy.
 * <p>
 * A level is played in acts. The act in play in a round is the last that has begun by it, so the acts stand in the order
 * they begin and the first has begun by round 1; most levels are one act, every lane open from the first round.
 * <p>
 * <strong>Every round names one wave script per lane open in it</strong>, in the order of its act's lanes: round
 * {@code N} spawns all of them at once, and clears once all of them are gone.
 * A definition that breaks a rule throws {@link IllegalArgumentException}: a level is put together by code, and what a wave
 * file holds is checked by {@link LevelWaveFiles} before it gets here.
 * <p>
 * {@code spells} are the spells the level itself gives the player; most levels give none.
 * <p>
 * {@code customEnemies} and {@code customRankedEnemies} are registered into the level's catalog
 * after the built-ins and before any wave is parsed, so wave scripts name them like built-ins.
 * <p>
 * {@code scatterSeed} is what the places of a swarm's members across the lane are rolled from, the same in every game of
 * the level: its name's hash, unless it is given another level's.
 */
public record LevelDefinition(
        String name,
        String description,
        int width,
        int height,
        List<ActDefinition> acts,
        List<RoundDefinition> rounds,
        List<EnemyDefinition> customEnemies,
        List<RankedEnemy> customRankedEnemies,
        int startingCredits,
        int startingLives,
        BoardGround ground,
        PathColor cardColor,
        LevelSpellSet spells,
        int scatterSeed) {

    public LevelDefinition {
        acts = List.copyOf(acts);
        rounds = List.copyOf(rounds);
        customEnemies = List.copyOf(customEnemies);
        customRankedEnemies = List.copyOf(customRankedEnemies);
        if (acts.isEmpty()) {
            throw new IllegalArgumentException("A level needs at least 1 path");
        }
        if (acts.getFirst().firstRound() > 1) {
            throw new IllegalArgumentException("A level's first act begins with round 1 or sooner, not with round "
                    + acts.getFirst().firstRound());
        }
        for (int act = 1; act < acts.size(); act++) {
            if (acts.get(act).firstRound() <= acts.get(act - 1).firstRound()) {
                throw new IllegalArgumentException("Act '" + acts.get(act).name() + "' must begin after the act before it");
            }
        }
        for (int round = 0; round < rounds.size(); round++) {
            int scripts = rounds.get(round).lanes().size();
            int open = inPlay(acts, round + 1).lanesIn(round + 1).size();
            if (scripts != open) {
                throw new IllegalArgumentException("Round " + (round + 1) + " names " + scripts + " wave scripts for "
                        + open + " lanes");
            }
        }
        if (!rounds.isEmpty() && rounds.getLast().pays().isPresent()) {
            throw new IllegalArgumentException("A level's last round pays nothing, so it can't be set to pay " + rounds.getLast().pays().get());
        }
        if (acts.stream().flatMap(act -> act.lanes().stream()).noneMatch(path -> path.color().equals(cardColor))) {
            throw new IllegalArgumentException("A level's card colour must be one of its lanes', had " + cardColor);
        }
    }

    /**
     * The required shape: name, board size, paths and rounds, with the default economy, no
     * description, no custom enemies, a plain ground and the first lane's colour on its card. Add the rest with the {@code withX} copies.
     * The paths are one act, named as the level is.
     */
    public static LevelDefinition of(String name, int width, int height, List<PathDefinition> paths,
                                     List<RoundDefinition> rounds) {
        return inActs(name, width, height, List.of(ActDefinition.whole(name, paths)), rounds);
    }

    /** As {@link #of}, played in {@code acts}. */
    public static LevelDefinition inActs(String name, int width, int height, List<ActDefinition> acts,
                                         List<RoundDefinition> rounds) {
        return new LevelDefinition(name, "", width, height, acts, rounds, List.of(), List.of(), 100, 5, BoardGround.plain(),
                acts.getFirst().lanes().getFirst().color(), LevelSpellSet.none(), name.hashCode());
    }

    /** Every lane of every act, as authored: all the ground the level's roads cover, whichever of them are open. */
    public List<PathDefinition> roads() {
        return this.acts.stream().flatMap(act -> act.lanes().stream()).toList();
    }

    /** The act in play in round {@code round}, counted from 1. */
    public ActDefinition actIn(int round) {
        return inPlay(this.acts, round);
    }

    /** The lanes open in round {@code round}, counted from 1: those its scripts are sent down, in their order. */
    public List<PathDefinition> lanesIn(int round) {
        return this.actIn(round).lanesIn(round);
    }

    /**
     * This level from its round {@code round} on, counted from 1: that round is its first, on the lanes it has in the
     * whole level, and every act and opening comes as much sooner. Every act is still there, so the board is the same.
     */
    public LevelDefinition fromRound(int round) {
        return new LevelDefinition(this.name, this.description, this.width, this.height,
                this.acts.stream().map(act -> act.sooner(round - 1)).toList(), this.rounds.subList(round - 1, this.rounds.size()),
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor, this.spells, this.scatterSeed);
    }

    /** The last of {@code acts} that has begun by round {@code round}; they stand in the order they begin. */
    private static ActDefinition inPlay(List<ActDefinition> acts, int round) {
        ActDefinition last = acts.getFirst();
        for (ActDefinition act : acts) {
            if (act.firstRound() <= round) {
                last = act;
            }
        }
        return last;
    }

    public LevelDefinition withDescription(String description) {
        return new LevelDefinition(this.name, description, this.width, this.height, this.acts, this.rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor, this.spells, this.scatterSeed);
    }

    public LevelDefinition withStartingCredits(int startingCredits) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.acts, this.rounds,
                this.customEnemies, this.customRankedEnemies, startingCredits, this.startingLives, this.ground, this.cardColor, this.spells, this.scatterSeed);
    }

    public LevelDefinition withStartingLives(int startingLives) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.acts, this.rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, startingLives, this.ground, this.cardColor, this.spells, this.scatterSeed);
    }

    /** Single-rank enemies this level adds to its catalog. */
    public LevelDefinition withCustomEnemies(List<EnemyDefinition> customEnemies) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.acts, this.rounds,
                customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor, this.spells, this.scatterSeed);
    }

    /** Ranked enemies this level adds to its catalog. */
    public LevelDefinition withCustomRankedEnemies(List<RankedEnemy> customRankedEnemies) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.acts, this.rounds,
                this.customEnemies, customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor, this.spells, this.scatterSeed);
    }

    /** Other rounds down the same lanes, opening as they do. */
    public LevelDefinition withRounds(List<RoundDefinition> rounds) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.acts, rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor, this.spells, this.scatterSeed);
    }

    /** What the board is painted on. */
    public LevelDefinition withGround(BoardGround ground) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.acts, this.rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, ground, this.cardColor, this.spells, this.scatterSeed);
    }

    /** The lane colour that stands for this level on its card and in the HUD. */
    public LevelDefinition withCardColor(PathColor cardColor) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.acts, this.rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, cardColor, this.spells, this.scatterSeed);
    }

    /** The spells the level gives the player, apart from the towers'. */
    public LevelDefinition withSpells(LevelSpellSet spells) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.acts, this.rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground,
                this.cardColor, spells, this.scatterSeed);
    }

    /** Its swarms scattered as those of the level named {@code levelName} are, round by round and lane by lane. */
    public LevelDefinition withScatterOf(String levelName) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.acts, this.rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground,
                this.cardColor, this.spells, levelName.hashCode());
    }
}
