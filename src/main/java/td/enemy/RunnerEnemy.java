package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.HealTemplate;
import td.effect.SprintTemplate;
import td.stat.EnemyStat;
import td.zone.Zone;

import java.util.List;

/**
 * The Runner ({@code runner}): faster the more it is hurt, more so with rank. From Veteran it is nimbler and throws
 * down ground once badly hurt, sooner from Elite, that speeds up the enemies who cross it and keeps slows off them
 * until the wave is over; from Elite it bolts once badly hurt and dodges more the more it is hurt. As a Champion it is
 * sure-footed, heals itself when left alone, no longer takes crits, and once badly hurt leaves a trail of haste ground
 * behind it in place of one patch. Its boss is the Last Lap, at a Champion's pace: it runs its lane three times over, and
 * only the last can leak; where nothing held it on one lap it runs faster on the next, and on each after the first it
 * chases its own shadow.
 */
final class RunnerEnemy {

    private static final ShadowRule SHADOW = new ShadowRule(8f, 0.125f);

    private RunnerEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("runner", "Runner", 90, 2, 1.28f, BodyArchetype.TRIANGLE)
                                .withDescription("Driven: the more it is hurt, the faster it runs.")
                                .withAgility(5f)
                                .withIdentifiedTraits(List.of(hurtSpeed(1.4f))),
                        RankGrowth.stepped(150, 245, 760, 3634).paying(4, 6, 12, 20))
                .thenAt(Rank.VETERAN, e -> e
                        .withAgility(30f)
                        .withTenacity(5f)
                        .withAdditionalTraits(List.of(hurtSpeed(1.6f)))
                        .withAdditionalAbilities(List.of(hasteGround(0.25f, 1f))))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(10f, 10f, 0f, 0f, 20f, 10f, 0f, 10f)
                        .withAdditionalTraits(List.of(hurtSpeed(2f), IdentifiedTrait.named("skittish", new HurtAgilityTrait(30f))))
                        .withAdditionalAbilities(List.of(hasteGround(0.75f, 1f),
                                IdentifiedAbility.named("secondWind", new Ability(AbilityTerm.SECOND_WIND,
                                        new HealthThresholdTrigger(0.5f),
                                        new ApplyEffectAction(new SprintTemplate(40), new SelfTarget())).withCast(CastTime.walking(10))))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(15f, 15f, 0f, 0f, 50f, 60f, 100f, 20f)
                        .withAdditionalTraits(List.of(hurtSpeed(2.5f), IdentifiedTrait.anonymous(GroundTrait.sureFooted())))
                        .withoutAbility("haste")
                        .withAdditionalAbilities(List.of(trailblazer(),
                                IdentifiedAbility.named("recover", new Ability(AbilityTerm.RECOVER, new TimeSinceLastHitTrigger(200),
                                        new ApplyEffectAction(new HealTemplate(3f, 200), new SelfTarget())).withCast(CastTime.walking(10))))))
                .thenBoss(270, e -> e
                        .withDisplayName("Runner, the Last Lap")
                        .withDescription("Three laps: slow it all along, as it runs faster where it ran free on the last and heals by catching its shadow.")
                        .withArchetype(BodyArchetype.LAST_LAP)
                        .withHealthAndPrice(28_000, 90)
                        .withoutTrait("hurtSpeed")
                        .withoutTrait("skittish")
                        .withoutAbility("secondWind")
                        .withoutAbility("trailblazer")
                        .withoutAbility("recover")
                        .withMoreTraits(List.of(
                                HurtMarksTrait.percent(TraitTerm.ADRENALINE, EnemyStat.MOVE_SPEED, 0.1f),
                                new TrailTrait(0.5f, 3f)))
                        .withMoreAbilities(List.of(new Ability(AbilityTerm.OWN_SHADOW,
                                SHADOW.caught(), new MechanicAction(SHADOW))))
                        .withMechanics(List.of(SHADOW, new RunTrailRule(), new WoundRule()))
                        .withWay(Way.laps(3, 10))
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenAtPiece(1, BoardMood.dark(Darkness.DIM))
                                .thenAtPiece(2, BoardMood.dark(Darkness.BLACK))))
                .build());
    }

    /**
     * Haste ground laid behind it as it runs once badly hurt, kept until the wave is over. Each disc lands about a
     * disc's width on at the speed it runs then, so the trail reads as one strip without piling up zones.
     */
    private static IdentifiedAbility trailblazer() {
        return IdentifiedAbility.named("trailblazer", new Ability(AbilityTerm.TRAILBLAZER, PeriodicTrigger.whileBelow(10, 0.5f),
                LeaveZoneAction.hasteGround(0.75f, Zone.UNTIL_WAVE_END)));
    }

    private static IdentifiedTrait hurtSpeed(float maxMultiplier) {
        return IdentifiedTrait.named("hurtSpeed", new HurtSpeedTrait(maxMultiplier));
    }

    /** Ground left where it is hurt to the given share of its health, kept until the wave is over. */
    private static IdentifiedAbility hasteGround(float hurtFraction, float radiusCells) {
        return IdentifiedAbility.named("haste", new Ability(AbilityTerm.HASTE_FIELD,
                new HealthThresholdTrigger(hurtFraction),
                LeaveZoneAction.hasteGround(radiusCells, Zone.UNTIL_WAVE_END)).withCast(CastTime.walking(10)));
    }
}
