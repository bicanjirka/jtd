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
 * pace.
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
                        .withArchetype(BodyArchetype.REGROWTH)
                        .withHealthAndPrice(6000, 95)
                        .withBaseSpeed(0.64f)
                        .withoutTrait("regrowth")
                        .withoutAbility("shed")
                        .withoutAbility("molt")
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenAtHealth(0.75f, BoardMood.dark(Darkness.DIM))
                                .thenAtHealth(0.5f, BoardMood.dark(Darkness.DARK))
                                .thenAtHealth(0.25f, BoardMood.dark(Darkness.BLACK))))
                .build());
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
