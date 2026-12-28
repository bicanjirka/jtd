package td.level;

import td.board.BoardGround;
import td.board.BoardLight;
import td.path.PathColor;
import td.path.Point;
import td.path.smoothing.CornerSmoothing;
import td.wave.PathDefinition;

import java.util.List;

/**
 * The Coil: one lane coiling through an empty board, and sixteen rounds of the hive's brood. No player sees it. It is the
 * board The Amber Hive had before its two acts, kept so that what the tools measure on it stays comparable: the type
 * bosses' health was set here, the round bench fights its rounds, and the performance harness crowds its many free
 * cells. So neither its lane nor its rounds are ever tuned.
 */
final class CoilLevel {

    /** What its wave file is called. */
    static final String WAVES = "coil";
    private static final String LEVEL_NAME = "The Coil";
    /** The level these rounds were measured in: its swarms are to stand as they stood then. */
    private static final String MEASURED_AS = "The Amber Hive";
    private static final int STARTING_LIVES = 5;
    /** As authored, whatever a level the player sees makes of it. */
    private static final float BROOD_TOUGHNESS = 1f;
    private static final float BROOD_PAY = 1f;

    private static final CornerSmoothing SMOOTHING = CornerSmoothing.arc(0.22, 8);

    private static final PathColor HONEY_COLOR = PathColor.of(240, 175, 40);
    private static final PathDefinition COIL_PATH = PathDefinition.smoothed(
                    List.of(
                            new Point(-1, 10), new Point(2, 10), new Point(3, 9), new Point(3, 2),
                            new Point(2, 1), new Point(1, 2), new Point(1, 9), new Point(2, 10),
                            new Point(11, 10), new Point(13, 11), new Point(15, 11), new Point(17, 10),
                            new Point(18, 8), new Point(18, 6), new Point(17, 4), new Point(15, 3),
                            new Point(13, 3), new Point(11, 4), new Point(10, 6), new Point(10, 8),
                            new Point(6, 8), new Point(6, 3), new Point(7, 2), new Point(11, 2), new Point(11, -1)), SMOOTHING)
            .withColor(HONEY_COLOR);

    private CoilLevel() {
    }

    /** The level with the waves its file holds. */
    static LevelDefinition of(LevelWaves written) {
        return LevelDefinition.of(LEVEL_NAME, 20, 13, List.of(COIL_PATH), written.rounds())
                .withStartingCredits(written.startingCredits())
                .withStartingLives(STARTING_LIVES)
                .withGround(BoardGround.floor(0x27190E).withLight(BoardLight.of(0xFFE0A0, 0x1E1430, 0x8A7450)).withHaze(0.2f))
                .withCustomRankedEnemies(HiveBrood.enemies(BROOD_TOUGHNESS, BROOD_PAY))
                .withScatterOf(MEASURED_AS);
    }
}
