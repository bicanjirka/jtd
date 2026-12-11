package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.Cleanse;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.ShieldTemplate;
import td.stat.EnemyStat;

import java.util.List;

/**
 * The Mender ({@code mender}): heals the allies near it and takes heals well itself (its spirit grows with rank); from
 * Soldier it heals itself when left alone; from Veteran it leaves a last blessing of healing and a shield on the allies
 * around it when it dies; from Elite its robe adapts to whichever damage type the level deals most; as a Champion the blessing
 * is a heal alone, and a far greater one, it shakes off what holds it sooner, and every few seconds it casts on the move
 * to lift a stack of its strongest debuff. Its boss is the Immaculate, at half a Champion's pace: each tenth of its health
 * lost hardens it, and over and over it washes its strongest debuffs off, healed for each it can't find.
 */
final class MenderEnemy {

    private static final float BLESSING_RADIUS_CELLS = 3.75f;

    private static final PurgeRule PURGES = new PurgeRule(List.of(1, 2, 3), HealTemplate.ofHealth(0.05f, 20));

    private MenderEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("mender", "Mender", 67, 3, 1.28f, BodyArchetype.MENDER)
                        // "other" is load-bearing: a radius target excludes the caster.
                        .withDescription("Keeps the rest of its wave on its feet.")
                        .withSpirit(20f)
                        .withIdentifiedAbilities(List.of(heal(0.15f, 40))), RankGrowth.stepped(95, 230, 520, 3889).paying(5, 8, 17, 54))
                .thenAt(Rank.SOLDIER, e -> e
                        .withAdditionalAbilities(List.of(heal(0.28f, 40), selfHeal(1f))))
                .thenAt(Rank.VETERAN, e -> e
                        .withSpirit(50f)
                        .withAdditionalAbilities(List.of(heal(0.9f, 40), selfHeal(2.3f), lastRites(4.6f, 40),
                                lastWard(140f))))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(25f, 25f, 0f, 2f, 5f, 0f, 25f, 100f)
                        .withAdditionalTraits(List.of(IdentifiedTrait.named("adaptive", AdaptiveResist.againstDominant(100f))))
                        .withAdditionalAbilities(List.of(heal(2f, 80), selfHeal(5f), lastRites(11.75f, 40),
                                lastWard(350f))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(40f, 40f, 0f, 5f, 5f, 60f, 40f, 100f)
                        .withoutAbility("lastWard")
                        .withAdditionalAbilities(List.of(heal(4.8f, 80), selfHeal(10f), lastRites(9.6f, 100),
                                cleanse())))
                .thenBoss(270, e -> e
                        .withDisplayName("Mender, the Immaculate")
                        .withDescription("Keep a debuff on it at all times: a cleanse that finds none heals it instead.")
                        .withArchetype(BodyArchetype.IMMACULATE)
                        .withHealthAndPrice(20_000, 90)
                        .withBaseSpeed(0.64f)
                        .withTenacity(20f)
                        .withoutTrait("adaptive")
                        .withoutAbility("heal")
                        .withoutAbility("selfHeal")
                        .withoutAbility("lastRites")
                        .withoutAbility("cleanse")
                        .withMechanics(List.of(PURGES, new WoundRule()))
                        .withMoreAbilities(List.of(ablution()))
                        .withMoreTraits(List.of(new ImmunityTrait(EffectKind.SILENCED),
                                new PhasedTrait(PhaseSpan.from(1), new ImmunityTrait(EffectKind.BACKLASH)),
                                HurtMarksTrait.points(TraitTerm.HARDENED, EnemyStat.TENACITY, 10f)))
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenAtHealth(0.666f, BoardMood.dark(Darkness.DIM))
                                .thenAtHealth(0.333f, BoardMood.dark(Darkness.BLACK))
                                .holdingItDown()))
                .build());
    }

    /** The pulse every other ally within reach gets each second. */
    private static IdentifiedAbility heal(float perTick, int durationTicks) {
        return IdentifiedAbility.named("heal", new Ability(AbilityTerm.MEND, new PeriodicTrigger(20),
                new ApplyEffectAction(new HealTemplate(perTick, durationTicks), new RadiusTarget(2.5f))));
    }

    /** Its own mending, which a single hit interrupts. */
    private static IdentifiedAbility selfHeal(float perTick) {
        return IdentifiedAbility.named("selfHeal", new Ability(AbilityTerm.RECOVER, new TimeSinceLastHitTrigger(100),
                new ApplyEffectAction(new HealTemplate(perTick, 100), new SelfTarget())).withCast(CastTime.walking(10)));
    }

    /** Lifts a stack of its own strongest debuff, casting on the move; a clean Mender lifts nothing. */
    private static IdentifiedAbility cleanse() {
        return IdentifiedAbility.named("cleanse", new Ability(AbilityTerm.CLEANSE, new PeriodicTrigger(60),
                new CleanseAction(new SelfTarget(), Cleanse.strongestStack())).withCast(CastTime.walking(20)));
    }

    /** Washes whole debuffs off it, more each phase; as any heal, what it gives a clean one is worth what its spirit makes it. */
    private static Ability ablution() {
        return new Ability(AbilityTerm.ABLUTION, PeriodicTrigger.whileBelow(80, 0.999f),
                new MechanicAction(PURGES)).withCast(CastTime.walking(20));
    }

    /** The heal it leaves on the allies around it as it dies. */
    private static IdentifiedAbility lastRites(float perTick, int durationTicks) {
        return IdentifiedAbility.named("lastRites", new Ability(AbilityTerm.LAST_RITES, new OnDeathTrigger(),
                new ApplyEffectAction(new HealTemplate(perTick, durationTicks), new RadiusTarget(BLESSING_RADIUS_CELLS))));
    }

    /** The shield it leaves on the allies around it as it dies. */
    private static IdentifiedAbility lastWard(float points) {
        return IdentifiedAbility.named("lastWard", new Ability(AbilityTerm.LAST_WARD, new OnDeathTrigger(),
                new ApplyEffectAction(new ShieldTemplate(points, 100), new RadiusTarget(BLESSING_RADIUS_CELLS))));
    }
}
