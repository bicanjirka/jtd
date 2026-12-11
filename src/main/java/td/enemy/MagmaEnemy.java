package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.Cleanse;
import td.effect.DazeTemplate;
import td.effect.EffectKind;
import td.effect.SpellproofTemplate;
import td.effect.UnyieldingTemplate;
import td.util.TickRate;

import java.util.List;

/**
 * The Magma ({@code magma}): the fire-proof counterpart of the Yeti, slow and heavy. It cannot burn, resists magic
 * heavily and almost never takes a crit, but whatever holds it back holds it far longer, less so with rank. From Soldier,
 * once badly hurt, it wards the enemies around it against magic; from Veteran, nearly dead, it turns almost proof
 * against hits, crits and debuffs for a while, and it leaves pools of molten rock behind it that mend whatever stands in
 * them, until it is too hurt to keep up. As a Champion Soulfire cannot burn it, it keeps its ward to itself, and its
 * pools run hotter and longer and harden what stands in them against magic. Its boss is the Caldera, at half a
 * Champion's pace, without pools and last stand: cold alone opens its crust, and it erupts once on its way down, which
 * throws the cold off and Dazes it.
 */
final class MagmaEnemy {

    private static final float POOL_INTERVAL_SECONDS = 1.5f;
    private static final float POOL_LIFETIME_SECONDS = 5f;
    private static final float LAST_STAND_SECONDS = 10f;
    /** Its boss stands Dazed for a quarter longer, at its tenacity. */
    private static final float ERUPTION_DAZE_SECONDS = 7.2f;
    private static final float SPELL_WARD_RADIUS_CELLS = 3.75f;

    private MagmaEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("magma", "Magma", 163, 3, 0.73f, BodyArchetype.MAGMA)
                                .withDescription("A slow, fire-proof hulk of molten rock.")
                                .withMagicResist(50f)
                                .withAgility(10f)
                                .withResilience(70f)
                                .withTenacity(-45f)
                                .withSpirit(10f)
                                .withTraits(List.of(new ImmunityTrait(EffectKind.BURN))),
                        RankGrowth.stepped(360, 842, 2012, 6581).paying(5, 8, 17, 46))
                .thenAt(Rank.SOLDIER, e -> e
                        .withMagicResist(75f)
                        .withTenacity(-40f)
                        .withAdditionalAbilities(List.of(spellWard(30))))
                .thenAt(Rank.VETERAN, e -> e
                        .withMagicResist(100f)
                        .withTenacity(-35f)
                        .withAdditionalAbilities(List.of(spellWard(50), lastStand(), pool(1f, 0.75f, 0.5f))))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(10f, 135f, 0f, 0f, 10f, -30f, 85f, 15f)
                        .withAdditionalAbilities(List.of(pool(1.66f, 0.85f, 0.5f))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(25f, 200f, 4f, 2f, 10f, -25f, 95f, 20f)
                        .withAdditionalTraits(List.of(IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.SOULFIRE))))
                        .withoutAbility("spellWard")
                        .withAdditionalAbilities(List.of(hardeningPool(4f, 1f, 0.25f))))
                .thenBoss(330, e -> e
                        .withDisplayName("Magma, the Caldera")
                        .withDescription("Its crust shrugs off everything until you freeze it.")
                        .withArchetype(BodyArchetype.CALDERA)
                        .withHealthAndPrice(15_000, 110)
                        .withBaseSpeed(0.365f)
                        .withStats(0f, 0f, 4f, 2f, 10f, -25f, 5f, 20f)
                        .withAdditionalTraits(List.of(IdentifiedTrait.anonymous(
                                new CrustTrait(CrustTrait.Layer.of(900f, 90f), CrustTrait.Layer.of(450f, 45f)))))
                        .withoutAbility("pool")
                        .withoutAbility("lastStand")
                        .withAdditionalAbilities(eruption())
                        .withPhases(Phases.startingIn(BoardMood.dark(Darkness.DIM))
                                .thenAtHealth(0.5f, BoardMood.dark(Darkness.BLACK))))
                .build());
    }

    /** A pool that heals every enemy in it {@code pointsPerTick}, dropped where it stands until it is too hurt. */
    private static IdentifiedAbility pool(float pointsPerTick, float radiusCells, float stopsBelowHealth) {
        return IdentifiedAbility.named("pool", new Ability(AbilityTerm.HEALING_POOL,
                new PeriodicTrigger(Math.round(POOL_INTERVAL_SECONDS * TickRate.TICKS_PER_SECOND), stopsBelowHealth),
                LeaveZoneAction.healingGround(radiusCells, Math.round(POOL_LIFETIME_SECONDS * TickRate.TICKS_PER_SECOND),
                        pointsPerTick)));
    }

    /** Its pool as a Champion's: it hardens what stands in it against magic as well as mending it. */
    private static IdentifiedAbility hardeningPool(float pointsPerTick, float radiusCells, float stopsBelowHealth) {
        return IdentifiedAbility.named("pool", new Ability(AbilityTerm.HARDENING_POOL,
                new PeriodicTrigger(Math.round(POOL_INTERVAL_SECONDS * TickRate.TICKS_PER_SECOND), stopsBelowHealth),
                LeaveZoneAction.hardeningGround(radiusCells,
                        Math.round(POOL_LIFETIME_SECONDS * TickRate.TICKS_PER_SECOND), pointsPerTick)));
    }

    /** Once badly hurt: magic resist for the other enemies near it. */
    private static IdentifiedAbility spellWard(int stacks) {
        return IdentifiedAbility.named("spellWard", new Ability(AbilityTerm.SPELL_WARD, new HealthThresholdTrigger(0.65f),
                new ApplyEffectAction(
                        new SpellproofTemplate(stacks),
                        new RadiusTarget(SPELL_WARD_RADIUS_CELLS))).withCast(CastTime.walking(15)));
    }

    /** Once nearly dead: far harder to hurt, to crit or to hold back for a while. */
    private static IdentifiedAbility lastStand() {
        return IdentifiedAbility.named("lastStand", new Ability(AbilityTerm.LAST_STAND, new HealthThresholdTrigger(0.1f),
                new ApplyEffectAction(
                        new UnyieldingTemplate(Math.round(LAST_STAND_SECONDS * TickRate.TICKS_PER_SECOND)),
                        new SelfTarget())).withCast(CastTime.walking(10)));
    }

    /** As its boss's second phase begins: the cold is thrown off it, and it stands Dazed. */
    private static List<IdentifiedAbility> eruption() {
        return List.of(
                IdentifiedAbility.anonymous(new Ability(AbilityTerm.ERUPTION, new PhaseBeganTrigger(1),
                        new CleanseAction(new SelfTarget(), Cleanse.cold()))),
                IdentifiedAbility.anonymous(new Ability(AbilityTerm.ERUPTION, new PhaseBeganTrigger(1), new ApplyEffectAction(
                        new DazeTemplate(Math.round(ERUPTION_DAZE_SECONDS * TickRate.TICKS_PER_SECOND)), new SelfTarget()))));
    }
}
