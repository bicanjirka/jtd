package td.level;

import td.board.BoardGround;
import td.board.BoardLight;
import td.board.BoardMood;
import td.board.Darkness;
import td.board.GroundMotif;
import td.effect.EffectKind;
import td.effect.ShieldTemplate;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.ChargeSpeedTrait;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.HurtSpeedTrait;
import td.enemy.IdentifiedTrait;
import td.enemy.ImmunityTrait;
import td.enemy.MechanicAction;
import td.enemy.MobMoments.Moment;
import td.enemy.NearestWallBreakRule;
import td.enemy.OnDeathTrigger;
import td.enemy.OnceTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.PhaseSpan;
import td.enemy.PhasedTrait;
import td.enemy.Phases;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.SelfTarget;
import td.enemy.WallChargeRule;
import td.path.PathColor;
import td.path.Point;
import td.stat.DisruptionAura;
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

    /**
     * The bronze guardian: a body that breaks easily under a crit, inside a shield too big to shoot through and
     * recast again and again. A tower that strips, pierces, blocks or turns shields is the way in. The board is dark
     * until its first shield breaks, and its fall brings down the wall nearest it.
     */
    private static final NearestWallBreakRule BREAKS_NEAREST_WALL = new NearestWallBreakRule();

    private static final RankedEnemy TALOS = RankedEnemy.unique(
            EnemyDefinition.of("talos", "Talos", 3000, 60, 0.35f, BodyArchetype.TALOS)
                    .withDescription("Where it falls, the nearest wall of the maze falls with it: choose where you kill it.")
                    .withStats(75f, 75f, 0f, 0f, -25f, 0f, -60f, 25f)
                    .withTraits(List.of(new ImmunityTrait(EffectKind.DAZED), new ImmunityTrait(EffectKind.FREEZE)))
                    .withAbilities(List.of(
                            new Ability(AbilityTerm.BRONZE_SHELL, new OnceTrigger(1),
                                    new ApplyEffectAction(ShieldTemplate.untilBroken(6000f), new SelfTarget())),
                            new Ability(AbilityTerm.BRONZE_SHELL, new PeriodicTrigger(240),
                                    new ApplyEffectAction(ShieldTemplate.untilBroken(3000f), new SelfTarget())).withCast(CastTime.walking(20)),
                            new Ability(AbilityTerm.TOPPLE, new OnDeathTrigger(), new MechanicAction(BREAKS_NEAREST_WALL))))
                    .withMechanics(List.of(BREAKS_NEAREST_WALL))
                    .withPhases(Phases.startingIn(BoardMood.dark(Darkness.DIM)).thenAtMoment(Moment.SHIELD_BROKEN, BoardMood.calm())),
            180);

    /**
     * The Minotaur: thick-hided and hard to slow, bellowing so the towers near it falter and faster the more it bleeds.
     * It charges each cracked wall it comes to; each Bloodlust makes the run faster and harder to stop.
     */
    private static final RankedEnemy MINOTAUR = RankedEnemy.unique(
            EnemyDefinition.of("minotaur", "The Minotaur", 12000, 0, 0.5f, BodyArchetype.MINOTAUR)
                    .withDescription("Stop its charge at each cracked wall: Daze it or hurt it hard on the straight, or it breaks through.")
                    .withStats(90f, 60f, 8f, 0f, 0f, 100f, 60f, 50f)
                    .withDisruption(new DisruptionAura(3.4375f, 0.65f, 1.5f))
                    .withTraits(List.of(new HurtSpeedTrait(2.05f), new ImmunityTrait(EffectKind.FREEZE),
                            new PhasedTrait(PhaseSpan.between(0, 0), new ChargeSpeedTrait(0.6f)),
                            new PhasedTrait(PhaseSpan.between(1, 1), new ChargeSpeedTrait(1f)),
                            new PhasedTrait(PhaseSpan.from(2), new ChargeSpeedTrait(1.4f))))
                    .withAbilities(List.of(
                            new Ability(AbilityTerm.OXHIDE_SHIELD, new OnceTrigger(1),
                                    new ApplyEffectAction(ShieldTemplate.untilBroken(1500), new SelfTarget()))))
                    .withMechanics(List.of(new WallChargeRule(List.of(0.012f, 0.016f, 0.02f), 60)))
                    .withPhases(Phases.startingIn(BoardMood.calm())
                            .thenAtHealth(0.666f, BoardMood.dark(Darkness.DIM))
                            .thenAtHealth(0.333f, BoardMood.dark(Darkness.BLACK))),
            240);

    /** Square corners, as a maze's are: a rounded one would leave a corner cell buildable. */
    private static final PathColor STONE_COLOR = PathColor.of(200, 170, 120);
    private static final PathDefinition MAZE_PATH = PathDefinition.of(
                    List.of(
                            new Point(1, -1), new Point(1, 5), new Point(2, 5), new Point(2, 2), new Point(7, 2),
                            new Point(7, 1), new Point(2, 1), new Point(2, 0), new Point(8, 0), new Point(8, 8),
                            new Point(7, 8), new Point(7, 3), new Point(6, 3), new Point(6, 6), new Point(1, 6),
                            new Point(1, 7), new Point(6, 7), new Point(6, 8), new Point(0, 8), new Point(0, 0),
                            new Point(-1, 0)))
            .withColor(STONE_COLOR)
            .withShortcuts(List.of(
                    new ShortcutDefinition(new Point(7, 2), new Point(8, 2)),
                    new ShortcutDefinition(new Point(6, 6), new Point(6, 7)),
                    new ShortcutDefinition(new Point(1, 6), new Point(0, 6))));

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
                            "2 e 4 veteran armored1 walker veteran unstoppable yeti veteran golem " +
                            "e 4 veteran runner veteran healing magma 6 veteran regenerating2 shielded walker 2 veteran knight " +
                            "e 4 elite walker elite golem elite knight 3 elite walker " +
                            "e 2 elite unstoppable templar " +
                            "8 e elite exalted regenerating2 magma"),
            // 2 - Elite, with Talos: a shield to strip, pierce, block or turn; its fall brings down the cracked wall
            //     nearest it, a shortcut for everything after
            RoundDefinition.of(
                    "w100 elite (2 armored1 magma 3 warding golem 4 agile1 rich bronzeBull " +
                            "e talos e " +
                            "exalted rich bronzeBull unstoppable bronzeBull exalted rich bronzeBull unstoppable bronzeBull " +
                            "2 regenerating2 huge golem commanding golem 2 screaming magma)"),
            // 3 - boss: the Minotaur, first in its round, charges every cracked wall still standing and skips a loop
            //     through each it breaks; the rest of the round takes its holes
            RoundDefinition.of("elite (minotaur 20 e 4 unstoppable bronzeBull e golem 3 e 4 screaming exalted bronzeBull)"));

    static final LevelDefinition DEFINITION = LevelDefinition
            .of(LEVEL_NAME, 9, 9, List.of(MAZE_PATH), ROUNDS)
            .withDescription(LEVEL_DESCRIPTION)
            .withStartingCredits(STARTING_CREDITS)
            .withStartingLives(STARTING_LIVES)
            .withGround(BoardGround.of(0x2E2A22, GroundMotif.FLAGSTONES, 0x3A352B)
                    .withLight(BoardLight.of(0xFFF0D0, 0x141A28, 0x6E6656)).withHaze(0.25f))
            .withCustomRankedEnemies(List.of(BRONZE_BULL, TALOS, MINOTAUR));

    private LabyrinthLevel() {
    }
}
