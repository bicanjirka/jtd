package td.level;

import td.board.BoardGround;
import td.board.BoardLight;
import td.board.GroundMotif;
import td.board.GroundSign;
import td.path.PathColor;
import td.path.Point;
import td.path.smoothing.CornerSmoothing;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;

import java.util.List;

final class IronCrossingLevel {

    private static final String LEVEL_NAME = "Iron Crossing";
    private static final String LEVEL_DESCRIPTION = "A long iron road winds the heavy ranks back and forth across the board, "
            + "while a short rush lane knifes straight through it three times.";
    private static final int STARTING_CREDITS = 80;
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

    /** One wave script per lane, in path order: steel, rush. Each round is headed by its number. */
    private static final List<RoundDefinition> ROUNDS = List.of(
            // 1 - opening: the starting credits are sized to it
            RoundDefinition.of(
                    "3 walker e knight e 3 walker",
                    "2 runner e courier"),
            // 2
            RoundDefinition.of(
                    "soldier (knight e 3 walker)",
                    "soldier (2 runner)"),
            // 3
            RoundDefinition.of(
                    "soldier (2 knight e 3 walker)",
                    "soldier (swarm 6 mite e runner)"),
            // 4
            RoundDefinition.of(
                    "soldier (golem e 3 knight e templar e 2 walker)",
                    "soldier (skirmisher e drip 2 courier e runner)"),
            // 5 - gate: the first Veteran on the steel lane
            RoundDefinition.of(
                    "soldier (veteran dazeproof knight e templar e knight e 2 walker)",
                    "soldier (2 ghost e 2 runner)"),
            // 6
            RoundDefinition.of(
                    "soldier (magma e warding armored25 knight 2 knight e veteran knight e column 4 walker)",
                    "soldier (swarm 12 mite e 2 skirmisher e 2 runner)"),
            // 7
            RoundDefinition.of(
                    "soldier (veteran fireproof juggernaut e line 3 knight e 2 yeti e column 4 walker)",
                    "veteran (drip 3 courier e 3 runner e 2 soldier ghost)"),
            // 8 - the last round on the room line; the rounds after it pay several times what they ask (TODO.md)
            RoundDefinition.of(
                    "veteran (2 golem e mender 2 knight e relay e yeti e column 6 walker)",
                    "veteran (line 3 skirmisher e flank runner e 2 runner)"),
            // 9
            RoundDefinition.of(
                    "veteran (magma e warding armored25 knight column 3 knight e 2 frostproof salamander e 2 golem e elite knight)",
                    "veteran (swarm 12 mite e 2 ghost e 4 runner)"),
            // 10 - gate: armor and plating
            RoundDefinition.of(
                    "veteran (2 plated25 golem e 2 juggernaut e 2 armored25 knight e 2 elite walker e column 6 walker e elite knight e 2 knight)",
                    "veteran (drip 5 courier e line 4 skirmisher e 2 runner e 2 elite runner)"),
            // 11
            RoundDefinition.of(
                    "veteran (2 elite juggernaut e relay e line 3 knight e templar mender e 2 juggernaut)",
                    "veteran (elite runner e swarm 12 mite e 3 ghost e line 3 skirmisher)"),
            // 12
            RoundDefinition.of(
                    "veteran (2 elite yeti e warding armored25 knight armored25 knight e 2 elite golem e column 6 walker)",
                    "veteran (line 3 skirmisher e elite ghost e swarm 12 mite e 3 runner e 2 elite runner)"),
            // 13 - gate: an Elite Magma under a commander, with Templars: magic resist
            RoundDefinition.of(
                    "veteran (elite magma e commanding knight column 3 knight e mender e 4 templar e elite templar e 3 elite knight e 2 elite golem)",
                    "veteran (drip 6 courier e 2 elite rotting runner e line 3 skirmisher e 2 elite skirmisher)"),
            // 14
            RoundDefinition.of(
                    "veteran (2 elite unstoppable juggernaut warding armored25 knight e 3 elite golem e 2 elite armored25 knight e column 10 walker)",
                    "veteran (swarm 12 mite elite screaming ghost swarm 12 mite e line 4 skirmisher e 3 elite runner)"),
            // 15 - gate and boss: the Iron Colossus stops where the rush lane cuts it, bares its core and calls rush
            //     enemies that come out plated; breaking its shell early leaves longer to kill the Molten Core. A
            //     Champion Runner on the rush lane
            RoundDefinition.of(
                    "veteran (ironColossus 2 e 2 elite juggernaut warding armored25 knight mender e elite knight e 2 elite golem e column 6 walker)",
                    "veteran (champion runner e elite swarm 12 mite e elite skirmisher e elite ghost e 2 elite runner)"));

    static final LevelDefinition DEFINITION = LevelDefinition
            .of(LEVEL_NAME, 18, 13, List.of(STEEL_PATH, RUSH_PATH), ROUNDS)
            .withDescription(LEVEL_DESCRIPTION)
            .withStartingCredits(STARTING_CREDITS)
            .withStartingLives(STARTING_LIVES)
            .withCardColor(RUSH_COLOR)
            .withGround(BoardGround.of(0x1B1D21, GroundMotif.PLATES, 0x22252A)
                    .withLight(BoardLight.of(0xFFD8B0, 0x101828, 0x5A5650)).withHaze(0.14f)
                    .withSign(GroundSign.SOOT, "ironColossus"))
            .withCustomRankedEnemies(ColossusEnemy.chain());

    private IronCrossingLevel() {
    }
}
