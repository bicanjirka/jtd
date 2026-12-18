package td.level;

import td.board.BoardGround;
import td.board.BoardLight;
import td.board.GroundMotif;
import td.board.GroundSign;
import td.effect.ShieldTemplate;
import td.effect.SprintTemplate;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.HivemindTrait;
import td.enemy.HurtSpeedTrait;
import td.enemy.IdentifiedAbility;
import td.enemy.IdentifiedTrait;
import td.enemy.LeaveZoneAction;
import td.enemy.MomentTrigger;
import td.enemy.OnDeathTrigger;
import td.enemy.OnceTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.RadiusTarget;
import td.enemy.Rank;
import td.enemy.RankGrowth;
import td.enemy.RankedEnemy;
import td.enemy.SelfTarget;
import td.enemy.SpawnEnemiesAction;
import td.path.PathColor;
import td.path.Point;
import td.path.smoothing.CornerSmoothing;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;

import java.util.List;

/**
 * The Amber Hive: one lane coiling through a comb, and a brood that is only strong together. Its workers and guards
 * harden for every ally beside them, so a defence has to break the pack apart; its larvae spin cocoons and hatch into
 * hornets if they are let walk; and at the end the Warden, who calls the brood to its side.
 */
final class AmberHiveLevel {

    private static final String LEVEL_NAME = "The Amber Hive";
    private static final String LEVEL_DESCRIPTION = "A trail coils through a comb of amber cells. The brood marches "
            + "together - pick it apart, or it will not fall. The Warden walks last.";
    private static final int STARTING_CREDITS = 80;
    private static final int STARTING_LIVES = 5;

    /** A Walker that never walks alone: tougher for every ally beside it, and as a Champion its death rouses them. */
    private static final RankedEnemy DRONE = EnemyCatalog.builtIn().ranked("walker").cappedAt(Rank.CHAMPION).cloneAs("drone",
            (rank, simple) -> {
                EnemyDefinition drone = simple
                        .withDisplayName("Drone")
                        .withArchetype(BodyArchetype.DRONE)
                        .withDescription("A worker of the hive. Never alone, and never as weak as it looks.")
                        .withAdditionalTraits(List.of(IdentifiedTrait.named("hivemind", HivemindTrait.near(4f, 10))));
                return rank == Rank.CHAMPION ? drone.withAdditionalAbilities(List.of(IdentifiedAbility.named("alarm",
                        new Ability(AbilityTerm.ALARM_PHEROMONE, new OnDeathTrigger(),
                                new ApplyEffectAction(new SprintTemplate(60), new RadiusTarget(2.5f)))))) : drone;
            });

    /** A slow, thick-shelled drone that hardens far more in company, and as a Champion in the company of the whole wave. */
    private static final RankedEnemy HIVE_GUARD = EnemyCatalog.builtIn().ranked("walker").cappedAt(Rank.CHAMPION).cloneAs("hiveGuard",
            (rank, simple) -> {
                EnemyDefinition guard = simple
                        .withDisplayName("Hive Guard")
                        .withArchetype(BodyArchetype.HIVE_GUARD)
                        .withDescription("A beetle in amber chitin. Alone it is slow; in a crowd it is a wall.")
                        .withHealthAndPrice(Math.round(simple.baseHealth() * 2.8f), simple.price() * 2)
                        .withBaseSpeed(simple.baseSpeed() / 2f)
                        .withPlating(5f);
                return rank == Rank.CHAMPION
                        ? guard.withTenacity(60f).withAdditionalTraits(List.of(IdentifiedTrait.named("hivemind", HivemindTrait.wholeHive(9f))))
                        : guard.withAdditionalTraits(List.of(IdentifiedTrait.named("hivemind", HivemindTrait.near(9f, 10))));
            });

    /**
     * The hive's Menders: from Veteran they also ward the allies near them with a shield that takes every damage type,
     * so the answer is to deny heals and shields, or to reach the nurse first.
     */
    private static final RankedEnemy NURSE = EnemyCatalog.builtIn().ranked("mender").cappedAt(Rank.CHAMPION).cloneAs("broodNurse",
            (rank, mender) -> {
                EnemyDefinition nurse = mender
                        .withDisplayName("Brood Nurse")
                        .withArchetype(BodyArchetype.NURSE)
                        .withDescription("Tends the brood on the march: heals it, and from Veteran wards it.");
                return switch (rank) {
                    case GRUNT, SOLDIER -> nurse;
                    case VETERAN -> warding(nurse, 140f);
                    case ELITE -> warding(nurse, 350f);
                    case CHAMPION, BOSS -> warding(nurse, 720f);
                };
            });

    /** The Nurses the Warden calls to walk behind her: the hive's own, at twice their pace, so they catch her up. */
    static final RankedEnemy WARDEN_NURSE = NURSE.cloneAs("wardenNurse", (_, nurse) -> nurse.withBaseSpeed(2 * nurse.baseSpeed()));

    /**
     * What a cocoon breaks open into: quick and nimble, faster still once it is hurt; as a Champion its sting stays in the
     * ground where it falls.
     */
    private static final RankedEnemy HORNET = RankedEnemy
            .startingAt(EnemyDefinition.of("hornet", "Hornet", 69, 3, 2.0f, BodyArchetype.HORNET)
                    .withDescription("What the cocoon was keeping. It does not walk the coil; it flies it.")
                    .withAgility(30f)
                    .withTenacity(10f)
                    .withResilience(-20f)
                    .withIdentifiedTraits(List.of(IdentifiedTrait.named("hurtSpeed", new HurtSpeedTrait(1.4f)))),
                    RankGrowth.stepped(117, 359, 880, 2765).paying(5, 8, 11, 20))
            .thenAt(Rank.SOLDIER, e -> e.withAgility(40f))
            .thenAt(Rank.VETERAN, e -> e
                    .withAgility(50f)
                    .withTenacity(15f)
                    .withAdditionalTraits(List.of(IdentifiedTrait.named("hivemind", HivemindTrait.near(6f, 10))))
                    .withAdditionalAbilities(List.of(IdentifiedAbility.named("sidestep", new Ability(AbilityTerm.SIDESTEP,
                            MomentTrigger.dodges(), new ApplyEffectAction(new SprintTemplate(20), new SelfTarget())).withCooldown(20)))))
            .thenAt(Rank.ELITE, e -> e
                    .withStats(40f, 40f, 0f, 0f, 65f, 25f, -30f, 30f)
                    .withAdditionalTraits(List.of(IdentifiedTrait.named("hurtSpeed", new HurtSpeedTrait(2.2f)))))
            .thenAt(Rank.CHAMPION, e -> e
                    .withStats(55f, 55f, 0f, 0f, 75f, 40f, -30f, 30f)
                    .withAdditionalAbilities(List.of(IdentifiedAbility.named("deathSting", new Ability(AbilityTerm.DEATH_STING,
                            new OnDeathTrigger(), LeaveZoneAction.jammingField(1.2f, 0.4f, 0.8f))))))
            .build();

    /** A larva left to walk long enough: still, armored and soft to a crit, and hatching unless it is broken open. */
    private static final RankedEnemy COCOON = RankedEnemy
            .startingAt(EnemyDefinition.of("cocoon", "Cocoon", 240, 3, 0f, BodyArchetype.COCOON)
                    .withDescription("Silk wound round something that is still changing. It will not be still for long.")
                    .withStats(30f, 0f, 4f, 0f, -20f, -20f, -40f, 0f)
                    .withIdentifiedAbilities(List.of(IdentifiedAbility.named("hatch", new Ability(AbilityTerm.HATCH,
                            new OnceTrigger(120), new SpawnEnemiesAction("hornet", 1, true))))),
                    RankGrowth.of(14f))
            .thenAt(Rank.SOLDIER, e -> e.withArmor(60f))
            .thenAt(Rank.VETERAN, e -> e.withStats(90f, 10f, 10f, 0f, -30f, -30f, -40f, 0f))
            .thenAt(Rank.ELITE, e -> e.withStats(140f, 25f, 15f, 5f, -35f, -35f, -40f, -10f))
            .build()
            .cappedAt(Rank.ELITE);

    /** A soft grub that crawls a while, then spins a cocoon where it stands. */
    private static final RankedEnemy LARVA = EnemyCatalog.builtIn().ranked("walker").cloneAs("larva",
            simple -> simple
                    .withDisplayName("Larva")
                    .withArchetype(BodyArchetype.LARVA)
                    .withDescription("Soft, slow and nothing to fear - if it dies before it spins.")
                    .withHealthAndPrice(Math.round(simple.baseHealth() * 0.9f), simple.price())
                    .withBaseSpeed(simple.baseSpeed() * 0.7f)
                    .withAdditionalAbilities(List.of(IdentifiedAbility.named("pupate", new Ability(AbilityTerm.PUPATE,
                            OnceTrigger.within(120, 280), new SpawnEnemiesAction("cocoon", 1, true)).withCast(CastTime.focused(20))))))
            .cappedAt(Rank.ELITE);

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

    /** The waves down the one lane, round by round. Each round is headed by its number. */
    private static final List<RoundDefinition> ROUNDS = List.of(
            // 1 - opening: the starting credits are to be sized to it; the level is not yet retuned on the team
            //     yardstick (TODO.md)
            RoundDefinition.of("column 8 drone 2 e column 6 drone"),
            // 2
            RoundDefinition.of("soldier (3 larva 2 e column 6 drone e 3 larva)"),
            // 3
            RoundDefinition.of("w12 soldier (column 6 drone e hiveGuard e column 6 drone e hiveGuard)"),
            // 4
            RoundDefinition.of("w12 soldier (broodNurse column 8 drone 2 e broodNurse column 8 drone e 3 hiveGuard)"),
            // 5 - gate: a Veteran larva rush; a larva left alive spins a cocoon that hatches a Hornet
            RoundDefinition.of("veteran (drip 6 larva e swarm 12 mite e drip 4 larva)"),
            // 6
            RoundDefinition.of("w12 veteran (2 taunting hiveGuard broodNurse 2 hiveGuard 2 e column 8 drone)"),
            // 7
            RoundDefinition.of("w12 veteran (line 4 hornet 2 e column 10 drone 2 e line 4 hornet e swarm 12 mite)"),
            // 8
            RoundDefinition.of("w12 veteran (6 larva e 3 hiveGuard broodNurse e 6 larva e swarm 12 mite e 4 hornet)"),
            // 9 - gate: swarms round an Elite Brood Nurse
            RoundDefinition.of("veteran (swarm 12 mite e column 10 drone e swarm 12 mite e elite broodNurse column 10 drone)"),
            // 10
            RoundDefinition.of("w12 veteran (2 elite hiveGuard 2 broodNurse e column 10 drone e 6 hornet e swarm 12 mite e elite column 6 drone)"),
            // 11
            RoundDefinition.of("veteran (drip 8 larva e elite broodNurse elite column 6 drone e column 8 drone e drip 6 larva e 4 elite larva e elite line 3 hornet)"),
            // 12 - gate: Elite Hive Guards and Elite drones
            RoundDefinition.of("w12 veteran (column 12 drone e 3 elite hiveGuard elite broodNurse e elite column 6 drone e 6 hornet e elite line 3 hornet)").withClearBonus(10),
            // 13
            RoundDefinition.of("w12 veteran (line 4 hornet e elite line 4 hornet e 2 elite hornet e swarm 12 mite e line 4 hornet e elite line 4 hornet)"),
            // 14
            RoundDefinition.of("w12 elite (column 3 hiveGuard 2 broodNurse e column 12 drone e drip 8 larva e line 4 hornet)"),
            // 15 - a Champion Brood Nurse, commanding, heals and wards its escort
            RoundDefinition.of("w12 elite (column 12 drone e champion commanding broodNurse 2 hiveGuard e 8 hornet e drip 8 larva e swarm 12 mite)"),
            // 16 - gate and boss: the Warden, in five phases, with the Nurses she calls herself; the round stands far
            //     under the level's line and the players in code lose it: flagged, not fixed, played by hand; its numbers
            //     are estimates (TODO.md)
            RoundDefinition.of("elite (warden 8 e column 10 drone 6 e column 10 drone 8 e column 8 drone 6 e column 8 drone)"));

    static final LevelDefinition DEFINITION = LevelDefinition
            .of(LEVEL_NAME, 20, 13, List.of(COIL_PATH), ROUNDS)
            .withDescription(LEVEL_DESCRIPTION)
            .withStartingCredits(STARTING_CREDITS)
            .withStartingLives(STARTING_LIVES)
            .withGround(BoardGround.of(0x33251A, GroundMotif.COMB, 0x3F2E1F)
                    .withLight(BoardLight.of(0xFFE0A0, 0x1E1430, 0x8A7450)).withHaze(0.3f)
                    .withSign(GroundSign.HUSKS, "warden"))
            // The drone first, so the Warden's reinforcements name a registered id.
            .withCustomRankedEnemies(List.of(DRONE, HIVE_GUARD, NURSE, WARDEN_NURSE, HORNET, COCOON, LARVA, WardenEnemy.warden()));

    private AmberHiveLevel() {
    }

    private static EnemyDefinition warding(EnemyDefinition nurse, float points) {
        return nurse.withAdditionalAbilities(List.of(IdentifiedAbility.named("ward", new Ability(AbilityTerm.WARD,
                new PeriodicTrigger(100), new ApplyEffectAction(new ShieldTemplate(points, 60), new RadiusTarget(2.5f))).withCast(CastTime.walking(15)))));
    }
}
