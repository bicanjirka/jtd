package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.DazeTemplate;
import td.effect.EffectKind;
import td.effect.SprintTemplate;

import java.util.List;

/**
 * The Walker ({@code walker}): no abilities and, up to Veteran, nothing but health. From Elite an armor that hardens
 * against what hurts it most and a little of every stat but tenacity; as a Champion more of each, tenacity too, and a
 * steadiness that blunts crits. It is the floor every other enemy stands on. Its boss is the Pilgrimage, the host's
 * whole march: alone at first, then slow at the head of an endless stream of Walkers, whose deaths strip it of all its
 * armor; once badly hurt it calls them without a gap and drives all of them into a run. Killed, it leaves them dazed.
 */
final class WalkerEnemy {

    private WalkerEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("walker", "Walker", 75, 2, 1.28f, BodyArchetype.CIRCLE)
                        .withDescription("The plain foot soldier of every wave."), RankGrowth.of(32f).bending(2.6f))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(10f, 10f, 0f, 0f, 10f, 0f, 10f, 10f)
                        .withAdditionalTraits(List.of(IdentifiedTrait.named("adaptiveArmor", AdaptiveResist.againstDominant(67f)))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withHealthAndPrice(3600, 14)
                        .withStats(40f, 40f, 0f, 0f, 20f, 40f, 40f, 40f))
                .thenBoss(240, e -> e
                        .withDisplayName("Walker, the Pilgrimage")
                        .withDescription("Every Walker of its march you kill strips its armor.")
                        .withArchetype(BodyArchetype.PILGRIMAGE)
                        .withHealthAndPrice(11_000, 80)
                        .withArmor(900f)
                        .withMagicResist(900f)
                        .withoutTrait("adaptiveArmor")
                        .withAdditionalTraits(List.of(IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.SILENCED)),
                                IdentifiedTrait.anonymous(new SharedFaithTrait(12f, 900f)),
                                IdentifiedTrait.anonymous(new ProcessionTrait(1, 0.33f))))
                        .withAdditionalAbilities(List.of(
                                march(new PeriodicTrigger(35).inPhases(1, 2)),
                                march(new PeriodicTrigger(17).fromPhase(3)),
                                // After the call, so that one called now runs with the rest.
                                IdentifiedAbility.anonymous(new Ability(AbilityTerm.LAST_MILE, new PeriodicTrigger(17).fromPhase(3),
                                        new ApplyEffectAction(new SprintTemplate(34), new MarchTarget()))),
                                IdentifiedAbility.anonymous(new Ability(AbilityTerm.BEREFT, new OnDeathTrigger(),
                                        new ApplyEffectAction(new DazeTemplate(180), new CalledTarget())))))
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenAfterTicks(100, BoardMood.dark(Darkness.DIM))
                                .thenAfterCalls(31, BoardMood.dark(Darkness.DARK))
                                .thenAtHealth(0.4f, BoardMood.dark(Darkness.BLACK))))
                .build());
    }

    /** Ten each of the ranks below Elite, then Elites. */
    private static IdentifiedAbility march(PeriodicTrigger every) {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.MARCH, every,
                new MarchAction("walker", List.of(Rank.GRUNT, Rank.SOLDIER, Rank.VETERAN, Rank.ELITE), 10, 60)));
    }
}
