package td.level;

import td.board.BoardGround;
import td.board.BoardLight;
import td.board.GroundMotif;
import td.board.GroundSign;
import td.effect.CrackTemplate;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.ShieldTemplate;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.CrumbleTrait;
import td.enemy.EnemyDefinition;
import td.enemy.HealthThresholdTrigger;
import td.enemy.HurtSpeedTrait;
import td.enemy.IdentifiedAbility;
import td.enemy.IdentifiedTrait;
import td.enemy.ImmunityTrait;
import td.enemy.KinFallenNearbyTrigger;
import td.enemy.OnDeathTrigger;
import td.enemy.OnFreezeTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.RadiusTarget;
import td.enemy.Rank;
import td.enemy.RankGrowth;
import td.enemy.RankedEnemy;
import td.enemy.RewindAction;
import td.enemy.SelfTarget;
import td.enemy.SpawnEnemiesAction;
import td.enemy.TemperedTrait;
import td.path.PathColor;
import td.path.Point;
import td.path.smoothing.CornerSmoothing;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;

import java.util.List;

/**
 * The Last Hour: three lanes through the waist of an hourglass, and an enemy that is time running out. Sandlings
 * crumble on their own, so what holds them back is worth more than what hits them; Timekeepers turn their allies'
 * health back; Glass Sentinels shrug off small hits and shatter under crits; and at the end the Keeper of Hours,
 * who turns back what was done to it unless it is stopped from casting.
 */
final class LastHourLevel {

    private static final String LEVEL_NAME = "The Last Hour";
    private static final String LEVEL_DESCRIPTION = "Sand falls through the waist of the glass, and the hour runs out "
            + "with it. Hold the sand still - and never let the Keeper turn it back.";
    private static final int STARTING_CREDITS = 120;
    private static final int STARTING_LIVES = 4;

    /**
     * A grain of the hour: quick, and crumbling away on its own about as fast as it crosses the board, at every rank,
     * so a slowed Sandling never arrives.
     */
    private static final RankedEnemy SANDLING = RankedEnemy
            .startingAt(EnemyDefinition.of("sandling", "Sandling", 70, 1, 1.5f, BodyArchetype.SANDLING)
                    .withDescription("A handful of the hour's sand, running down the glass. Hold it back and it is gone.")
                    .withAgility(25f)
                    .withIdentifiedTraits(List.of(crumble(4f))), RankGrowth.of(14f))
            .thenAt(Rank.SOLDIER, e -> e.withAdditionalTraits(List.of(crumble(7f))))
            .thenAt(Rank.VETERAN, e -> e
                    .withStats(10f, 10f, 0f, 0f, 45f, 0f, 0f, 10f)
                    .withAdditionalTraits(List.of(crumble(14f))))
            .build()
            .cappedAt(Rank.VETERAN);

    /** A walking clock that turns the health of the allies around it back, further with rank, and as a Champion its own. */
    private static final RankedEnemy TIMEKEEPER = RankedEnemy
            .startingAt(EnemyDefinition.of("timekeeper", "Timekeeper", 130, 3, 1.0f, BodyArchetype.TIMEKEEPER)
                    .withDescription("Keeps the hour for the others: whatever they lose, it gives back.")
                    .withIdentifiedAbilities(List.of(rewindAround(50))),
                    RankGrowth.stepped(210, 600, 1300, 3600).paying(4, 10, 26, 49))
            .thenAt(Rank.SOLDIER, e -> e.withAdditionalAbilities(List.of(rewindAround(40))))
            .thenAt(Rank.VETERAN, e -> e
                    .withStats(10f, 15f, 0f, 2f, 0f, 15f, 10f, 20f)
                    .withAdditionalAbilities(List.of(rewindAround(50))))
            .thenAt(Rank.ELITE, e -> e
                    .withStats(15f, 25f, 0f, 3f, 10f, 25f, 15f, 25f)
                    .withAdditionalAbilities(List.of(rewindAround(60))))
            .thenAt(Rank.CHAMPION, e -> e
                    .withStats(20f, 30f, 0f, 4f, 10f, 60f, 20f, 30f)
                    .withAdditionalAbilities(List.of(rewindAround(80), IdentifiedAbility.anonymous(new Ability(
                            AbilityTerm.REWIND, new HealthThresholdTrigger(0.25f),
                            new RewindAction(40, new SelfTarget())).withCast(CastTime.focused(20))))))
            .build();

    /**
     * Glass: thick against every small hit, either type, shattering under a crit and cracking when frozen. As a
     * Champion it hardens to the crits it lives through, and its shards shield the allies near it.
     */
    private static final RankedEnemy GLASS_SENTINEL = RankedEnemy
            .startingAt(EnemyDefinition.of("glassSentinel", "Glass Sentinel", 156, 4, 0.8f, BodyArchetype.GLASS_SENTINEL)
                    .withDescription("Cut from the glass itself. A small hit only rings on it; a hard one shatters it.")
                    .withStats(0f, 0f, 8f, 8f, 0f, -10f, -70f, 5f)
                    .withIdentifiedAbilities(List.of(brittle(1))),
                    RankGrowth.stepped(230, 680, 2578, 6354).paying(5, 9, 24, 48))
            .thenAt(Rank.SOLDIER, e -> e.withPlating(15f).withInsulation(15f))
            .thenAt(Rank.VETERAN, e -> e
                    .withPlating(19f)
                    .withInsulation(19f)
                    .withAdditionalAbilities(List.of(brittle(2))))
            .thenAt(Rank.ELITE, e -> e
                    .withStats(25f, 25f, 23f, 23f, 0f, -20f, -60f, 30f)
                    .withAdditionalAbilities(List.of(brittle(3))))
            .thenAt(Rank.CHAMPION, e -> e
                    .withStats(60f, 60f, 25f, 25f, 0f, -40f, -50f, 70f)
                    .withTraits(List.of(new TemperedTrait(15f, 6)))
                    .withAdditionalAbilities(List.of(IdentifiedAbility.anonymous(new Ability(AbilityTerm.SHATTER,
                            new OnDeathTrigger(), new ApplyEffectAction(new ShieldTemplate(500f, 100), new RadiusTarget(2.5f)))))))
            .build();

    /** Each freeze that lands cracks it {@code stacks} stacks deep. */
    private static IdentifiedAbility brittle(int stacks) {
        return IdentifiedAbility.named("brittle", new Ability(AbilityTerm.BRITTLE, new OnFreezeTrigger(),
                new ApplyEffectAction(new CrackTemplate(stacks), new SelfTarget())));
    }

    /**
     * A brute of packed sand that runs faster as it is hurt and falls apart into Sandlings; as a Champion, the sand of
     * every Sandling that falls near it heals it.
     */
    private static final RankedEnemy REAVER = RankedEnemy
            .startingAt(EnemyDefinition.of("sandReaver", "Sand Reaver", 110, 6, 1.28f, BodyArchetype.REAVER)
                    .withDescription("Sand packed hard into a brute. It runs faster as it is hurt, and when it falls, "
                            + "it falls apart.")
                    .withHealthDivisor(0.8f)
                    .withPlating(1f)
                    .withInsulation(1f)
                    .withIdentifiedTraits(List.of(IdentifiedTrait.named("hurtSpeed", new HurtSpeedTrait(1.3f))))
                    .withIdentifiedAbilities(List.of(
                            panicShield(34f),
                            IdentifiedAbility.named("splitOnDeath",
                                    new Ability(AbilityTerm.SPLIT, new OnDeathTrigger(), new SpawnEnemiesAction("sandling", 2, false))))),
                    RankGrowth.stepped(190, 560, 1250, 4182).paying(10, 15, 18, 25))
            .thenAt(Rank.SOLDIER, e -> e
                    .withAdditionalAbilities(List.of(panicShield(59f))))
            .thenAt(Rank.VETERAN, e -> e
                    .withStats(10f, 10f, 2f, 2f, 10f, 0f, 50f, 20f)
                    .withAdditionalAbilities(List.of(panicShield(175f))))
            .thenAt(Rank.ELITE, e -> e
                    .withStats(25f, 25f, 6f, 6f, 25f, 0f, 100f, 30f)
                    .withAdditionalTraits(List.of(IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.DAZED))))
                    .withAdditionalAbilities(List.of(panicShield(390f))))
            .thenAt(Rank.CHAMPION, e -> e
                    .withStats(55f, 40f, 10f, 6f, 25f, 60f, 100f, 50f)
                    .withAdditionalTraits(List.of(IdentifiedTrait.named("hurtSpeed", new HurtSpeedTrait(1.9f))))
                    .withAdditionalAbilities(List.of(panicShield(656f), IdentifiedAbility.anonymous(new Ability(AbilityTerm.REAP,
                            new KinFallenNearbyTrigger("sandling", 3f), new ApplyEffectAction(new HealTemplate(10f, 20), new SelfTarget())).withCooldown(20)))))
            .build();

    /** A shield that holds until broken, once it is badly wounded. */
    private static IdentifiedAbility panicShield(float points) {
        return IdentifiedAbility.named("panicShield", new Ability(AbilityTerm.PANIC, new HealthThresholdTrigger(0.25f),
                new ApplyEffectAction(ShieldTemplate.untilBroken(points), new SelfTarget())).withCast(CastTime.walking(10)));
    }

    private static final CornerSmoothing SMOOTHING = CornerSmoothing.quadraticBezier(0.28, 12);

    /** Into the glass from the top left, down through the waist and out at the bottom. */
    private static final PathColor GLASS_COLOR = PathColor.of(140, 215, 225);
    private static final PathDefinition GLASS_PATH = PathDefinition.smoothed(
                    List.of(
                            new Point(-1, 1), new Point(7, 1), new Point(7, 5),
                            new Point(5, 7), new Point(2, 9), new Point(2, 15)), SMOOTHING)
            .withColor(GLASS_COLOR);

    /** Into the glass from the top, crossing the glass lane at the waist and out to the left. */
    private static final PathColor SAND_COLOR = PathColor.of(235, 195, 110);
    private static final PathDefinition SAND_PATH = PathDefinition.smoothed(
                    List.of(
                            new Point(2, -1), new Point(2, 5), new Point(5, 7),
                            new Point(7, 9), new Point(7, 13), new Point(-1, 13)), SMOOTHING)
            .withColor(SAND_COLOR);

    /** Out of the waist itself, a short loop round the left of the glass and back across it. */
    private static final PathColor DUSK_COLOR = PathColor.of(230, 110, 90);
    private static final PathDefinition DUSK_PATH = PathDefinition.smoothed(
                    List.of(
                            new Point(9, 5), new Point(2, 5), new Point(0, 7),
                            new Point(2, 9), new Point(9, 9)), SMOOTHING)
            .withColor(DUSK_COLOR);

    /** One wave script per lane, in path order: dusk, glass, sand. Each round is headed by its number. */
    private static final List<RoundDefinition> ROUNDS = List.of(
            // 1 - opening: the starting credits are to be sized to it; the level is not yet retuned on the team
            //     yardstick (TODO.md)
            RoundDefinition.of(
                    "3 sandling",
                    "swarm 8 sandling e 4 walker",
                    "6 walker e swarm 6 sandling"),
            // 2
            RoundDefinition.of(
                    "swarm 6 sandling",
                    "column 4 knight e swarm 8 sandling",
                    "glassSentinel e 4 walker"),
            // 3
            RoundDefinition.of(
                    "sandReaver",
                    "timekeeper column 5 walker e swarm 8 sandling",
                    "swarm 10 sandling e 2 runner").withClearBonus(15),
            // 4 - gate: Soldiers on three lanes
            RoundDefinition.of(
                    "soldier (swarm 10 sandling e sandReaver)",
                    "soldier (glassSentinel e column 6 walker)",
                    "soldier (timekeeper column 4 walker)").withClearBonus(30),
            // 5
            RoundDefinition.of(
                    "soldier (2 sandReaver)",
                    "soldier (swarm 12 sandling e timekeeper 4 runner)",
                    "soldier (3 glassSentinel e swarm 8 sandling)"),
            // 6
            RoundDefinition.of(
                    "soldier (timekeeper swarm 10 sandling e sandReaver)",
                    "soldier (timekeeper 2 glassSentinel e column 6 knight)",
                    "soldier (drip 4 courier e swarm 12 sandling)"),
            // 7
            RoundDefinition.of(
                    "veteran (soldier sandReaver e swarm 10 sandling)",
                    "veteran (swarm 12 sandling e swarm 12 sandling)",
                    "veteran (timekeeper column 6 walker e glassSentinel)").withClearBonus(40),
            // 8 - gate: Timekeepers on every lane
            RoundDefinition.of(
                    "veteran (soldier sandReaver timekeeper)",
                    "veteran (shielded glassSentinel glassSentinel timekeeper e 3 runner)",
                    "veteran (timekeeper column 6 knight)").withClearBonus(75),
            // 9
            RoundDefinition.of(
                    "veteran (2 sandReaver e swarm 12 sandling)",
                    "veteran (elite timekeeper column 6 walker e swarm 12 sandling)",
                    "veteran (swarm 12 sandling e 2 glassSentinel)").withClearBonus(60),
            // 10
            RoundDefinition.of(
                    "veteran (timekeeper column 4 knight)",
                    "veteran (drip 6 courier e 2 timekeeper 2 glassSentinel)",
                    "veteran (elite glassSentinel e swarm 12 sandling)").withClearBonus(100),
            // 11 - gate: an Elite on every lane
            RoundDefinition.of(
                    "veteran (elite sandReaver e swarm 12 sandling)",
                    "veteran (swarm 12 sandling e elite timekeeper column 6 knight)",
                    "veteran (elite glassSentinel 2 glassSentinel e timekeeper swarm 12 sandling)").withClearBonus(95),
            // 12 - gate and boss: the Keeper of Hours down the dusk lane; its Rewind turns every other enemy back,
            //     killed ones included; past half it stands at a crossing and a horde pours out onto both lanes there,
            //     and from its last third every lane runs the other way
            RoundDefinition.of(
                    "keeperOfHours e 2 elite timekeeper",
                    "veteran (6 e elite timekeeper swarm 12 sandling e 2 elite glassSentinel)",
                    "veteran (8 e swarm 12 sandling e elite timekeeper 4 knight)"));

    static final LevelDefinition DEFINITION = LevelDefinition
            .of(LEVEL_NAME, 9, 15, List.of(DUSK_PATH, GLASS_PATH, SAND_PATH), ROUNDS)
            .withDescription(LEVEL_DESCRIPTION)
            .withStartingCredits(STARTING_CREDITS)
            .withStartingLives(STARTING_LIVES)
            .withCardColor(GLASS_COLOR)
            .withGround(BoardGround.of(0x131F21, GroundMotif.DUNES, 0x1A282A)
                    .withLight(BoardLight.of(0xFFC890, 0x10203A, 0x4E6A70)).withHaze(0.2f)
                    .withSign(GroundSign.SAND, "keeperOfHours"))
            // What the Reaver and the Keeper call, before them.
            .withCustomRankedEnemies(List.of(SANDLING, TIMEKEEPER, GLASS_SENTINEL, REAVER, KeeperEnemy.keeper()));

    private LastHourLevel() {
    }

    /** Loses {@code pointsPerSecond} health a second, replacing what an earlier rank lost. */
    private static IdentifiedTrait crumble(float pointsPerSecond) {
        return IdentifiedTrait.named("crumble", new CrumbleTrait(pointsPerSecond));
    }

    /** Every seven seconds, turns the health of the allies near it back {@code windowTicks}. */
    private static IdentifiedAbility rewindAround(int windowTicks) {
        return IdentifiedAbility.named("rewind", new Ability(AbilityTerm.REWIND, new PeriodicTrigger(140),
                new RewindAction(windowTicks, new RadiusTarget(2.8125f))).withCast(CastTime.walking(30)));
    }
}
