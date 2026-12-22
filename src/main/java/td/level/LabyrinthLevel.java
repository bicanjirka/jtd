package td.level;

import td.board.BoardGround;
import td.board.BoardLight;
import td.board.GroundMotif;
import td.effect.EffectKind;
import td.enemy.BodyArchetype;
import td.enemy.EnemyCatalog;
import td.enemy.IdentifiedTrait;
import td.enemy.ImmunityTrait;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.path.PathColor;
import td.path.Point;
import td.stat.EnemyStat;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;
import td.wave.ShortcutDefinition;

import java.util.List;

/**
 * The Labyrinth: one lane fills every cell of a small board but the nine at its heart, so the defence is whatever
 * nine towers, in whatever order, the player chooses to raise there. Three rounds: a long one that pays for the
 * defence, a round around a guardian whose shield only a tower's answer to shields gets through, and the
 * Minotaur.
 */
final class LabyrinthLevel {

    private static final String LEVEL_NAME = "The Labyrinth";
    private static final String LEVEL_DESCRIPTION = "Every cell is corridor but the nine at its heart. Build there - "
            + "and choose well, for something waits at the end of the maze.";
    private static final int STARTING_CREDITS = 75;
    private static final int STARTING_LIVES = 5;

    /** A Runner in bronze: fireproof, plated and hard to hold back, so it asks for more than a Scorcher. */
    private static final RankedEnemy BRONZE_BULL = EnemyCatalog.builtIn().ranked("runner").cappedAt(Rank.CHAMPION).cloneAs("bronzeBull",
            fast -> fast
                    .withDisplayName("Bronze Bull")
                    .withArchetype(BodyArchetype.BRONZE_BULL)
                    .withDescription("A bull cast in bronze, faster the more it is dented.")
                    .withHealthAndPrice((int) (fast.baseHealth() / 1.5f), fast.price())
                    .withPlating(fast.baseStats().value(EnemyStat.PLATING) + 10f)
                    .withTenacity(fast.baseStats().value(EnemyStat.TENACITY) + 40f)
                    .withAdditionalTraits(List.of(IdentifiedTrait.named("bronze",
                            new ImmunityTrait(EffectKind.BURN)))));

    private static final PathColor STONE_COLOR = PathColor.of(200, 170, 120);

    /**
     * Square corners, as a maze's are: a rounded one would leave a corner cell buildable. No shortcut skips ground another
     * begins or ends on, so every wall is met whichever of the others are down, each at the end of a straight.
     */
    private static final PathDefinition MAZE_PATH = PathDefinition.of(
                    List.of(
                            new Point(1, -1), new Point(1, 0), new Point(6, 0), new Point(6, 2), new Point(7, 2),
                            new Point(7, 0), new Point(8, 0), new Point(8, 3), new Point(6, 3), new Point(6, 4),
                            new Point(8, 4), new Point(8, 5), new Point(6, 5), new Point(6, 6), new Point(3, 6),
                            new Point(3, 7), new Point(7, 7), new Point(7, 6), new Point(8, 6), new Point(8, 8),
                            new Point(2, 8), new Point(2, 6), new Point(1, 6), new Point(1, 8), new Point(0, 8),
                            new Point(0, 5), new Point(2, 5), new Point(2, 4), new Point(0, 4), new Point(0, 3),
                            new Point(2, 3), new Point(2, 2), new Point(5, 2), new Point(5, 1), new Point(1, 1),
                            new Point(1, 2), new Point(0, 2), new Point(0, 0), new Point(-1, 0)))
            .withColor(STONE_COLOR)
            .withShortcuts(List.of(
                    new ShortcutDefinition(new Point(6, 0), new Point(7, 0)),
                    new ShortcutDefinition(new Point(8, 3), new Point(8, 4)),
                    new ShortcutDefinition(new Point(7, 7), new Point(8, 7)),
                    new ShortcutDefinition(new Point(2, 8), new Point(1, 8)),
                    new ShortcutDefinition(new Point(0, 5), new Point(0, 4)),
                    new ShortcutDefinition(new Point(1, 1), new Point(0, 1))));

    /** The waves down the one lane, round by round. Each round is headed by its number. */
    private static final List<RoundDefinition> ROUNDS = List.of(
            // 1 - Grunt to Elite in one long march; it pays while it runs and the report counts pay only once a round
            //     is over, so its room means little: proved in play
            RoundDefinition.of(
                    "10 walker 3 knight 8 walker 4 runner " +
                            "3 e 2 soldier column 3 poor walker 3 soldier column 3 poor knight 2 soldier templar 4 soldier swarm 4 walker soldier yeti soldier golem " +
                            "4 e 5 soldier column 5 poor knight " +
                            "4 e 4 soldier runner 6 veteran walker 3 veteran knight veteran taunting exalted golem " +
                            "e veteran exalted mender 2 veteran swarm 3 templar veteran templar veteran column 2 juggernaut " +
                            "2 e 4 veteran armored25 walker veteran unstoppable yeti veteran golem " +
                            "e 4 veteran runner veteran healing magma 6 veteran regenerating50 shielded walker 2 veteran knight " +
                            "e 4 elite walker elite golem elite knight 3 elite walker " +
                            "e 2 elite unstoppable templar " +
                            "8 e elite exalted regenerating50 magma"),
            // 2 - Elite, with Talos: a shield to strip, pierce, block or turn; its fall brings down the cracked wall
            //     nearest it, a shortcut for everything after
            RoundDefinition.of(
                    "w100 elite (2 armored25 magma 3 warding golem 4 agile25 rich bronzeBull " +
                            "e talos e " +
                            "exalted rich bronzeBull unstoppable bronzeBull exalted rich bronzeBull unstoppable bronzeBull " +
                            "2 regenerating50 huge golem commanding golem 2 screaming magma)"),
            // 3 - boss: the Minotaur, first in its round, charges every cracked wall still standing and skips a loop
            //     through each it breaks; the rest of the round takes its holes
            RoundDefinition.of("elite (minotaur 20 e 4 unstoppable bronzeBull e golem 3 e 4 screaming exalted bronzeBull)"));

    static final LevelDefinition DEFINITION = LevelDefinition
            .of(LEVEL_NAME, 9, 9, List.of(MAZE_PATH), ROUNDS)
            .withDescription(LEVEL_DESCRIPTION)
            .withStartingCredits(STARTING_CREDITS)
            .withStartingLives(STARTING_LIVES)
            .withGround(BoardGround.of(0x201C14, GroundMotif.FLAGSTONES, 0x29241B)
                    .withLight(BoardLight.of(0xFFF0D0, 0x141A28, 0x6E6656)).withHaze(0.16f))
            .withCustomRankedEnemies(List.of(BRONZE_BULL, TalosEnemy.talos(), MinotaurEnemy.minotaur()));

    private LabyrinthLevel() {
    }
}
