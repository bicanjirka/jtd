package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.damage.DamageType;
import td.effect.Cleanse;
import td.effect.EffectKind;
import td.effect.InvisibleTemplate;
import td.effect.ShieldTemplate;

import java.util.List;

/**
 * The Ghost ({@code ghost}): half there, so physical hits pass partly through, and afloat, so the ground can't touch
 * it; vanishes from towers the first time it is hit, for longer from Veteran. From Elite it is hard to hit, nothing freezes it, it thins further against
 * physical hits the more of them the level deals, it shrouds its allies, and once nearly gone it thickens into a shield
 * that holds until broken; as a Champion it fades out on its own now and then, and wails as it comes back into sight,
 * blinding the towers round it for a moment. Its boss is the Haunting, at half a Champion's pace.
 */
final class GhostEnemy {

    /** How often an Elite Ghost shrouds its allies, and how long each shroud lasts. */
    static final int SHROUD_TICKS = 60;

    private GhostEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("ghost", "Ghost", 120, 3, 1.28f, BodyArchetype.GHOST)
                                // A sheet that floats rather than walks.
                                .withDescription("Half there: hard to hit and hard to see, but area damage finds it.")
                                .withArmor(20f)
                                .withTraits(List.of(GroundTrait.airborne()))
                                .withIdentifiedAbilities(List.of(fade(200))),
                        RankGrowth.stepped(209, 653, 1500, 4440).paying(5, 8, 11, 17))
                .thenAt(Rank.VETERAN, e -> e
                        .withAdditionalAbilities(List.of(fade(300))))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(30f, 10f, 0f, 0f, 15f, 0f, 20f, 15f)
                        .withAdditionalTraits(List.of(thinning(), unfreezable()))
                        .withAdditionalAbilities(List.of(shroud(), ectoplasm(350f))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(70f, 35f, 0f, 0f, 20f, 60f, 40f, 40f)
                        .withAdditionalAbilities(List.of(ectoplasm(900f), phase(), wail())))
                .thenBoss(270, e -> e
                        .withDisplayName("Ghost, the Haunting")
                        .withDescription("Hurt it on every stretch it haunts: one it crosses unhurt heals it and breeds ghosts.")
                        .withArchetype(BodyArchetype.HAUNTING)
                        .withHealthAndPrice(11_000, 90)
                        .withBaseSpeed(0.64f)
                        .withoutTrait("thinning")
                        .withoutAbility("fade")
                        .withoutAbility("phase")
                        .withoutAbility("wail")
                        .withoutAbility("shroud")
                        .withoutAbility("ectoplasm")
                        // A stretch heals its share of the whole, and no more.
                        .withSpirit(0f)
                        .withWay(Way.haunting(4f, 30))
                        .withAdditionalTraits(List.of(IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.SILENCED))))
                        .withAdditionalAbilities(List.of(mist(), rising(), veiled(), seen(), wailFromPhase(1)))
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenAtHealth(0.666f, BoardMood.dark(Darkness.DIM))
                                .thenAtHealth(0.333f, BoardMood.dark(Darkness.DARK))
                                .thenOnceCalledGone(BoardMood.dark(Darkness.BLACK))))
                .build());
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("shade", "Shade", 120, 1, 1.28f, BodyArchetype.SHADE)
                                .withDescription("What rose out of the mist. Let through, it heals the Haunting.")
                                .withArmor(20f)
                                .withTraits(List.of(GroundTrait.airborne()))
                                .withLivesOnLeak(0),
                        RankGrowth.stepped(209, 653, 1500, 4440).paying(1, 1, 1, 1))
                .build());
    }

    private static IdentifiedTrait unfreezable() {
        return IdentifiedTrait.named("unfreezable", new ImmunityTrait(EffectKind.FREEZE));
    }

    /** Always a little armor against physical hits, far more where the level leans on them. */
    private static IdentifiedTrait thinning() {
        return IdentifiedTrait.named("thinning", AdaptiveResist.against(DamageType.PHYSICAL, 10, 60));
    }

    /** The shield it gathers once nearly gone, so the last of it has to be broken twice. */
    private static IdentifiedAbility ectoplasm(float points) {
        return IdentifiedAbility.named("ectoplasm", new Ability(AbilityTerm.ECTOPLASM, new HealthThresholdTrigger(0.15f),
                new ApplyEffectAction(ShieldTemplate.untilBroken(points), new SelfTarget())).withCast(CastTime.walking(10)));
    }

    private static IdentifiedAbility phase() {
        return IdentifiedAbility.named("phase", new Ability(AbilityTerm.PHASE, new PeriodicTrigger(200),
                new ApplyEffectAction(new InvisibleTemplate(60), new SelfTarget())).withCast(CastTime.walking(10)));
    }

    /** A moment's blinding of the towers round it, each time it comes back into sight. */
    private static IdentifiedAbility wail() {
        return IdentifiedAbility.named("wail", new Ability(AbilityTerm.WAIL, new EffectEndedTrigger(EffectKind.INVISIBLE),
                LeaveZoneAction.blindingField(2f, 40, 0.75f)).withCooldown(40));
    }

    private static IdentifiedAbility mist() {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.MIST, CrossingTrigger.leaves(), new MistAction(0.02f)));
    }

    private static IdentifiedAbility rising() {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.HAUNTING, new PhaseBeganTrigger(2),
                HauntAction.of("shade", Rank.SOLDIER, 48).withEach(0.01f, 0.02f)));
    }

    private static IdentifiedAbility veiled() {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.VEIL, CrossingTrigger.comesBack(),
                new ApplyEffectAction(InvisibleTemplate.untilLifted(), new SelfTarget())));
    }

    private static IdentifiedAbility seen() {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.VEIL, CrossingTrigger.halfWay(),
                new CleanseAction(new SelfTarget(), Cleanse.invisibility())));
    }

    private static IdentifiedAbility wailFromPhase(int first) {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.WAIL, CrossingTrigger.comesBack().fromPhase(first),
                LeaveZoneAction.blindingField(2f, 40, 0.75f)));
    }

    private static IdentifiedAbility shroud() {
        return IdentifiedAbility.named("shroud", new Ability(AbilityTerm.SHROUD,
                // A tick longer than the interval, so an ally that stays in radius never flickers
                // visible, while a reveal holds until the next cast.
                new PeriodicTrigger(SHROUD_TICKS),
                new ApplyEffectAction(new InvisibleTemplate(SHROUD_TICKS + 1), new RadiusTarget(3.125f))).withCast(CastTime.walking(10)));
    }

    /** Its vanishing act; a hit that also freezes suppresses the cast outright, since a frozen mob cannot cast. */
    private static IdentifiedAbility fade(int durationTicks) {
        return IdentifiedAbility.named("fade", new Ability(AbilityTerm.FADE, new OnFirstDamageTakenTrigger(),
                new ApplyEffectAction(new InvisibleTemplate(durationTicks), new SelfTarget())));
    }
}
