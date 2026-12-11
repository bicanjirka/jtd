package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.DazeTemplate;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.ShieldTemplate;

import java.util.List;
import java.util.stream.Stream;

/**
 * The Juggernaut ({@code juggernaut}): slow and massive, with plating that stops most physical hits; magic walks
 * through it, though from Elite it resists magic a little. Too heavy to freeze or chill for long, and too heavy to
 * dodge anything, so crits find it easily until Elite; from Veteran it blinds the towers around it as it dies until the
 * wave is over, wider from Elite; from Elite crits glance off, and as a Champion nothing dazes it and it wards itself
 * against magic twice on the way down, and while a ward holds nothing slows or stops it. Its boss is the Citadel, at
 * half a Champion's pace, which blinds no tower: each phase raises a Bulwark against all damage, and hits that break it
 * daze the Citadel while it heals.
 */
final class JuggernautEnemy {

    /** The chance a hit from a tower inside its blast misses. */
    private static final float BLINDING_MISS_CHANCE = 0.75f;

    private JuggernautEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("juggernaut", "Juggernaut", 286, 6, 0.64f, BodyArchetype.JUGGERNAUT)
                        .withDescription("A slow fortress whose plating swallows small hits.")
                        .withAgility(-25f)
                        .withPlating(25f)
                        .withTenacity(43f),
                        RankGrowth.stepped(455, 845, 2504, 12340).paying(8, 14, 28, 57))
                .thenAt(Rank.VETERAN, e -> e
                        .withPlating(35f)
                        .withAdditionalAbilities(List.of(blast(2f))))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(10f, 5f, 50f, 0f, -20f, 43f, 100f, 15f)
                        .withAdditionalAbilities(List.of(blast(4f))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(25f, 25f, 80f, 0f, -5f, 100f, 100f, 30f)
                        .withAdditionalTraits(List.of(IdentifiedTrait.named("dazeProof", new ImmunityTrait(EffectKind.DAZED)),
                                IdentifiedTrait.anonymous(ShieldedImmunityTrait.unstoppable())))
                        .withAdditionalAbilities(List.of(bulwark(0.65f), bulwark(0.15f))))
                .thenBoss(390, e -> e
                        .withDisplayName("Juggernaut, the Citadel")
                        .withDescription("Break its Bulwarks: each one broken leaves it reeling.")
                        .withArchetype(BodyArchetype.CITADEL)
                        .withHealthAndPrice(16_000, 130)
                        .withBaseSpeed(0.32f)
                        .withoutTrait("dazeProof")
                        .withoutAbility("blast")
                        .withoutAbility("bulwark")
                        .withAdditionalTraits(List.of(IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.SILENCED)),
                                IdentifiedTrait.anonymous(new RampartsTrait(25f))))
                        // Every Bulwark before any stagger, so one raised as another breaks holds off its Daze.
                        .withAdditionalAbilities(List.of(raised(1, 0.1f), raised(2, 0.14f), raised(3, 0.18f)))
                        .withAdditionalAbilities(staggered(1, 200, 0.05f))
                        .withAdditionalAbilities(staggered(2, 280, 0.07f))
                        .withAdditionalAbilities(staggered(3, 360, 0.09f))
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenAtHealth(0.75f, BoardMood.dark(Darkness.DIM))
                                .thenAtHealth(0.5f, BoardMood.dark(Darkness.DARK))
                                .thenAtHealth(0.25f, BoardMood.dark(Darkness.BLACK))))
                .build());
    }

    /** A ward against magic that holds until broken, raised below {@code healthFraction}. */
    private static IdentifiedAbility bulwark(float healthFraction) {
        return IdentifiedAbility.named("bulwark", new Ability(AbilityTerm.BULWARK,
                new HealthThresholdTrigger(healthFraction),
                new ApplyEffectAction(ShieldTemplate.magicOnlyUntilBroken(1000f), new SelfTarget())).withCast(CastTime.walking(10)));
    }

    /** The Bulwark the Citadel raises as {@code phase} begins, of {@code healthShare} of its full health. */
    private static IdentifiedAbility raised(int phase, float healthShare) {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.BULWARK, new PhaseBeganTrigger(phase),
                new ApplyEffectAction(ShieldTemplate.ofHealthUntilBroken(healthShare).breakingUnderBacklash(), new SelfTarget())));
    }

    /** What breaking the Bulwark of {@code phase} does to the Citadel: it is Dazed, and gets back a share of its health. */
    private static List<IdentifiedAbility> staggered(int phase, int dazeTicks, float healthShare) {
        return Stream.of(new DazeTemplate(dazeTicks), HealTemplate.ofHealth(healthShare, 100))
                .map(given -> IdentifiedAbility.anonymous(new Ability(AbilityTerm.STAGGER, new ShieldBrokenTrigger(phase),
                        new ApplyEffectAction(given, new SelfTarget())))).toList();
    }

    /** The field of blinded towers it leaves where it dies. */
    private static IdentifiedAbility blast(float radiusCells) {
        return IdentifiedAbility.named("blast", new Ability(AbilityTerm.BLINDING_BURST, new OnDeathTrigger(),
                LeaveZoneAction.blindingField(radiusCells, BLINDING_MISS_CHANCE)));
    }
}
