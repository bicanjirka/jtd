package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.Cleanse;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.WitherTemplate;
import td.util.TickRate;

import java.util.List;

/**
 * The Salamander ({@code salamander}): immune to burn, so a Scorcher-only defence does nothing; Soulfire still burns
 * it. It regrows what it loses, faster with rank, but it is cold-blooded: a freeze stops the regrowth while it holds and
 * a moment after. From Veteran its hide hardens against whichever damage type the level has dealt most and it shakes
 * off what holds it back sooner, and from Elite it sheds its wounds once badly hurt; a Champion also molts once, badly
 * hurt, and leaves every debuff and hex in the old skin. Its boss is the Regrowth, at half a Champion's
 * pace: the more it is hurt the faster it regrows, and the tails it drops as it is worn down heal it until they are
 * killed.
 */
final class SalamanderEnemy {

    private static final float TORPOR_SECONDS = 2f;

    private SalamanderEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("salamander", "Salamander", 94, 3, 1.28f, BodyArchetype.SALAMANDER)
                                .withDescription("A fire-proof walker that slowly regrows what it loses.")
                                .withIdentifiedTraits(List.of(
                                        IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.BURN)),
                                        regrowth(3f)))
                                .withAbilities(List.of(torpor())),
                        RankGrowth.stepped(164, 501, 1259, 5163).paying(5, 8, 15, 32))
                .thenAt(Rank.VETERAN, e -> e
                        .withTenacity(10f)
                        .withSpirit(10f)
                        .withAdditionalTraits(List.of(regrowth(5f), hide(45f))))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(15f, 25f, 0f, 0f, 15f, 25f, 15f, 30f)
                        .withAdditionalTraits(List.of(regrowth(7f), hide(85f)))
                        .withAdditionalAbilities(List.of(shed(11f))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(35f, 35f, 5f, 5f, 25f, 60f, 25f, 30f)
                        .withAdditionalTraits(List.of(regrowth(15f), hide(95f)))
                        .withAdditionalAbilities(List.of(shed(17f), molt())))
                .thenBoss(285, e -> e
                        .withDisplayName("Salamander, the Regrowth")
                        .withDescription("Kill the tails it sheds: each of them feeds it.")
                        .withArchetype(BodyArchetype.REGROWTH)
                        .withHealthAndPrice(18_000, 95)
                        .withBaseSpeed(0.64f)
                        .withoutTrait("regrowth")
                        .withAdditionalTraits(List.of(IdentifiedTrait.anonymous(HurtRegenerationTrait.ofHealth(0.001f))))
                        .withoutAbility("shed")
                        .withoutAbility("molt")
                        // The fall last, so that a tail dropped on the tick the body dies falls with the rest.
                        .withAdditionalAbilities(List.of(dropTail(1, 1.5f), dropTail(2, 1.9f), dropTail(3, 2.3f),
                                IdentifiedAbility.anonymous(new Ability(AbilityTerm.ONE_FLESH, new OnDeathTrigger(),
                                        new FellCalledAction()))))
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenAtHealth(0.75f, BoardMood.dark(Darkness.DIM))
                                .thenAtHealth(0.5f, BoardMood.dark(Darkness.DARK))
                                .thenAtHealth(0.25f, BoardMood.dark(Darkness.BLACK))))
                .build());
        catalog.register(RankedEnemy.bossBody(EnemyDefinition
                .of("regrowthTail", "Regrowth's Tail", 360, 0, 0.16f, BodyArchetype.REGROWTH_TAIL)
                .withDescription("What the Regrowth shed still feeds it, until it is killed.")
                .withTraits(List.of(new ImmunityTrait(EffectKind.BURN)))
                .withAbilities(List.of(new Ability(AbilityTerm.LIFELINE, new PeriodicTrigger(20),
                        new ApplyEffectAction(HealTemplate.ofHealth(0.14f, 21), new CallerTarget()))))
                .withLivesOnLeak(0)));
    }

    /** A tail thrown {@code cells} behind it as phase {@code phase} begins: each apart, should one blow drop two. */
    private static IdentifiedAbility dropTail(int phase, float cells) {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.SHED_TAIL, new PhaseBeganTrigger(phase),
                new SpawnEnemiesAction("regrowthTail", AbilitySpawnShape.normal().unpaid().withCastersHealth(0.06f), false)
                        .behind(cells)));
    }

    /** A hide that hardens against whichever damage type the level has dealt most. */
    private static IdentifiedTrait hide(float fullArmor) {
        return IdentifiedTrait.named("hide", AdaptiveResist.againstDominant(fullArmor));
    }

    private static IdentifiedTrait regrowth(float pointsPerSecond) {
        return IdentifiedTrait.named("regrowth", new RegenerationTrait(pointsPerSecond));
    }

    /** Cold-blooded: each freeze that lands withers it, so it stops regrowing while held and a moment after. */
    private static Ability torpor() {
        return new Ability(AbilityTerm.TORPOR, new OnFreezeTrigger(),
                new ApplyEffectAction(new WitherTemplate(Math.round(TORPOR_SECONDS * TickRate.TICKS_PER_SECOND)),
                        new SelfTarget())).withCooldown(Math.round(TORPOR_SECONDS * TickRate.TICKS_PER_SECOND));
    }

    /** Once badly hurt, once: the old skin comes off with every debuff and hex on it. */
    private static IdentifiedAbility molt() {
        return IdentifiedAbility.named("molt", new Ability(AbilityTerm.MOLT, new HealthThresholdTrigger(0.4f),
                new CleanseAction(new SelfTarget(), Cleanse.everyDebuff())).withCast(CastTime.walking(10)));
    }

    private static IdentifiedAbility shed(float perTick) {
        return IdentifiedAbility.named("shed", new Ability(AbilityTerm.SHED_SKIN, new HealthThresholdTrigger(0.3f),
                new ApplyEffectAction(new HealTemplate(perTick, 60), new SelfTarget())).withCast(CastTime.walking(10)));
    }
}
