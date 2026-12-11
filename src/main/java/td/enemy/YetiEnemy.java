package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.stat.DisruptionAura;

import java.util.List;

/**
 * The Yeti ({@code yeti}): immune to freeze and chill, so an Aerie-only defence fails; Dazed still stops
 * it. Its fur turns blows far better than magic, more with rank; from Soldier it takes heals well; from Veteran the fur
 * blunts a little of every hit, it shakes off what slows it sooner, crits glance off it more and it hunkers down and
 * heals once badly hurt. A Champion shakes off what holds it far sooner, and its cold breath jams the towers near it
 * while it passes. Its boss is the Long Winter, at half a Champion's pace: it never hunkers down, its breath freezes the
 * towers that hurt it most, and a Whiteout as its last phase begins freezes every tower near it.
 */
final class YetiEnemy {

    private static final FreezeAttackersRule BREATH = new FreezeAttackersRule(120);

    private YetiEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("yeti", "Yeti", 125, 3, 1.1f, BodyArchetype.YETI)
                        .withDescription("Thick fur against cold and blows alike.")
                        .withArmor(15f)
                        .withMagicResist(5f)
                        .withTraits(List.of(
                                new ImmunityTrait(EffectKind.FREEZE),
                                new ImmunityTrait(EffectKind.CHILL))),
                        RankGrowth.stepped(204, 636, 1250, 6034).paying(5, 9, 17, 38))
                .thenAt(Rank.SOLDIER, e -> e
                        .withArmor(25f)
                        .withMagicResist(10f)
                        .withSpirit(25f))
                .thenAt(Rank.VETERAN, e -> e
                        .withStats(40f, 20f, 2f, 2f, 0f, 10f, 20f, 35f)
                        .withAdditionalAbilities(List.of(hunker(2f))))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(65f, 20f, 2f, 2f, 0f, 20f, 25f, 60f)
                        .withAdditionalAbilities(List.of(hunker(8f))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(100f, 25f, 3f, 3f, 0f, 60f, 50f, 75f)
                        .withDisruption(new DisruptionAura(3.125f, 0.35f, 0.7f))
                        .withAdditionalAbilities(List.of(hunker(32f))))
                .thenBoss(300, e -> e
                        .withDisplayName("Yeti, the Long Winter")
                        .withDescription("It ices over the towers that hurt it most: have more than one.")
                        .withArchetype(BodyArchetype.LONG_WINTER)
                        .withHealthAndPrice(11_000, 100)
                        .withBaseSpeed(0.55f)
                        .withoutAbility("hunker")
                        .withMoreTraits(List.of(new ImmunityTrait(EffectKind.SILENCED)))
                        .withMechanics(List.of(BREATH))
                        .withMoreAbilities(List.of(
                                new Ability(AbilityTerm.FROZEN_BREATH, new PeriodicTrigger(160),
                                        new MechanicAction(BREATH)).withCast(CastTime.focused(20)).waitingOutHolds(),
                                new Ability(AbilityTerm.WHITEOUT, new PhaseBeganTrigger(3),
                                        new FreezeNearAction(4.5f, 100))))
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenAtHealth(0.75f, BoardMood.dark(Darkness.DIM))
                                .thenAtHealth(0.5f, BoardMood.dark(Darkness.DARK))
                                .thenAtHealth(0.25f, BoardMood.dark(Darkness.BLACK))))
                .build());
    }

    private static IdentifiedAbility hunker(float perTick) {
        return IdentifiedAbility.named("hunker", new Ability(AbilityTerm.HUNKER, new HealthThresholdTrigger(0.4f),
                new ApplyEffectAction(new HealTemplate(perTick, 60), new SelfTarget())).withCast(CastTime.focused(10)));
    }
}
