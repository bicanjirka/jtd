package td.level;

import td.board.BoardGround;
import td.board.BoardLight;
import td.board.BoardMood;
import td.board.Darkness;
import td.board.GroundMotif;
import td.board.GroundSign;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.InvisibleTemplate;
import td.effect.ShieldTemplate;
import td.effect.UnyieldingTemplate;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.AdaptiveResist;
import td.enemy.ApplyEffectAction;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EffectTarget;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.HealthThresholdTrigger;
import td.enemy.IdentifiedAbility;
import td.enemy.ImmunityTrait;
import td.enemy.LeaveZoneAction;
import td.enemy.MomentTrigger;
import td.enemy.OnFirstDamageTakenTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.Phases;
import td.enemy.RadiusTarget;
import td.enemy.Rank;
import td.enemy.RankGrowth;
import td.enemy.RankedEnemy;
import td.enemy.RegenerationTrait;
import td.enemy.SelfTarget;
import td.enemy.SpawnEnemiesAction;
import td.enemy.TimeSinceLastHitTrigger;
import td.path.PathColor;
import td.path.Point;
import td.path.smoothing.CornerSmoothing;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;
import td.zone.Zone;

import java.util.List;

/**
 * The Rift: every lane touches a tear in the middle of the board. Two lanes pour out of it - one spiralling the long
 * way to the edge, one short and quick - and from the middle of the game a third walks back into it. Its enemies
 * each punish one habit: aimed shots, a slow first hit, single targets, and once, one enemy that will not die.
 */
final class RiftLevel {

    private static final String LEVEL_NAME = "The Rift";
    private static final String LEVEL_DESCRIPTION = "Something has torn the board open. Nothing comes from where you "
            + "expect it to.";
    private static final int STARTING_CREDITS = 155;
    private static final int STARTING_LIVES = 3;

    /** What a Mirage leaves where a shot missed it: no bounty, and stronger behind a stronger Mirage. */
    private static final RankedEnemy ECHO = RankedEnemy
            .startingAt(EnemyDefinition.of("mirrorImage", "Mirror Image", 50, 1, 1.6f, BodyArchetype.MIRROR_IMAGE)
                            .withDescription("What was left where a shot missed a Mirage."),
                    RankGrowth.stepped(100, 175, 300, 750).paying(1, 1, 1, 1))
            .build();

    /** A Skirmisher that turns every dodge into one more enemy, so aimed shots feed it and area damage starves it. */
    private static final RankedEnemy MIRAGE = EnemyCatalog.builtIn().ranked("skirmisher").cappedAt(Rank.CHAMPION).cloneAs("mirage",
            dodger -> dodger
                    .withDisplayName("Mirage")
                    .withArchetype(BodyArchetype.MIRAGE)
                    .withDescription("Nimble, and never quite where the shot went.")
                    .withAdditionalAbilities(List.of(IdentifiedAbility.named("mirror", new Ability(AbilityTerm.MIRROR_IMAGE,
                            MomentTrigger.dodges(), new SpawnEnemiesAction("mirrorImage",
                                    new AbilitySpawnShape(1, 0.8f, 1f, 0f, 0.0), false)).withCooldown(20)))));

    /** A Courier whose first wound lays haste ground under everything behind it, so the first hit had better kill. */
    private static final RankedEnemy HERALD = EnemyCatalog.builtIn().ranked("courier").cloneAs("herald",
            courier -> courier
                    .withDisplayName("Herald")
                    .withArchetype(BodyArchetype.HERALD)
                    .withDescription("Runs ahead of the others, and raises the alarm the moment it is hurt.")
                    .withAdditionalAbilities(List.of(IdentifiedAbility.named("alarm", new Ability(AbilityTerm.HASTE_FIELD,
                            new OnFirstDamageTakenTrigger(), LeaveZoneAction.hasteGround(1.2f, Zone.UNTIL_WAVE_END))))));

    /**
     * Hides the allies around it from aimed shots every few seconds, but never itself; as a Champion, once badly hurt,
     * it hides itself as well.
     */
    private static final RankedEnemy ECLIPSE = RankedEnemy
            .startingAt(EnemyDefinition.of("eclipse", "Eclipse", 140, 2, 1.1f, BodyArchetype.ECLIPSE)
                    .withDescription("A shard of the dark inside the rift. Its company keeps vanishing.")
                    .withMagicResist(20f)
                    .withIdentifiedAbilities(List.of(eclipse(30))),
                    RankGrowth.stepped(173, 600, 1192, 3137).paying(4, 5, 12, 24))
            .thenAt(Rank.SOLDIER, e -> e.withAdditionalAbilities(List.of(eclipse(40))))
            .thenAt(Rank.VETERAN, e -> e
                    .withStats(10f, 25f, 0f, 2f, 10f, 15f, 10f, 15f)
                    .withAdditionalAbilities(List.of(eclipse(50))))
            .thenAt(Rank.ELITE, e -> e
                    .withStats(20f, 45f, 0f, 4f, 20f, 25f, 25f, 30f)
                    .withAdditionalAbilities(List.of(eclipse(60))))
            .thenAt(Rank.CHAMPION, e -> e
                    .withStats(30f, 60f, 0f, 6f, 25f, 60f, 40f, 40f)
                    .withAdditionalAbilities(List.of(eclipse(80, 4.6875f),
                            totality(new RadiusTarget(6.25f)), totality(new SelfTarget()))))
            .build();

    /** Where the Monolith hardens, and its fight turns. */
    private static final float FIRST_SKIN = 0.66f;
    private static final float SECOND_SKIN = 0.33f;

    /**
     * The lone walker: slow, crit-proof, hardening against whatever hurts it most, mending whenever it is left alone
     * and hardening twice more on the way down. Letting it through ends the level.
     */
    private static final RankedEnemy MONOLITH = RankedEnemy.unique(
            EnemyDefinition.of("monolith", "The Monolith", 6000, 80, 0.22f, BodyArchetype.MONOLITH)
                    .withDescription("Hurt it with both kinds of damage, and never let up: left alone, it heals.")
                    .withStats(50f, 50f, 8f, 8f, 0f, 100f, 100f, 50f)
                    .withPhases(Phases.startingIn(BoardMood.calm())
                            .thenAtHealth(FIRST_SKIN, BoardMood.dark(Darkness.DARK).withGroundOpened())
                            .thenAtHealth(SECOND_SKIN, BoardMood.dark(Darkness.BLACK).withGroundOpened()))
                    .withTraits(List.of(
                            AdaptiveResist.againstDominant(100f),
                            new RegenerationTrait(10f),
                            new ImmunityTrait(EffectKind.FREEZE),
                            new ImmunityTrait(EffectKind.CHILL),
                            new ImmunityTrait(EffectKind.DAZED)))
                    .withAbilities(List.of(
                            new Ability(AbilityTerm.RECOVER, new TimeSinceLastHitTrigger(40),
                                    new ApplyEffectAction(new HealTemplate(8f, 40), new SelfTarget())).withCast(CastTime.walking(10)),
                            new Ability(AbilityTerm.STONE_SKIN, new HealthThresholdTrigger(FIRST_SKIN),
                                    new ApplyEffectAction(ShieldTemplate.untilBroken(1200f), new SelfTarget())).withCast(CastTime.walking(10)),
                            new Ability(AbilityTerm.STONE_SKIN, new HealthThresholdTrigger(SECOND_SKIN),
                                    new ApplyEffectAction(ShieldTemplate.untilBroken(1800f), new SelfTarget())).withCast(CastTime.walking(10)),
                            new Ability(AbilityTerm.LAST_STAND, new HealthThresholdTrigger(0.08f),
                                    new ApplyEffectAction(UnyieldingTemplate.untilDeath(), new SelfTarget())).withCast(CastTime.walking(10)))),
            240);

    private static final CornerSmoothing SMOOTHING = CornerSmoothing.arc(0.3, 10);

    /** Out of the rift the long way: a spiral that passes every ring of the board before it leaves. */
    private static final PathColor VIOLET_COLOR = PathColor.of(160, 90, 230);
    private static final PathDefinition SPIRAL_PATH = PathDefinition.smoothed(
                    List.of(
                            new Point(8, 7), new Point(11, 7), new Point(11, 4), new Point(5, 4), new Point(5, 10),
                            new Point(14, 10), new Point(14, 1), new Point(2, 1), new Point(2, 13), new Point(17, 13)), SMOOTHING)
            .withColor(VIOLET_COLOR);

    /** Out of the rift the short way, and quickly. */
    private static final PathColor CYAN_COLOR = PathColor.of(60, 210, 220);
    private static final PathDefinition DASH_PATH = PathDefinition.smoothed(
                    List.of(new Point(8, 7), new Point(-1, 7)), SMOOTHING)
            .withColor(CYAN_COLOR)
            .withSpeed(1.1f);

    /** Into the rift: quiet at first, then everything it sends is walking home. */
    private static final PathColor GOLD_COLOR = PathColor.of(235, 190, 60);
    private static final PathDefinition RETURN_PATH = PathDefinition.smoothed(
                    List.of(new Point(8, -1), new Point(8, 7)), SMOOTHING)
            .withColor(GOLD_COLOR)
            .withSpeed(0.85f);

    /** One wave script per lane, in path order: spiral, dash, return. Each round is headed by its number. */
    private static final List<RoundDefinition> ROUNDS = List.of(
            // 1 - opening: the starting credits are to be sized to it; the level is not yet retuned on the team
            //     yardstick (TODO.md); the return lane is silent until round 5
            RoundDefinition.of(
                    "6 walker e 2 knight e 4 walker",
                    "3 runner",
                    "e"),
            // 2
            RoundDefinition.of(
                    "4 walker eclipse 4 walker e 2 knight",
                    "herald e 3 runner",
                    "e"),
            // 3
            RoundDefinition.of(
                    "column 4 knight e 2 golem e 6 walker",
                    "swarm 8 mite e 2 herald e 2 runner",
                    "e"),
            // 4
            RoundDefinition.of(
                    "mirage e relay 4 walker e mirage e 3 knight",
                    "2 herald e 5 runner e courier",
                    "e"),
            // 5 - gate: the return lane opens
            RoundDefinition.of(
                    "soldier (eclipse column 6 walker e golem e 2 yeti)",
                    "soldier (drip 3 herald e 3 runner)",
                    "drip 6 walker e 2 knight"),
            // 6
            RoundDefinition.of(
                    "soldier (warding armored1 knight column 4 knight e eclipse ghost e 4 walker)",
                    "soldier (mirage e swarm 12 mite)",
                    "soldier (eclipse 3 knight e 2 templar)"),
            // 7
            RoundDefinition.of(
                    "soldier (2 mirage e magma e eclipse column 6 walker e juggernaut)",
                    "soldier (drip 4 herald e 3 runner e mirage)",
                    "soldier (2 yeti e golem)").withClearBonus(10),
            // 8 - boss: the Monolith walks the return lane alone, back into the tear, while the other lanes send
            //     nothing; letting it through ends the level. Its health stays: the fight is the strategy's to win
            RoundDefinition.of(
                    "e",
                    "e",
                    "boss (monolith)"),
            // 9 - gate: jamming Ghosts behind a Juggernaut
            RoundDefinition.of(
                    "veteran (eclipse 2 ghost e juggernaut warding armored1 knight e golem e jamming ghost)",
                    "veteran (swarm 12 mite e drip 2 herald)",
                    "soldier (2 salamander e magma)").withClearBonus(60),
            // 10
            RoundDefinition.of(
                    "veteran (line 3 agile1 mirage e eclipse column 4 knight e magma e relay)",
                    "veteran (mirage e eclipse 3 runner)",
                    "soldier (juggernaut warding armored1 knight e mender 2 knight)"),
            // 11
            RoundDefinition.of(
                    "soldier (eclipse column 4 ghost e 2 juggernaut warding armored1 knight e veteran exalted golem e column 10 walker)",
                    "soldier (drip 5 herald e veteran runner e swarm 12 mite)",
                    "veteran (eclipse 2 ghost e 2 regenerating2 yeti)").withClearBonus(95),
            // 12 - gate: all three lanes at once
            RoundDefinition.of(
                    "veteran (eclipse column 4 knight e warding armored1 knight e 2 mirage e jamming ghost e column 8 walker)",
                    "veteran (2 herald e elite runner e mirage)",
                    "veteran (eclipse column 4 knight e templar)"));

    static final LevelDefinition DEFINITION = LevelDefinition
            .of(LEVEL_NAME, 17, 15, List.of(SPIRAL_PATH, DASH_PATH, RETURN_PATH), ROUNDS)
            .withDescription(LEVEL_DESCRIPTION)
            .withStartingCredits(STARTING_CREDITS)
            .withStartingLives(STARTING_LIVES)
            .withGround(BoardGround.of(0x22182E, GroundMotif.FISSURES, 0x332246)
                    .withLight(BoardLight.of(0xE0C8FF, 0x0C0818, 0x5A4878)).withHaze(0.25f)
                    .withSign(GroundSign.SEAM))
            .withCustomRankedEnemies(List.of(ECHO, MIRAGE, HERALD, ECLIPSE, MONOLITH));

    private RiftLevel() {
    }

    /** Every few seconds, the allies around it vanish from aimed shots for {@code ticks}. */
    private static IdentifiedAbility eclipse(int ticks) {
        return eclipse(ticks, 3.4375f);
    }

    /** Once badly hurt, hides {@code whom} from aimed shots for a few seconds. */
    private static IdentifiedAbility totality(EffectTarget whom) {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.TOTALITY, new HealthThresholdTrigger(0.25f),
                new ApplyEffectAction(new InvisibleTemplate(80), whom)));
    }

    private static IdentifiedAbility eclipse(int ticks, float radiusCells) {
        return IdentifiedAbility.named("eclipse", new Ability(AbilityTerm.SHROUD, new PeriodicTrigger(100),
                new ApplyEffectAction(new InvisibleTemplate(ticks), new RadiusTarget(radiusCells))).withCast(CastTime.walking(15)));
    }
}
