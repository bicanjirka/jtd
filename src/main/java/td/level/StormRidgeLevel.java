package td.level;

import td.board.BoardGround;
import td.board.BoardLight;
import td.board.GroundMotif;
import td.board.GroundSign;
import td.effect.Cleanse;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyDefinition;
import td.enemy.IdentifiedAbility;
import td.enemy.LeaveZoneAction;
import td.enemy.OnDeathTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.Rank;
import td.enemy.RankGrowth;
import td.enemy.RankedEnemy;
import td.enemy.ShoveAlliesAction;
import td.enemy.SpawnEnemiesAction;
import td.path.PathColor;
import td.path.Point;
import td.path.smoothing.CornerSmoothing;
import td.wave.PathDefinition;
import td.wave.WaveDefinition;

import java.util.List;
import java.util.stream.Stream;

/**
 * The Storm Ridge: two lanes cross a ridge as a storm breaks. Gales shove whatever walks beside them further along,
 * so a defence has to hold the length of a lane rather than one corner of it; clouds burst into rain; and at the end
 * the storm's twins, one down each lane, who have to fall close together.
 */
final class StormRidgeLevel {

    private static final String LEVEL_NAME = "The Storm Ridge";
    private static final String LEVEL_DESCRIPTION = "Two lanes cross the ridge as the storm breaks. Lightning strikes "
            + "and thunder follows - and whichever falls first, the other calls back.";
    private static final int STARTING_CREDITS = 135;
    private static final int STARTING_LIVES = 4;

    /** What a cloud bursts into: tiny, quick and a little nimble. */
    private static final RankedEnemy RAINDROP = RankedEnemy
            .startingAt(EnemyDefinition.of("raindrop", "Raindrop", 5, 1, 2.0f, BodyArchetype.RAINDROP)
                            .withDescription("One drop of a burst cloud. There are always more.")
                            .withAgility(40f),
                    RankGrowth.stepped(9, 30, 77, 236).paying(1, 1, 1, 1))
            .build();

    /**
     * A slow cloud that bursts into rain when it dies, and from Elite leaves rain behind it that heals. As a Champion
     * its drops are heavier instead of more, and its rain puts out fires.
     */
    private static final RankedEnemy RAINCLOUD = RankedEnemy
            .startingAt(EnemyDefinition.of("raincloud", "Raincloud", 100, 2, 0.9f, BodyArchetype.RAINCLOUD)
                    .withDescription("Heavy with rain. Burst it, and the rain still comes down the lane.")
                    .withMagicResist(30f)
                    .withIdentifiedAbilities(List.of(downpour(2))),
                    RankGrowth.stepped(200, 800, 2000, 9000).paying(2, 3, 7, 11))
            .thenAt(Rank.SOLDIER, e -> e.withAdditionalAbilities(List.of(downpour(5))))
            .thenAt(Rank.VETERAN, e -> e
                    .withStats(0f, 25f, 0f, 4f, 10f, 0f, 0f, 40f)
                    .withAdditionalAbilities(List.of(downpour(12))))
            .thenAt(Rank.ELITE, e -> e
                    .withStats(0f, 60f, 0f, 8f, 25f, 0f, 0f, 70f)
                    .withAdditionalAbilities(List.of(IdentifiedAbility.named("rain", new Ability(AbilityTerm.HEALING_POOL,
                            new PeriodicTrigger(60), LeaveZoneAction.healingGround(0.8f, 80, 2f))))))
            .thenAt(Rank.CHAMPION, e -> e
                    .withStats(0f, 90f, 0f, 12f, 25f, 40f, 0f, 70f)
                    .withAdditionalAbilities(List.of(heavyDownpour(12), IdentifiedAbility.named("rain", new Ability(AbilityTerm.DOWNPOUR,
                            new PeriodicTrigger(60), LeaveZoneAction.rain(0.8f, 80, 2f))))))
            .build();

    /**
     * A whirlwind that shoves the enemies beside it further along the lane, harder with rank; as a Champion its gust
     * also lifts their slows.
     */
    private static final RankedEnemy GALE = RankedEnemy
            .startingAt(EnemyDefinition.of("gale", "Gale", 120, 3, 1.4f, BodyArchetype.GALE)
                    .withDescription("The wind at the storm's back. Whatever walks beside it walks faster than it should.")
                    .withAgility(15f)
                    .withIdentifiedAbilities(List.of(gust(1.5f, 1.2f))),
                    RankGrowth.stepped(130, 400, 800, 2250).paying(5, 5, 24, 37))
            .thenAt(Rank.SOLDIER, e -> e.withAdditionalAbilities(List.of(gust(1.5f, 1.2f))))
            .thenAt(Rank.VETERAN, e -> e
                    .withStats(10f, 20f, 0f, 0f, 20f, 15f, 0f, 20f)
                    .withAdditionalAbilities(List.of(gust(1.5f, 1.3f))))
            .thenAt(Rank.ELITE, e -> e
                    .withStats(15f, 35f, 0f, 0f, 30f, 30f, 0f, 40f)
                    .withAdditionalAbilities(List.of(gust(1.8f, 1.6f))))
            .thenAt(Rank.CHAMPION, e -> e
                    .withStats(25f, 50f, 0f, 0f, 30f, 60f, 0f, 40f)
                    .withAdditionalAbilities(List.of(gust(AbilityTerm.UPDRAFT,
                            new ShoveAlliesAction(2.0f, 2.0f).lifting(Cleanse.slows())))))
            .build();

    private static final CornerSmoothing SMOOTHING = CornerSmoothing.arc(0.4, 10);

    /** The long road, back and forth across the ridge: where the heavy half of the storm walks. */
    private static final PathColor THUNDER_COLOR = PathColor.of(95, 115, 235);
    private static final PathDefinition THUNDER_ROAD = PathDefinition.smoothed(
                    List.of(
                            new Point(-1, 2), new Point(13, 2), new Point(13, 5), new Point(2, 5),
                            new Point(2, 8), new Point(16, 8)),
                    List.of(
                            new WaveDefinition("6 raincloud e 4 walker"),
                            new WaveDefinition("column 4 knight e 2 raincloud e 4 walker"),
                            new WaveDefinition("gale column 5 walker 2 e gale column 5 walker"),
                            new WaveDefinition("soldier (3 raincloud e relay e 3 raincloud)"),
                            new WaveDefinition("soldier (gale column 6 knight e 4 raincloud e yeti)"),
                            new WaveDefinition("soldier (jamming raincloud 4 raincloud e gale column 6 walker)"),
                            new WaveDefinition("veteran (2 yeti e gale column 6 knight e 3 raincloud)").withClearBonus(15),
                            new WaveDefinition("w30 veteran (healing raincloud 4 raincloud e gale column 6 walker)"),
                            new WaveDefinition("veteran (juggernaut gale e column 6 knight e 4 raincloud e relay)"),
                            new WaveDefinition("veteran (elite huge raincloud 3 raincloud e 2 gale column 8 knight)"),
                            new WaveDefinition("veteran (elite gale column 8 knight e elite jamming raincloud 4 raincloud e golem)"),
                            new WaveDefinition("veteran (thunder e column 6 knight e elite gale e 4 raincloud)")),
                    SMOOTHING)
            .withColor(THUNDER_COLOR);

    /** The short lane, cutting the road twice: where the quick half of the storm strikes. */
    private static final PathColor LIGHTNING_COLOR = PathColor.of(255, 225, 70);
    private static final PathDefinition LIGHTNING_LANE = PathDefinition.smoothed(
                    List.of(
                            new Point(12, -1), new Point(12, 2), new Point(9, 10), new Point(7, 10),
                            new Point(3, 2), new Point(3, -1)),
                    List.of(
                            new WaveDefinition("2 runner e swarm 6 raindrop"),
                            new WaveDefinition("drip 3 courier e 4 runner e skirmisher"),
                            new WaveDefinition("soldier (swarm 8 raindrop e gale 4 runner e skirmisher)"),
                            new WaveDefinition("soldier (drip 4 courier e raincloud e 3 runner)"),
                            new WaveDefinition("soldier (line 4 skirmisher e swarm 10 raindrop e 2 runner)"),
                            new WaveDefinition("veteran (gale 4 runner e drip 3 courier)"),
                            new WaveDefinition("veteran (swarm 12 raindrop e gale e swarm 12 raindrop e 3 runner)"),
                            new WaveDefinition("veteran (line 3 skirmisher e 2 raincloud e drip 4 courier)"),
                            new WaveDefinition("veteran (gale 4 runner e gale 4 agile1 runner)"),
                            new WaveDefinition("veteran (drip 5 courier e swarm 12 raindrop e line 3 skirmisher)"),
                            new WaveDefinition("veteran (elite runner e gale 4 courier e swarm 12 mite e line 3 skirmisher)"),
                            new WaveDefinition("veteran (24 e lightning e swarm 10 raindrop)")),
                    SMOOTHING)
            .withColor(LIGHTNING_COLOR);

    static final LevelDefinition DEFINITION = LevelDefinition
            .of(LEVEL_NAME, 16, 11, List.of(THUNDER_ROAD, LIGHTNING_LANE))
            .withDescription(LEVEL_DESCRIPTION)
            .withStartingCredits(STARTING_CREDITS)
            .withStartingLives(STARTING_LIVES)
            .withGround(BoardGround.of(0x1C2230, GroundMotif.RAIN, 0x252D3E)
                    .withLight(BoardLight.of(0xC8D8FF, 0x0A0E1C, 0x4A5670)).withHaze(0.35f)
                    .withSign(GroundSign.STARS))
            .withCustomRankedEnemies(Stream.concat(Stream.of(RAINDROP, RAINCLOUD, GALE), StormTwinsEnemy.pair().stream()).toList());

    private StormRidgeLevel() {
    }

    /** When it dies, it bursts into {@code drops} raindrops. */
    private static IdentifiedAbility downpour(int drops) {
        return IdentifiedAbility.named("downpour", new Ability(AbilityTerm.BROOD, new OnDeathTrigger(),
                new SpawnEnemiesAction("raindrop", AbilitySpawnShape.brood(drops, 1f, 1f), false)));
    }

    /**
     * The same burst of heavier drops, which pay nothing, since a drop pays its rank's bounty whatever its health. The
     * drops already climb their own ladder with the cloud, so a little extra weight keeps them minions.
     */
    private static IdentifiedAbility heavyDownpour(int drops) {
        return IdentifiedAbility.named("downpour", new Ability(AbilityTerm.BROOD, new OnDeathTrigger(),
                new SpawnEnemiesAction("raindrop", AbilitySpawnShape.brood(drops, 1.5f, 0f), false)));
    }

    /** Every four seconds, shoves the enemies within {@code reachCells} {@code distanceCells} further along. */
    private static IdentifiedAbility gust(float reachCells, float distanceCells) {
        return gust(AbilityTerm.GUST, new ShoveAlliesAction(reachCells, distanceCells));
    }

    private static IdentifiedAbility gust(AbilityTerm term, ShoveAlliesAction shove) {
        return IdentifiedAbility.named("gust", new Ability(term, new PeriodicTrigger(80), shove).withCast(CastTime.walking(20)));
    }
}
