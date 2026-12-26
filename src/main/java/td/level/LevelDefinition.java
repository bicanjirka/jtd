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
 * A playable level: name, board size, one or more {@link PathDefinition}s, its {@link RoundDefinition}s and starting
 * economy.
 * <p>
 * <strong>Every round names one wave script per path</strong>, in path order: round {@code N} spawns all of them at
 * once, and clears once all of them are gone.
 * A definition that breaks a rule throws {@link IllegalArgumentException}: a level is put together by code, and what a wave
 * file holds is checked by {@link LevelWaveFiles} before it gets here.
 * <p>
 * {@code spells} are the spells the level itself gives the player; most levels give none.
 * <p>
 * {@code customEnemies} and {@code customRankedEnemies} are registered into the level's catalog
 * after the built-ins and before any wave is parsed, so wave scripts name them like built-ins.
 */
public record LevelDefinition(
        String name,
        String description,
        int width,
        int height,
        List<PathDefinition> paths,
        List<RoundDefinition> rounds,
        List<EnemyDefinition> customEnemies,
        List<RankedEnemy> customRankedEnemies,
        int startingCredits,
        int startingLives,
        BoardGround ground,
        PathColor cardColor,
        LevelSpellSet spells) {

    public LevelDefinition {
        paths = List.copyOf(paths);
        rounds = List.copyOf(rounds);
        customEnemies = List.copyOf(customEnemies);
        customRankedEnemies = List.copyOf(customRankedEnemies);
        if (paths.isEmpty()) {
            throw new IllegalArgumentException("A level needs at least 1 path");
        }
        for (int round = 0; round < rounds.size(); round++) {
            int scripts = rounds.get(round).lanes().size();
            if (scripts != paths.size()) {
                throw new IllegalArgumentException("Round " + (round + 1) + " names " + scripts + " wave scripts for "
                        + paths.size() + " lanes");
            }
        }
        if (!rounds.isEmpty() && rounds.getLast().pays().isPresent()) {
            throw new IllegalArgumentException("A level's last round pays nothing, so it can't be set to pay " + rounds.getLast().pays().get());
        }
        if (paths.stream().noneMatch(path -> path.color().equals(cardColor))) {
            throw new IllegalArgumentException("A level's card colour must be one of its lanes', had " + cardColor);
        }
    }

    /**
     * The required shape: name, board size, paths and rounds, with the default economy, no
     * description, no custom enemies, a plain ground and the first lane's colour on its card. Add the rest with the {@code withX} copies.
     */
    public static LevelDefinition of(String name, int width, int height, List<PathDefinition> paths,
                                     List<RoundDefinition> rounds) {
        return new LevelDefinition(name, "", width, height, paths, rounds, List.of(), List.of(), 100, 5, BoardGround.plain(),
                paths.getFirst().color(), LevelSpellSet.none());
    }

    public LevelDefinition withDescription(String description) {
        return new LevelDefinition(this.name, description, this.width, this.height, this.paths, this.rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor, this.spells);
    }

    public LevelDefinition withStartingCredits(int startingCredits) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths, this.rounds,
                this.customEnemies, this.customRankedEnemies, startingCredits, this.startingLives, this.ground, this.cardColor, this.spells);
    }

    public LevelDefinition withStartingLives(int startingLives) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths, this.rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, startingLives, this.ground, this.cardColor, this.spells);
    }

    /** Single-rank enemies this level adds to its catalog. */
    public LevelDefinition withCustomEnemies(List<EnemyDefinition> customEnemies) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths, this.rounds,
                customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor, this.spells);
    }

    /** Ranked enemies this level adds to its catalog. */
    public LevelDefinition withCustomRankedEnemies(List<RankedEnemy> customRankedEnemies) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths, this.rounds,
                this.customEnemies, customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor, this.spells);
    }

    /** Other rounds down the same lanes. */
    public LevelDefinition withRounds(List<RoundDefinition> rounds) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths, rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor, this.spells);
    }

    /** What the board is painted on. */
    public LevelDefinition withGround(BoardGround ground) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths, this.rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, ground, this.cardColor, this.spells);
    }

    /** The lane colour that stands for this level on its card and in the HUD. */
    public LevelDefinition withCardColor(PathColor cardColor) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths, this.rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, cardColor, this.spells);
    }

    /** The spells the level gives the player, apart from the towers'. */
    public LevelDefinition withSpells(LevelSpellSet spells) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths, this.rounds,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground,
                this.cardColor, spells);
    }
}
