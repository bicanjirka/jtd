package td.level;

import td.board.BoardGround;
import td.board.BoardLight;
import td.board.GroundMotif;
import td.board.GroundSign;
import td.effect.InvisibleTemplate;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EffectTarget;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.HealthThresholdTrigger;
import td.enemy.IdentifiedAbility;
import td.enemy.LeaveZoneAction;
import td.enemy.MomentTrigger;
import td.enemy.OnFirstDamageTakenTrigger;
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
import td.spell.LevelSpell;
import td.spell.LevelSpellSet;
import td.wave.PathDefinition;
import td.zone.Zone;

import java.util.List;

/**
 * The Rift: every lane touches a tear in the middle of the board. Two lanes pour out of it - one spiralling the long
 * way to the edge, one short and quick - and from the middle of the game a third walks back into it. Its enemies
 * each punish one habit: aimed shots, a slow first hit, single targets, and once, one enemy that will not die.
 */
final class RiftLevel {

    /** What its wave file is called. */
    static final String WAVES = "rift";
    private static final String LEVEL_NAME = "The Rift";
    private static final String LEVEL_DESCRIPTION = "Something has torn the board open. Nothing comes from where you "
            + "expect it to.";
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

    private static final List<RankedEnemy> ENEMIES = List.of(ECHO, MIRAGE, HERALD, ECLIPSE, MonolithEnemy.monolith());

    private RiftLevel() {
    }

    /** The level with the waves its file holds. */
    static LevelDefinition of(LevelWaves written) {
        return LevelDefinition.of(LEVEL_NAME, 17, 15, List.of(SPIRAL_PATH, DASH_PATH, RETURN_PATH), written.rounds())
                .withDescription(LEVEL_DESCRIPTION)
                .withStartingCredits(written.startingCredits())
                .withStartingLives(STARTING_LIVES)
                .withGround(BoardGround.of(0x22172E, GroundMotif.FISSURES, 0x2D1C3F)
                        .withLight(BoardLight.of(0xE0C8FF, 0x0C0818, 0x5A4878)).withHaze(0.18f)
                        .withSign(GroundSign.SEAM, "monolith"))
                .withCustomRankedEnemies(ENEMIES)
                .withSpells(LevelSpellSet.basic(LevelSpell.MORALE).withAdvanced(LevelSpell.BREACH, 8));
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
