package td.enemy;

import java.util.List;

/**
 * The Walker ({@code walker}): no abilities and, up to Veteran, nothing but health. From Elite an armor that hardens
 * against what hurts it most and a little of every stat but tenacity; as a Champion more of each, tenacity too, and a
 * steadiness that blunts crits. It is the floor every other enemy stands on.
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
                        .withAdditionalTraits(List.of(IdentifiedTrait.anonymous(AdaptiveResist.againstDominant(67f)))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withHealthAndPrice(3600, 14)
                        .withStats(40f, 40f, 0f, 0f, 20f, 40f, 40f, 40f))
                .build());
    }
}
