package td.enemy;

import java.util.List;

/**
 * The Mite ({@code mite}): tiny, fragile and hard to aim at, meant to be sent in a {@code swarm}; it asks for area
 * damage. It tops out at Veteran, where it bursts into a brood when it dies, and each Broodling bursts once more into
 * Hatchlings; both are ladders of their own, because a mite that spawns mites would be a cycle, and take the rank of
 * what spawned them.
 */
final class MiteEnemy {

    private MiteEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("mite", "Mite", 20, 1, 1.5f, BodyArchetype.MITE)
                        .withDescription("Tiny and quick, it comes in swarms and dies to anything.")
                        .withAgility(30f), RankGrowth.of(14f))
                .thenAt(Rank.SOLDIER, e -> e.withAgility(35f))
                .thenAt(Rank.VETERAN, e -> e
                        .withAgility(40f)
                        .withTenacity(15f)
                        .withAdditionalAbilities(List.of(brood(2, 1f))))
                .build()
                .cappedAt(Rank.VETERAN));
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("miteBroodling", "Mite Broodling", 12, 0, 1.7f, BodyArchetype.MITE)
                        .withDescription("What a dying Mite leaves behind. It bursts once more when it dies.")
                        .withAgility(25f)
                        .withAbilities(List.of(new Ability(AbilityTerm.BROOD, new OnDeathTrigger(),
                                new SpawnEnemiesAction("miteHatchling", AbilitySpawnShape.brood(3, 1f, 0f), false)))),
                        RankGrowth.stepped(23, 75, 192, 590).paying(0, 0, 0, 0))
                .build());
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("miteHatchling", "Mite Hatchling", 5, 0, 1.7f, BodyArchetype.MITE)
                        .withDescription("The last of a Mite's brood.")
                        .withAgility(25f),
                        RankGrowth.stepped(9, 30, 77, 236).paying(0, 0, 0, 0))
                .build());
    }

    /** {@code broodlings} unpaid Broodlings, each {@code healthMultiplier} times a Broodling's health. */
    private static IdentifiedAbility brood(int broodlings, float healthMultiplier) {
        return IdentifiedAbility.named("brood", new Ability(AbilityTerm.BROOD, new OnDeathTrigger(),
                new SpawnEnemiesAction("miteBroodling", AbilitySpawnShape.brood(broodlings, healthMultiplier, 0f), false)));
    }
}
