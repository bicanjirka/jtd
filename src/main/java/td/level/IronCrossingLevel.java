package td.level;

import td.board.BoardGround;
import td.board.BoardLight;
import td.board.GroundMotif;
import td.board.GroundSign;
import td.enemy.RankedEnemy;
import td.path.PathColor;
import td.path.Point;
import td.path.smoothing.CornerSmoothing;
import td.wave.PathDefinition;

import java.util.List;

final class IronCrossingLevel {

    /** What its wave file is called. */
    static final String WAVES = "iron-crossing";
    private static final String LEVEL_NAME = "Iron Crossing";
    private static final String LEVEL_DESCRIPTION = "A long iron road winds the heavy ranks back and forth across the board, "
            + "while a short rush lane knifes straight through it three times.";
    private static final int STARTING_LIVES = 3;

    private static final CornerSmoothing SMOOTHING = CornerSmoothing.arc(0.3, 10);

    /** The heavy lane: long, so armor and health have to be worn down along all of it. */
    private static final PathColor STEEL_COLOR = PathColor.of(110, 140, 190);
    private static final PathDefinition STEEL_PATH = PathDefinition.smoothed(
                    List.of(
                            new Point(-1, 1), new Point(15, 1), new Point(16, 2), new Point(16, 5),
                            new Point(15, 6), new Point(3, 6), new Point(2, 7), new Point(2, 10),
                            new Point(3, 11), new Point(18, 11)), SMOOTHING)
            .withColor(STEEL_COLOR);

    /** The rush lane: short and quick, so whatever guards it has to strike hard and early. */
    private static final PathColor RUSH_COLOR = PathColor.of(235, 95, 45);
    private static final PathDefinition RUSH_PATH = PathDefinition.smoothed(
                    List.of(new Point(8, -1), new Point(8, 3), new Point(11, 8), new Point(11, 13)), SMOOTHING)
            .withColor(RUSH_COLOR);

    private static final List<RankedEnemy> ENEMIES = ColossusEnemy.chain();

    private IronCrossingLevel() {
    }

    /** The level with the waves its file holds. */
    static LevelDefinition of(LevelWaves written) {
        return LevelDefinition.of(LEVEL_NAME, 18, 13, List.of(STEEL_PATH, RUSH_PATH), written.rounds())
                .withDescription(LEVEL_DESCRIPTION)
                .withStartingCredits(written.startingCredits())
                .withStartingLives(STARTING_LIVES)
                .withCardColor(RUSH_COLOR)
                .withGround(BoardGround.of(0x1B1D21, GroundMotif.PLATES, 0x22252A)
                        .withLight(BoardLight.of(0xFFD8B0, 0x101828, 0x5A5650)).withHaze(0.14f)
                        .withSign(GroundSign.SOOT, "ironColossus"))
                .withCustomRankedEnemies(ENEMIES);
    }
}
