package td.level;

import td.board.BoardGround;
import td.board.BoardLight;
import td.board.GroundMotif;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.ShieldTemplate;
import td.effect.SprintTemplate;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.HealthThresholdTrigger;
import td.enemy.HurtSpeedTrait;
import td.enemy.IdentifiedTrait;
import td.enemy.ImmunityTrait;
import td.enemy.OnceTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.SelfTarget;
import td.path.PathColor;
import td.path.Point;
import td.stat.DisruptionAura;
import td.stat.EnemyStat;
import td.wave.PathDefinition;
import td.wave.ShortcutDefinition;
import td.wave.WaveDefinition;

import java.util.List;

/**
 * The Labyrinth: one lane fills every cell of a small board but the nine at its heart, so the defence is whatever
 * nine towers, in whatever order, the player chooses to raise there. Three rounds: a long one that pays for the
 * defence, a round of Bosses around a guardian whose shield only a tower's answer to shields gets through, and the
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
     * recast again and again. A tower that strips, pierces, blocks or turns shields is the way in.
     */
    private static final RankedEnemy TALOS = RankedEnemy.unique(
            EnemyDefinition.of("talos", "Talos", 3000, 60, 0.35f, BodyArchetype.TALOS)
                    .withDescription("The bronze guardian of the island. One vein of ichor runs through it, "
                            + "and the shield never stops.")
                    .withStats(75f, 75f, 0f, 0f, -25f, 0f, -60f, 25f)
                    .withTraits(List.of(new ImmunityTrait(EffectKind.DAZED), new ImmunityTrait(EffectKind.FREEZE)))
                    .withAbilities(List.of(
                            new Ability(AbilityTerm.BRONZE_SHELL, new OnceTrigger(1),
                                    new ApplyEffectAction(ShieldTemplate.untilBroken(6000f), new SelfTarget())),
                            new Ability(AbilityTerm.BRONZE_SHELL, new PeriodicTrigger(240),
                                    new ApplyEffectAction(ShieldTemplate.untilBroken(3000f), new SelfTarget())).withCast(CastTime.walking(20)))),
            180);

    /**
     * The Minotaur: thick-hided and hard to slow, bellowing so the towers near it falter, charging from time to
     * time and faster the more it bleeds, and once badly hurt a frenzy that heals it and sends it running.
     */
    private static final RankedEnemy MINOTAUR = RankedEnemy.unique(
            EnemyDefinition.of("minotaur", "The Minotaur", 12000, 0, 0.5f, BodyArchetype.MINOTAUR)
                    .withDescription("Born of a queen and a bull, kept at the heart of the maze. It knows every turn.")
                    .withStats(90f, 60f, 8f, 0f, 0f, 100f, 60f, 50f)
                    .withDisruption(new DisruptionAura(3.4375f, 0.65f, 1.5f))
                    .withTraits(List.of(new HurtSpeedTrait(2.05f), new ImmunityTrait(EffectKind.FREEZE)))
                    .withAbilities(List.of(
                            new Ability(AbilityTerm.OXHIDE_SHIELD, new OnceTrigger(1),
                                    new ApplyEffectAction(ShieldTemplate.untilBroken(1500), new SelfTarget())),
                            new Ability(AbilityTerm.CHARGE, new PeriodicTrigger(100),
                                    new ApplyEffectAction(new SprintTemplate(30), new SelfTarget())).withCast(CastTime.focused(20)),
                            new Ability(AbilityTerm.BLOODLUST, new HealthThresholdTrigger(0.666f),
                                    new ApplyEffectAction(new SprintTemplate(80), new SelfTarget())).withCast(CastTime.walking(10)),
                            new Ability(AbilityTerm.BLOODLUST, new HealthThresholdTrigger(0.333f),
                                    new ApplyEffectAction(new HealTemplate(10f, 200), new SelfTarget())).withCast(CastTime.walking(10)),
                            new Ability(AbilityTerm.BLOODLUST, new HealthThresholdTrigger(0.333f),
                                    new ApplyEffectAction(new SprintTemplate(160), new SelfTarget())).withCast(CastTime.walking(10)))),
            240);

    /** Square corners, as a maze's are: a rounded one would leave a corner cell buildable. */
    private static final PathColor STONE_COLOR = PathColor.of(200, 170, 120);
    private static final PathDefinition MAZE_PATH = PathDefinition.of(
                    List.of(
                            new Point(1, -1), new Point(1, 5), new Point(2, 5), new Point(2, 2), new Point(7, 2),
                            new Point(7, 1), new Point(2, 1), new Point(2, 0), new Point(8, 0), new Point(8, 8),
                            new Point(7, 8), new Point(7, 3), new Point(6, 3), new Point(6, 6), new Point(1, 6),
                            new Point(1, 7), new Point(6, 7), new Point(6, 8), new Point(0, 8), new Point(0, 0),
                            new Point(-1, 0)),
                    List.of(
                            new WaveDefinition("10 walker 3 knight 8 walker 4 runner " +
                                    "3 e 2 soldier column 3 poor walker 3 soldier column 3 poor knight 2 soldier templar 4 soldier swarm 4 walker soldier yeti soldier golem " +
                                    "4 e 5 soldier column 5 poor knight " +
                                    "4 e 4 soldier runner 6 veteran walker 3 veteran knight veteran taunting exalted golem " +
                                    "e veteran exalted mender 2 veteran swarm 3 templar veteran templar veteran column 2 juggernaut " +
                                    "2 e 4 veteran armored1 walker veteran unstoppable yeti veteran golem " +
                                    "e 4 veteran runner veteran healing magma 6 veteran regenerating2 shielded walker 2 veteran knight " +
                                    "e 4 elite walker elite golem elite knight 3 elite walker " +
                                    "e 2 elite unstoppable templar " +
                                    "8 e elite exalted regenerating2 magma"),
                            new WaveDefinition("w100 elite (2 armored1 magma 3 warding golem 4 agile1 rich bronzeBull " +
                                    "e talos e " +
                                    "exalted rich bronzeBull unstoppable bronzeBull exalted rich bronzeBull unstoppable bronzeBull " +
                                    "2 regenerating2 huge golem commanding golem 2 screaming magma)"),
                            new WaveDefinition("elite (4 unstoppable bronzeBull e golem e minotaur 3 e 4 screaming exalted bronzeBull)")))
            .withColor(STONE_COLOR)
            .withShortcuts(List.of(
                    new ShortcutDefinition(new Point(7, 2), new Point(8, 2)),
                    new ShortcutDefinition(new Point(6, 6), new Point(6, 7)),
                    new ShortcutDefinition(new Point(1, 6), new Point(0, 6))));

    static final LevelDefinition DEFINITION = LevelDefinition
            .of(LEVEL_NAME, 9, 9, List.of(MAZE_PATH))
            .withDescription(LEVEL_DESCRIPTION)
            .withStartingCredits(STARTING_CREDITS)
            .withStartingLives(STARTING_LIVES)
            .withGround(BoardGround.of(0x2E2A22, GroundMotif.FLAGSTONES, 0x3A352B)
                    .withLight(BoardLight.of(0xFFF0D0, 0x141A28, 0x6E6656)).withHaze(0.25f))
            .withCustomRankedEnemies(List.of(BRONZE_BULL, TALOS, MINOTAUR));

    private LabyrinthLevel() {
    }
}
