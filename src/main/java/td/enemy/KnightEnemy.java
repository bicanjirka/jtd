package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.EffectKind;
import td.effect.ShieldTemplate;
import td.util.TickRate;

import java.util.List;

/**
 * The Knight ({@code knight}): armor and magic resist, plating, immune to crits, and from Veteran heavy enough to
 * shrug off some of a freeze. From Elite it braces against physical hits once badly hurt and lays mines along its path
 * that shield the first enemy to step on them. As a Champion its suit adapts to whichever damage type the level deals
 * most, nothing dazes it, and it calls Squires to hold the line: a ladder of their own, at its rank, because a Knight that reinforces with
 * Knights would be a spawn cycle. Its boss is the Grandmaster: it walks in behind a great shield, in a formation of
 * Knights of its order, and once they are gone gives its place to more of them and comes back where the last of them
 * falls. They are ladders of their own for the same reason, one for each half, as a leak costs more of those that run in
 * its place.
 */
final class KnightEnemy {

    private static final String FORMATION_KNIGHT = "formationKnight";
    private static final SentHardening ORDER_HARDENING = new SentHardening(0f, 33f, 0f, 3);

    private KnightEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("knight", "Knight", 91, 3, 1.28f, BodyArchetype.SQUARE)
                        .withDescription("Heavy plates blunt physical hits; magic goes through.")
                        .withArmor(25f)
                        .withMagicResist(25f)
                        .withPlating(2f)
                        .withResilience(100f),
                        RankGrowth.stepped(157, 381, 808, 3431).paying(5, 8, 15, 19))
                .thenAt(Rank.SOLDIER, e -> e
                        .withArmor(33f)
                        .withMagicResist(33f))
                .thenAt(Rank.VETERAN, e -> e
                        .withArmor(53f)
                        .withMagicResist(53f)
                        .withPlating(3f)
                        .withTenacity(33f))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(100f, 100f, 8f, 0f, 5f, 33f, 100f, 10f)
                        .withAdditionalAbilities(List.of(brace(300f), wardMine(120f))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(100f, 100f, 10f, 0f, 5f, 100f, 100f, 20f)
                        .withAdditionalTraits(List.of(IdentifiedTrait.named("adaptiveArmor", AdaptiveResist.againstDominant(100f)),
                                IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.DAZED))))
                        .withAdditionalAbilities(List.of(brace(600f), wardMine(240f), callSquires())))
                .thenBoss(240, e -> e
                        .withDisplayName("Knight, the Grandmaster")
                        .withDescription("Kill the Knights round it first. Hurt those it sends later with physical and magic damage alike.")
                        .withArchetype(BodyArchetype.GRANDMASTER)
                        .withHealthAndPrice(48_000, 80)
                        .withBaseSpeed(0.64f)
                        .withoutTrait("adaptiveArmor")
                        .withoutAbility("brace")
                        .withoutAbility("callSquires")
                        .withoutAbility("wardMine")
                        .withMoreTraits(List.of(new ImmunityTrait(EffectKind.SILENCED)))
                        .withMechanics(List.of(new EscortRule(formationKnights(), 0.4f, 0.1f),
                                new AttendRule(FORMATION_KNIGHT, new RetinuePlaces.Posts(List.of(2f, 1f, -1f, -2f), 2f)),
                                new StandInRule()))
                        .withMoreAbilities(List.of(sendOrder(3, 0.1f, 1, 1), sendOrder(5, 0.2f, 2, 2)))
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenOnceCalledGone(BoardMood.dark(Darkness.DIM))
                                .thenAtHealth(0.5f, BoardMood.dark(Darkness.BLACK))))
                .build());
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("squire", "Squire", 9, 1, 1.28f, BodyArchetype.SQUARE)
                                .withDescription("Called in by a Knight Champion to hold the line.")
                                .withArmor(35f)
                                .withMagicResist(25f)
                                .withPlating(8f),
                        RankGrowth.stepped(17, 57, 147, 450).paying(1, 1, 1, 1))
                .build());
        RankedEnemy orderKnight = RankedEnemy
                .startingAt(EnemyDefinition.of("orderKnight", "Knight of the Order", 91, 1, 0.64f, BodyArchetype.SQUARE)
                                .withDescription("Runs for the exit in the Grandmaster's place.")
                                .withStats(100f, 100f, 10f, 0f, 5f, 33f, 100f, 10f)
                                .withLeakCost(LeakCost.LEVEL),
                        RankGrowth.stepped(157, 381, 808, 3431).paying(1, 1, 1, 1))
                .build();
        catalog.register(orderKnight);
        catalog.register(orderKnight.cloneAs(FORMATION_KNIGHT, e -> e
                .withDescription("Walks in formation round the Grandmaster, who takes less damage while it lives.")
                .withLeakCost(LeakCost.LIVES)));
    }

    private static SpawnEnemiesAction formationKnights() {
        return new SpawnEnemiesAction(FORMATION_KNIGHT, new AbilitySpawnShape(4, 0.0).withCastersHealth(0.05f).unpaid(), false)
                .atRank(Rank.CHAMPION);
    }

    /**
     * In its phases {@code first} to {@code last} the Grandmaster gives its place to {@code knights} of its order, each
     * of {@code health} of what it has left, in a row from behind where it stands, and harder for each time it sent them
     * before.
     */
    private static Ability sendOrder(int knights, float health, int first, int last) {
        return new Ability(AbilityTerm.THE_ORDER,
                new PeriodicTrigger(Math.round(8 * TickRate.TICKS_PER_SECOND)),
                new SendInPlaceAction(new SpawnEnemiesAction("orderKnight", new AbilitySpawnShape(knights, 0.0).withCastersHealthLeft(health).unpaid(),
                        false).atRank(Rank.CHAMPION), 1.0f, 0.15f).hardening(ORDER_HARDENING).behind(5f)).inPhases(PhaseSpan.between(first, last));
    }

    /** Squires on a timer, so they pay nothing. */
    private static IdentifiedAbility callSquires() {
        return IdentifiedAbility.named("callSquires", new Ability(AbilityTerm.REINFORCE,
                new PeriodicTrigger(Math.round(3 * TickRate.TICKS_PER_SECOND)),
                new SpawnEnemiesAction("squire", AbilitySpawnShape.brood(3, 1f, 1f).unpaid(), false)).withCast(CastTime.focused(15)));
    }

    /** A mine left on the path for a while, that shields the first enemy to step on it. */
    private static IdentifiedAbility wardMine(float shieldPoints) {
        return IdentifiedAbility.named("wardMine", new Ability(AbilityTerm.WARD_MINE,
                new PeriodicTrigger(Math.round(3 * TickRate.TICKS_PER_SECOND)),
                LeaveZoneAction.wardMine(0.5f, Math.round(8 * TickRate.TICKS_PER_SECOND), shieldPoints)));
    }

    /** The physical shield it raises once badly hurt. */
    private static IdentifiedAbility brace(float points) {
        return IdentifiedAbility.named("brace", new Ability(AbilityTerm.BRACE, new HealthThresholdTrigger(0.5f),
                new ApplyEffectAction(ShieldTemplate.physicalOnly(points, 100), new SelfTarget())).withCast(CastTime.walking(10)));
    }
}
