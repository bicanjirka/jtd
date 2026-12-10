package td.level;

import td.board.BoardGround;
import td.enemy.EnemyDefinition;
import td.enemy.RankedEnemy;
import td.path.PathColor;
import td.wave.PathDefinition;

import java.util.List;

/**
 * A playable level: name, board size, one or more {@link PathDefinition}s and starting economy.
 * <p>
 * <strong>Every path must define the same number of waves.</strong> Waves run as synchronized
 * rounds: round {@code N} spawns every path's wave {@code N}, and clears once all of them are gone.
 * A definition that breaks a rule throws {@link IllegalArgumentException}: a level is authored code, not loaded
 * content.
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
        List<EnemyDefinition> customEnemies,
        List<RankedEnemy> customRankedEnemies,
        int startingCredits,
        int startingLives,
        BoardGround ground,
        PathColor cardColor) {

    public LevelDefinition {
        paths = List.copyOf(paths);
        customEnemies = List.copyOf(customEnemies);
        customRankedEnemies = List.copyOf(customRankedEnemies);
        if (paths.isEmpty()) {
            throw new IllegalArgumentException("A level needs at least 1 path");
        }
        int roundCount = paths.getFirst().waves().size();
        for (PathDefinition path : paths) {
            if (path.waves().size() != roundCount) {
                throw new IllegalArgumentException(
                        "Every path in a level must define the same number of waves, had "
                                + roundCount + " and " + path.waves().size());
            }
        }
        if (paths.stream().noneMatch(path -> path.color().equals(cardColor))) {
            throw new IllegalArgumentException("A level's card colour must be one of its lanes', had " + cardColor);
        }
    }

    /**
     * The required shape: name, board size and paths, with the default economy, no
     * description, no custom enemies, a plain ground and the first lane's colour on its card. Add the rest with the {@code withX} copies.
     */
    public static LevelDefinition of(String name, int width, int height, List<PathDefinition> paths) {
        return new LevelDefinition(name, "", width, height, paths, List.of(), List.of(), 100, 5, BoardGround.plain(),
                paths.getFirst().color());
    }

    public LevelDefinition withDescription(String description) {
        return new LevelDefinition(this.name, description, this.width, this.height, this.paths,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor);
    }

    public LevelDefinition withStartingCredits(int startingCredits) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths,
                this.customEnemies, this.customRankedEnemies, startingCredits, this.startingLives, this.ground, this.cardColor);
    }

    public LevelDefinition withStartingLives(int startingLives) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, startingLives, this.ground, this.cardColor);
    }

    /** Single-rank enemies this level adds to its catalog. */
    public LevelDefinition withCustomEnemies(List<EnemyDefinition> customEnemies) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths,
                customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor);
    }

    /** Ranked enemies this level adds to its catalog. */
    public LevelDefinition withCustomRankedEnemies(List<RankedEnemy> customRankedEnemies) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths,
                this.customEnemies, customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor);
    }

    /** Other lanes, or the same with other waves. */
    public LevelDefinition withPaths(List<PathDefinition> paths) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, paths,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, this.cardColor);
    }

    /** What the board is painted on. */
    public LevelDefinition withGround(BoardGround ground) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, ground, this.cardColor);
    }

    /** The lane colour that stands for this level on its card and in the HUD. */
    public LevelDefinition withCardColor(PathColor cardColor) {
        return new LevelDefinition(this.name, this.description, this.width, this.height, this.paths,
                this.customEnemies, this.customRankedEnemies, this.startingCredits, this.startingLives, this.ground, cardColor);
    }
}
